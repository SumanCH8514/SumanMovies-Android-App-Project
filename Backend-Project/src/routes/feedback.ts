import { Hono } from "hono";
import { resolveSmtpConfig, sendSmtpEmail } from "../services/smtpClient";

export const feedbackRouter = new Hono();

function resolveRecipientEmail(env: Record<string, unknown>): string {
  const fromEnv = typeof env.ADMIN_MAIL_ID === "string" ? env.ADMIN_MAIL_ID.trim() : "";
  if (!fromEnv) return "";
  return fromEnv.split(",").map((s) => s.trim()).find((s) => s.includes("@")) || "";
}

function escapeHtml(raw: string): string {
  return raw
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function clampStr(value: unknown, maxLen: number): string {
  if (typeof value !== "string") return "";
  return value.trim().slice(0, maxLen);
}

async function sendFeedbackTelegramAlert(
  env: Record<string, unknown>,
  textHtml: string
): Promise<{ sent: boolean; error: string | null }> {
  const botToken = typeof env.TELEGRAM_BOT_TOKEN === "string" ? env.TELEGRAM_BOT_TOKEN.trim() : "";
  const rawChatIds = typeof env.TELEGRAM_CHAT_ID === "string" ? env.TELEGRAM_CHAT_ID.trim() : "";
  if (!botToken || !rawChatIds) {
    return { sent: false, error: "TELEGRAM_BOT_TOKEN or TELEGRAM_CHAT_ID is not configured" };
  }
  const chatIds = rawChatIds
    .split(",")
    .map((id) => id.trim())
    .filter((id) => id.length > 0);
  if (chatIds.length === 0) {
    return { sent: false, error: "No valid chat ID in TELEGRAM_CHAT_ID" };
  }

  let sentAny = false;
  const errors: string[] = [];
  for (const chatId of chatIds) {
    try {
      const res = await fetch(`https://api.telegram.org/bot${botToken}/sendMessage`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          chat_id: chatId,
          text: textHtml.slice(0, 4000),
          parse_mode: "HTML",
          disable_web_page_preview: true,
        }),
      });
      if (!res.ok) {
        const body = await res.text().catch(() => "");
        errors.push(`chat ${chatId}: HTTP ${res.status} ${body.slice(0, 120)}`);
      } else {
        sentAny = true;
      }
    } catch (err: any) {
      errors.push(`chat ${chatId}: ${err?.message || String(err)}`);
    }
  }
  return { sent: sentAny, error: sentAny ? null : errors.join("; ") };
}

feedbackRouter.post("/", async (c) => {
  const env = (c.env || {}) as Record<string, unknown>;
  const smtpConfig = resolveSmtpConfig(env);

  const body = await c.req.json().catch(() => null);
  if (!body || typeof body !== "object") {
    return c.json({ error: "Invalid JSON payload" }, 400);
  }

  const type = clampStr((body as Record<string, unknown>).type, 32);
  if (type !== "bug_report" && type !== "feature_request") {
    return c.json({ error: "Invalid feedback type" }, 400);
  }

  const category = clampStr((body as Record<string, unknown>).category, 60) || "Other";
  const title = clampStr((body as Record<string, unknown>).title, 200);
  const description = clampStr((body as Record<string, unknown>).description, 4000);
  const providerOrTitle = clampStr((body as Record<string, unknown>).providerOrTitle, 200);
  const appVersion = clampStr((body as Record<string, unknown>).appVersion, 40);
  const versionCode = Number((body as Record<string, unknown>).versionCode) || 0;
  const includeDiagnostics = Boolean((body as Record<string, unknown>).includeDiagnostics);
  const androidVersion = clampStr((body as Record<string, unknown>).androidVersion, 60);
  const deviceModel = clampStr((body as Record<string, unknown>).deviceModel, 120);
  const userId = clampStr((body as Record<string, unknown>).userId, 120);

  if (title.length < 3 || description.length < 10) {
    return c.json({ error: "Title and description are required" }, 400);
  }

  const isBug = type === "bug_report";
  const label = isBug ? "Issue Report" : "Feature Request";
  const tgIcon = isBug ? "🐞" : "💡";
  const badgeColor = isBug ? "#DC2626" : "#2563EB";
  const timestamp = new Date().toISOString();
  const subject = `[SumanMovies ${label}] [${category}] ${title}`;

  const textLines = [
    `SumanMovies ${label}`,
    `Category: ${category}`,
    `Title: ${title}`,
  ];
  if (providerOrTitle) textLines.push(`Provider / Title: ${providerOrTitle}`);
  textLines.push("", "Details:", description, "");
  if (appVersion) textLines.push(`App Version: v${appVersion}${versionCode ? ` (Build ${versionCode})` : ""}`);
  if (includeDiagnostics && androidVersion) textLines.push(`Android: ${androidVersion}`);
  if (includeDiagnostics && deviceModel) textLines.push(`Device: ${deviceModel}`);
  if (userId) textLines.push(`User ID: ${userId}`);
  textLines.push(`Submitted At: ${timestamp}`);

  const tgLines = [
    `${tgIcon} <b>SumanMovies ${escapeHtml(label)}</b>`,
    `<b>Category:</b> ${escapeHtml(category)}`,
    `<b>Title:</b> ${escapeHtml(title)}`,
  ];
  if (providerOrTitle) tgLines.push(`<b>Provider / Title:</b> ${escapeHtml(providerOrTitle)}`);
  tgLines.push("", `<b>Details:</b>\n${escapeHtml(description)}`);
  if (appVersion) {
    tgLines.push("", `<b>App:</b> v${escapeHtml(appVersion)}${versionCode ? ` (${versionCode})` : ""}`);
  }
  if (includeDiagnostics && (androidVersion || deviceModel)) {
    const diag = [androidVersion, deviceModel].filter(Boolean).join(" • ");
    tgLines.push(`<b>Device:</b> ${escapeHtml(diag)}`);
  }
  tgLines.push(`<b>User:</b> ${escapeHtml(userId || "Anonymous")}`);
  tgLines.push(`<b>Time:</b> ${escapeHtml(timestamp)}`);

  const row = (k: string, v: string) =>
    v
      ? `<tr><td style="padding:8px 12px;color:#94a3b8;font-size:13px;border-bottom:1px solid #1e293b;width:150px;vertical-align:top;">${escapeHtml(k)}</td><td style="padding:8px 12px;color:#f8fafc;font-size:13px;border-bottom:1px solid #1e293b;">${escapeHtml(v)}</td></tr>`
      : "";

  const html = `
<!DOCTYPE html>
<html>
<body style="margin:0;padding:24px;background:#0b0b0f;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#f8fafc;">
  <div style="max-width:620px;margin:0 auto;background:#13131a;border:1px solid #262633;border-radius:14px;overflow:hidden;">
    <div style="padding:18px 22px;border-bottom:1px solid #262633;background:#181822;">
      <span style="display:inline-block;padding:3px 10px;border-radius:999px;background:${badgeColor};color:#ffffff;font-size:11px;font-weight:700;letter-spacing:0.4px;text-transform:uppercase;">${escapeHtml(label)}</span>
      <h2 style="margin:10px 0 0;font-size:18px;color:#ffffff;">${escapeHtml(title)}</h2>
    </div>
    <table style="width:100%;border-collapse:collapse;">
      ${row("Category", category)}
      ${row("Provider / Title", providerOrTitle)}
      ${row("App Version", appVersion ? `v${appVersion}${versionCode ? ` (Build ${versionCode})` : ""}` : "")}
      ${includeDiagnostics ? row("Android", androidVersion) : ""}
      ${includeDiagnostics ? row("Device", deviceModel) : ""}
      ${row("User ID", userId || "Anonymous")}
      ${row("Submitted At", timestamp)}
    </table>
    <div style="padding:18px 22px;">
      <div style="font-size:12px;color:#94a3b8;text-transform:uppercase;letter-spacing:0.6px;font-weight:700;margin-bottom:8px;">Details</div>
      <div style="white-space:pre-wrap;font-size:14px;line-height:1.6;color:#e2e8f0;background:#0f0f15;border:1px solid #262633;border-radius:10px;padding:14px;">${escapeHtml(description)}</div>
    </div>
  </div>
</body>
</html>`.trim();

  const recipientEmail = resolveRecipientEmail(env);

  const emailPromise = smtpConfig && recipientEmail
    ? sendSmtpEmail(smtpConfig, {
        to: recipientEmail,
        subject,
        text: textLines.join("\n"),
        html,
      })
        .then(() => ({ sent: true, error: null as string | null }))
        .catch((err: any) => ({ sent: false, error: err?.message || "Failed to send SMTP email" }))
    : Promise.resolve({
        sent: false,
        error: !smtpConfig
          ? "SMTP is not configured on the backend"
          : "ADMIN_MAIL_ID is not configured on the backend",
      });

  const telegramPromise = sendFeedbackTelegramAlert(env, tgLines.join("\n"));

  const [emailResult, telegramResult] = await Promise.all([emailPromise, telegramPromise]);
  const ok = emailResult.sent || telegramResult.sent;

  return c.json(
    {
      ok,
      deliveredTo: emailResult.sent ? recipientEmail : null,
      emailSent: emailResult.sent,
      emailError: emailResult.error,
      telegramSent: telegramResult.sent,
      telegramError: telegramResult.error,
    },
    ok ? 200 : 502
  );
});
