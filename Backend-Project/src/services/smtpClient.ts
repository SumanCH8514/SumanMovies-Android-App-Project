import { connect } from "cloudflare:sockets";

export interface SmtpConfig {
  host: string;
  port: number;
  user: string;
  pass: string;
  from: string;
  fromName: string;
}

export interface EmailMessage {
  to: string;
  subject: string;
  text: string;
  html: string;
  replyTo?: string;
}

function parseRelaxedObject(raw: string): Record<string, string> | null {
  const trimmed = raw.trim();
  if (!trimmed.startsWith("{")) return null;
  try {
    const parsed = JSON.parse(trimmed);
    if (parsed && typeof parsed === "object") {
      const out: Record<string, string> = {};
      for (const [k, v] of Object.entries(parsed)) {
        out[k.trim()] = String(v ?? "").trim();
      }
      return out;
    }
  } catch {
  }
  const normalized = trimmed
    .replace(/([{,]\s*)([A-Za-z_][A-Za-z0-9_]*)\s*:/g, '$1"$2":')
    .replace(/,\s*}/g, "}");
  try {
    const parsed = JSON.parse(normalized);
    if (parsed && typeof parsed === "object") {
      const out: Record<string, string> = {};
      for (const [k, v] of Object.entries(parsed)) {
        out[k.trim()] = String(v ?? "").trim();
      }
      return out;
    }
  } catch {
  }
  return null;
}

export function resolveSmtpConfig(env: Record<string, unknown>): SmtpConfig | null {
  const blob = (env.smtp ?? env.SMTP) as string | Record<string, unknown> | undefined;
  let map: Record<string, string> = {};

  if (typeof blob === "string" && blob.trim().length > 0) {
    map = parseRelaxedObject(blob) ?? {};
  } else if (blob && typeof blob === "object") {
    for (const [k, v] of Object.entries(blob)) {
      map[k.trim()] = String(v ?? "").trim();
    }
  }

  const pick = (...keys: string[]): string => {
    for (const k of keys) {
      const fromMap = map[k];
      if (fromMap) return fromMap.trim();
      const fromEnv = env[k];
      if (typeof fromEnv === "string" && fromEnv.trim()) return fromEnv.trim();
      if (typeof fromEnv === "number") return String(fromEnv);
    }
    return "";
  };

  const host = pick("SMTP_HOST", "host");
  const portRaw = pick("SMTP_PORT", "port") || "587";
  const port = parseInt(portRaw, 10);
  const user = pick("SMTP_USER", "user", "username");
  const pass = pick("SMTP_PASS", "pass", "password");
  const from = pick("SEND_FROM", "SMTP_FROM", "from") || user;
  const fromName = pick("NAME", "FROM_NAME", "fromName") || "SumanMovies Notifications";

  if (!host || !port || !user || !pass || !from) {
    return null;
  }

  return { host, port, user, pass, from, fromName };
}

function sanitizeHeader(value: string): string {
  return value.replace(/[\r\n]+/g, " ").trim();
}

function toBase64Utf8(str: string): string {
  const bytes = new TextEncoder().encode(str);
  let binary = "";
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary);
}

function wrapBase64(b64: string): string {
  const lines: string[] = [];
  for (let i = 0; i < b64.length; i += 76) {
    lines.push(b64.slice(i, i + 76));
  }
  return lines.join("\r\n");
}

function encodeMimeWord(value: string): string {
  const clean = sanitizeHeader(value);
  if (/^[\x20-\x7E]*$/.test(clean)) return clean;
  return `=?UTF-8?B?${toBase64Utf8(clean)}?=`;
}

class SmtpLineReader {
  private buffer = "";
  private decoder = new TextDecoder();

  constructor(private reader: ReadableStreamDefaultReader<Uint8Array>) {}

  async readResponse(): Promise<{ code: number; lines: string[] }> {
    const lines: string[] = [];
    let code = 0;
    while (true) {
      let newlineIdx = this.buffer.indexOf("\n");
      while (newlineIdx === -1) {
        const { value, done } = await this.reader.read();
        if (done) {
          throw new Error("SMTP connection closed unexpectedly");
        }
        this.buffer += this.decoder.decode(value, { stream: true });
        newlineIdx = this.buffer.indexOf("\n");
      }
      const rawLine = this.buffer.slice(0, newlineIdx).replace(/\r$/, "");
      this.buffer = this.buffer.slice(newlineIdx + 1);
      if (rawLine.length < 3) continue;
      lines.push(rawLine);
      const parsedCode = parseInt(rawLine.slice(0, 3), 10);
      if (!Number.isNaN(parsedCode)) code = parsedCode;
      if (rawLine[3] === " " || rawLine.length === 3) {
        return { code, lines };
      }
    }
  }
}

export async function sendSmtpEmail(config: SmtpConfig, message: EmailMessage): Promise<void> {
  const encoder = new TextEncoder();
  const implicitTls = config.port === 465;

  let socket = connect(
    { hostname: config.host, port: config.port },
    { secureTransport: implicitTls ? "on" : "starttls", allowHalfOpen: false }
  );

  let writer = socket.writable.getWriter();
  let reader = socket.readable.getReader();
  let lineReader = new SmtpLineReader(reader);

  const sendLine = async (cmd: string) => {
    await writer.write(encoder.encode(`${cmd}\r\n`));
  };

  const expectCode = async (allowed: number[], context: string) => {
    const resp = await lineReader.readResponse();
    if (!allowed.includes(resp.code)) {
      throw new Error(`SMTP ${context} failed (${resp.code}): ${resp.lines.join(" | ")}`);
    }
    return resp;
  };

  try {
    await expectCode([220], "greeting");
    await sendLine("EHLO api.sumanmovies.sumanonline.com");
    await expectCode([250], "EHLO");

    if (!implicitTls) {
      await sendLine("STARTTLS");
      await expectCode([220], "STARTTLS");
      reader.releaseLock();
      writer.releaseLock();
      socket = socket.startTls();
      writer = socket.writable.getWriter();
      reader = socket.readable.getReader();
      lineReader = new SmtpLineReader(reader);
      await sendLine("EHLO api.sumanmovies.sumanonline.com");
      await expectCode([250], "EHLO after STARTTLS");
    }

    await sendLine("AUTH LOGIN");
    await expectCode([334], "AUTH LOGIN");
    await sendLine(toBase64Utf8(config.user));
    await expectCode([334], "AUTH username");
    await sendLine(toBase64Utf8(config.pass));
    await expectCode([235], "AUTH password");

    const fromAddr = sanitizeHeader(config.from);
    const toAddr = sanitizeHeader(message.to);
    await sendLine(`MAIL FROM:<${fromAddr}>`);
    await expectCode([250], "MAIL FROM");
    await sendLine(`RCPT TO:<${toAddr}>`);
    await expectCode([250, 251], "RCPT TO");
    await sendLine("DATA");
    await expectCode([354], "DATA");

    const boundary = `sm_${Date.now()}_${Math.random().toString(36).slice(2, 10)}`;
    const dateStr = new Date().toUTCString();
    const messageId = `<${Date.now()}.${Math.random().toString(36).slice(2)}@sumanonline.com>`;
    const fromHeader = `${encodeMimeWord(config.fromName)} <${fromAddr}>`;
    const headers = [
      `From: ${fromHeader}`,
      `To: <${toAddr}>`,
      `Subject: ${encodeMimeWord(message.subject)}`,
      `Date: ${dateStr}`,
      `Message-ID: ${messageId}`,
      "MIME-Version: 1.0",
      `Content-Type: multipart/alternative; boundary="${boundary}"`,
    ];
    if (message.replyTo) {
      headers.push(`Reply-To: ${sanitizeHeader(message.replyTo)}`);
    }

    const mimeBody = [
      headers.join("\r\n"),
      "",
      `--${boundary}`,
      'Content-Type: text/plain; charset="UTF-8"',
      "Content-Transfer-Encoding: base64",
      "",
      wrapBase64(toBase64Utf8(message.text)),
      "",
      `--${boundary}`,
      'Content-Type: text/html; charset="UTF-8"',
      "Content-Transfer-Encoding: base64",
      "",
      wrapBase64(toBase64Utf8(message.html)),
      "",
      `--${boundary}--`,
      ".",
      "",
    ].join("\r\n");

    await writer.write(encoder.encode(mimeBody));
    await expectCode([250], "message body");
    await sendLine("QUIT").catch(() => undefined);
  } finally {
    try {
      reader.releaseLock();
    } catch {
    }
    try {
      writer.releaseLock();
    } catch {
    }
    try {
      await socket.close();
    } catch {
    }
  }
}
