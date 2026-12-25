export type ProviderHealthStatus = "healthy" | "domain_changed" | "unreachable" | "degraded";

export interface ProviderCheckResult {
  provider: string;
  configuredUrl: string;
  configuredHost: string;
  resolvedUrl: string | null;
  resolvedHost: string | null;
  redirectChain: string[];
  httpStatus: number | null;
  latencyMs: number;
  status: ProviderHealthStatus;
  reason: string;
  checkedAt: string;
}

export interface ProviderMonitorState {
  status: ProviderHealthStatus;
  resolvedHost: string | null;
  lastAlertedAt: string | null;
  lastCheckedAt: string;
  lastReason: string;
}

export interface MonitorSummary {
  checkedAt: string;
  total: number;
  healthy: number;
  domainChanged: number;
  unreachable: number;
  degraded: number;
  results: ProviderCheckResult[];
  alertsTriggered: string[];
  recoveries: string[];
  emailSent: boolean;
  emailProvider: string | null;
  emailError: string | null;
  telegramSent: boolean;
  telegramError: string | null;
  webhookSent: boolean;
}

interface EnvLike {
  PROVIDERS?: unknown;
  providers?: unknown;
  TELEGRAM_BOT_TOKEN?: unknown;
  TELEGRAM_CHAT_ID?: unknown;
  ADMIN_ALERT_EMAIL?: unknown;
  ALERT_FROM_EMAIL?: unknown;
  RESEND_API_KEY?: unknown;
  BREVO_API_KEY?: unknown;
  ALERT_WEBHOOK_URL?: unknown;
  ALERT_COOLDOWN_MINUTES?: unknown;
  PROVIDER_MONITOR_KV?: {
    get(key: string): Promise<string | null>;
    put(key: string, value: string): Promise<void>;
  };
}

const STATE_KEY = "provider_monitor_state_v1";
const OVERRIDES_KEY = "provider_domain_overrides_v1";
const DELETED_KEY = "provider_deleted_v1";
const REQUEST_TIMEOUT_MS = 10000;
const MAX_REDIRECTS = 6;
const DEFAULT_COOLDOWN_MINUTES = 360;
const BROWSER_UA =
  "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

let memoryState: Record<string, ProviderMonitorState> = {};

function readEnvString(env: EnvLike, key: keyof EnvLike): string {
  const val = env[key];
  return typeof val === "string" ? val.trim() : "";
}

function normalizeHost(rawUrl: string): string {
  try {
    return new URL(rawUrl).hostname.toLowerCase().replace(/^www\./, "");
  } catch {
    return "";
  }
}

export function parseProviderDomains(env: Record<string, unknown>): Record<string, string> {
  const raw = env.PROVIDERS ?? env.providers;
  let parsed: Record<string, string> = {};

  if (typeof raw === "string" && raw.trim().length > 0) {
    try {
      const candidate = JSON.parse(raw);
      if (candidate && typeof candidate === "object" && !Array.isArray(candidate)) {
        parsed = candidate as Record<string, string>;
      }
    } catch {
      parsed = {};
    }
  } else if (raw && typeof raw === "object" && !Array.isArray(raw)) {
    parsed = raw as Record<string, string>;
  }

  const providers: Record<string, string> = {};
  for (const [k, v] of Object.entries(parsed)) {
    if (typeof v === "string" && v.trim().startsWith("http")) {
      providers[k.trim()] = v.trim();
    }
  }
  return providers;
}

async function fetchHop(url: string, method: "HEAD" | "GET"): Promise<Response> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);
  try {
    return await fetch(url, {
      method,
      redirect: "manual",
      signal: controller.signal,
      headers: {
        "User-Agent": BROWSER_UA,
        Accept: "text/html,application/xhtml+xml,application/json;q=0.9,*/*;q=0.8",
        "Accept-Language": "en-US,en;q=0.9",
      },
    });
  } finally {
    clearTimeout(timer);
  }
}

async function traceRedirects(
  startUrl: string,
  method: "HEAD" | "GET"
): Promise<{ response: Response; finalUrl: string; redirectChain: string[] }> {
  const chain: string[] = [startUrl];
  const visited = new Set<string>([startUrl]);
  let currentUrl = startUrl;
  let lastResponse = await fetchHop(currentUrl, method);

  for (let hop = 0; hop < MAX_REDIRECTS; hop++) {
    const status = lastResponse.status;
    if (status < 300 || status >= 400) break;
    const location = lastResponse.headers.get("location");
    if (!location) break;
    let nextUrl: string;
    try {
      nextUrl = new URL(location, currentUrl).toString();
    } catch {
      break;
    }
    if (visited.has(nextUrl)) break;
    visited.add(nextUrl);
    chain.push(nextUrl);
    currentUrl = nextUrl;
    lastResponse = await fetchHop(currentUrl, method);
  }

  return {
    response: lastResponse,
    finalUrl: currentUrl,
    redirectChain: chain,
  };
}

async function checkSingleProvider(provider: string, configuredUrl: string): Promise<ProviderCheckResult> {
  const startedAt = Date.now();
  const checkedAt = new Date().toISOString();
  const configuredHost = normalizeHost(configuredUrl);

  if (!configuredHost) {
    return {
      provider,
      configuredUrl,
      configuredHost: "",
      resolvedUrl: null,
      resolvedHost: null,
      redirectChain: [],
      httpStatus: null,
      latencyMs: 0,
      status: "unreachable",
      reason: "Invalid configured URL",
      checkedAt,
    };
  }

  let traced: { response: Response; finalUrl: string; redirectChain: string[] } | null = null;
  let lastError = "";

  try {
    traced = await traceRedirects(configuredUrl, "HEAD");
    const s = traced.response.status;
    if (s === 405 || s === 403 || s === 404 || s === 400 || s === 501) {
      traced = await traceRedirects(configuredUrl, "GET");
    }
  } catch (err: unknown) {
    lastError = err instanceof Error ? err.message : String(err);
    try {
      traced = await traceRedirects(configuredUrl, "GET");
    } catch (fallbackErr: unknown) {
      lastError = fallbackErr instanceof Error ? fallbackErr.message : lastError || String(fallbackErr);
    }
  }

  const latencyMs = Date.now() - startedAt;

  if (!traced) {
    return {
      provider,
      configuredUrl,
      configuredHost,
      resolvedUrl: null,
      resolvedHost: null,
      redirectChain: [configuredUrl],
      httpStatus: null,
      latencyMs,
      status: "unreachable",
      reason: lastError || "Network timeout or DNS resolution failed",
      checkedAt,
    };
  }

  const { response, finalUrl, redirectChain } = traced;
  const resolvedUrl = finalUrl || response.url || configuredUrl;
  const resolvedHost = normalizeHost(resolvedUrl) || configuredHost;
  const status = response.status;
  const hostChanged = resolvedHost !== configuredHost;

  if (status >= 500 || status === 404 || status === 410) {
    return {
      provider,
      configuredUrl,
      configuredHost,
      resolvedUrl,
      resolvedHost,
      redirectChain,
      httpStatus: status,
      latencyMs,
      status: hostChanged ? "domain_changed" : "unreachable",
      reason: hostChanged
        ? `Redirected from ${configuredHost} to ${resolvedHost} (HTTP ${status})`
        : `HTTP ${status} returned at ${resolvedUrl}`,
      checkedAt,
    };
  }

  if (hostChanged) {
    return {
      provider,
      configuredUrl,
      configuredHost,
      resolvedUrl,
      resolvedHost,
      redirectChain,
      httpStatus: status,
      latencyMs,
      status: "domain_changed",
      reason: `Domain changed from ${configuredHost} to ${resolvedHost} (HTTP ${status})`,
      checkedAt,
    };
  }

  if (status === 403 || status === 429) {
    return {
      provider,
      configuredUrl,
      configuredHost,
      resolvedUrl,
      resolvedHost,
      redirectChain,
      httpStatus: status,
      latencyMs,
      status: "degraded",
      reason: `Reachable but returned HTTP ${status} (possible bot protection or rate limit)`,
      checkedAt,
    };
  }

  return {
    provider,
    configuredUrl,
    configuredHost,
    resolvedUrl,
    resolvedHost,
    redirectChain,
    httpStatus: status,
    latencyMs,
    status: "healthy",
    reason: `OK (HTTP ${status})`,
    checkedAt,
  };
}

async function loadState(env: EnvLike): Promise<Record<string, ProviderMonitorState>> {
  if (env.PROVIDER_MONITOR_KV) {
    try {
      const raw = await env.PROVIDER_MONITOR_KV.get(STATE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && typeof parsed === "object" && !Array.isArray(parsed)) {
          return parsed as Record<string, ProviderMonitorState>;
        }
      }
    } catch {
      return { ...memoryState };
    }
  }
  return { ...memoryState };
}

async function saveState(env: EnvLike, nextState: Record<string, ProviderMonitorState>): Promise<void> {
  memoryState = { ...nextState };
  if (env.PROVIDER_MONITOR_KV) {
    try {
      await env.PROVIDER_MONITOR_KV.put(STATE_KEY, JSON.stringify(nextState));
    } catch {
    }
  }
}

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function buildAlertEmail(
  issues: ProviderCheckResult[],
  recoveries: ProviderCheckResult[],
  checkedAt: string
): { subject: string; text: string; html: string } {
  const issueNames = issues.map((i) => i.provider);
  const subject =
    issues.length > 0
      ? `[SumanMovies Alert] ${issues.length} provider issue${issues.length === 1 ? "" : "s"}: ${issueNames.slice(0, 3).join(", ")}${issueNames.length > 3 ? "…" : ""}`
      : `[SumanMovies Recovered] ${recoveries.length} provider${recoveries.length === 1 ? "" : "s"} back online`;

  const textLines: string[] = [
    "SumanMovies Provider Domain Monitor",
    `Checked at (UTC): ${checkedAt}`,
    "",
  ];

  if (issues.length > 0) {
    textLines.push("AFFECTED PROVIDERS:");
    for (const item of issues) {
      textLines.push(
        `- ${item.provider} [${item.status.toUpperCase()}] | Configured: ${item.configuredUrl} | Detected: ${item.resolvedUrl || "Unreachable"} | Status: ${item.httpStatus ?? "N/A"} | Reason: ${item.reason}`
      );
    }
    textLines.push("");
    textLines.push("Action Required: Update the PROVIDERS JSON variable in Cloudflare Worker (api-sumanmovies-backend) to keep the app running smoothly.");
    textLines.push("");
  }

  if (recoveries.length > 0) {
    textLines.push("RECOVERED PROVIDERS:");
    for (const item of recoveries) {
      textLines.push(`- ${item.provider}: ${item.configuredUrl} (HTTP ${item.httpStatus ?? "N/A"}, ${item.latencyMs}ms)`);
    }
    textLines.push("");
  }

  const issueRows = issues
    .map((item) => {
      const badgeColor =
        item.status === "domain_changed"
          ? "#F59E0B"
          : item.status === "unreachable"
          ? "#EF4444"
          : "#3B82F6";
      const badgeLabel =
        item.status === "domain_changed"
          ? "DOMAIN CHANGED"
          : item.status === "unreachable"
          ? "UNREACHABLE"
          : "DEGRADED";
      return `
        <tr>
          <td style="padding:10px 12px;border-bottom:1px solid #26262e;font-weight:600;color:#ffffff;">${escapeHtml(item.provider)}</td>
          <td style="padding:10px 12px;border-bottom:1px solid #26262e;">
            <span style="display:inline-block;padding:3px 8px;border-radius:999px;font-size:11px;font-weight:700;background:${badgeColor};color:#000000;">${badgeLabel}</span>
          </td>
          <td style="padding:10px 12px;border-bottom:1px solid #26262e;color:#d4d4d8;font-size:13px;">${escapeHtml(item.configuredHost || item.configuredUrl)}</td>
          <td style="padding:10px 12px;border-bottom:1px solid #26262e;color:#fbbf24;font-size:13px;">${escapeHtml(item.resolvedHost || "Unreachable")}</td>
          <td style="padding:10px 12px;border-bottom:1px solid #26262e;color:#a1a1aa;font-size:13px;">${escapeHtml(item.reason)}</td>
        </tr>`;
    })
    .join("");

  const recoverySection =
    recoveries.length > 0
      ? `<div style="margin-top:20px;padding:12px 14px;border-radius:10px;background:#0d2818;border:1px solid #166534;color:#86efac;font-size:13px;">
          <strong>Recovered:</strong> ${recoveries.map((r) => escapeHtml(r.provider)).join(", ")}
        </div>`
      : "";

  const html = `<!doctype html>
<html>
  <body style="margin:0;padding:24px;background:#09090b;font-family:Inter,Segoe UI,Arial,sans-serif;color:#f4f4f5;">
    <div style="max-width:760px;margin:0 auto;background:#111115;border:1px solid #27272a;border-radius:14px;overflow:hidden;">
      <div style="padding:20px 24px;border-bottom:1px solid #27272a;background:#16161d;">
        <div style="font-size:18px;font-weight:700;color:#ffffff;">SumanMovies Provider Alert</div>
        <div style="margin-top:4px;font-size:13px;color:#a1a1aa;">Checked at ${escapeHtml(checkedAt)} (UTC)</div>
      </div>
      <div style="padding:20px 24px;">
        ${
          issues.length > 0
            ? `<table style="width:100%;border-collapse:collapse;text-align:left;">
                <thead>
                  <tr style="font-size:11px;text-transform:uppercase;letter-spacing:0.05em;color:#a1a1aa;">
                    <th style="padding:8px 12px;border-bottom:1px solid #27272a;">Provider</th>
                    <th style="padding:8px 12px;border-bottom:1px solid #27272a;">Status</th>
                    <th style="padding:8px 12px;border-bottom:1px solid #27272a;">Configured</th>
                    <th style="padding:8px 12px;border-bottom:1px solid #27272a;">Detected</th>
                    <th style="padding:8px 12px;border-bottom:1px solid #27272a;">Details</th>
                  </tr>
                </thead>
                <tbody>${issueRows}</tbody>
              </table>
              <div style="margin-top:18px;padding:12px 14px;border-radius:10px;background:#1f1608;border:1px solid #78350f;color:#fde68a;font-size:13px;">
                <strong>Action Required:</strong> Update the <code>PROVIDERS</code> variable in Cloudflare Worker <code>api-sumanmovies-backend</code> so the app stays uninterrupted.
              </div>`
            : `<p style="margin:0;color:#86efac;font-size:14px;">All previously affected providers are reachable again.</p>`
        }
        ${recoverySection}
      </div>
    </div>
  </body>
</html>`;

  return { subject, text: textLines.join("\n"), html };
}

async function sendEmailNotification(
  env: EnvLike,
  subject: string,
  text: string,
  html: string
): Promise<{ sent: boolean; provider: string | null; error: string | null }> {
  const adminEmail = readEnvString(env, "ADMIN_ALERT_EMAIL");
  const fromEmail = readEnvString(env, "ALERT_FROM_EMAIL");
  const resendKey = readEnvString(env, "RESEND_API_KEY");
  const brevoKey = readEnvString(env, "BREVO_API_KEY");

  if (!adminEmail || !fromEmail) {
    return {
      sent: false,
      provider: null,
      error: "ADMIN_ALERT_EMAIL or ALERT_FROM_EMAIL is not configured",
    };
  }

  const recipients = adminEmail
    .split(",")
    .map((email) => email.trim())
    .filter((email) => email.includes("@"));

  if (recipients.length === 0) {
    return { sent: false, provider: null, error: "No valid recipient email in ADMIN_ALERT_EMAIL" };
  }

  if (resendKey) {
    try {
      const res = await fetch("https://api.resend.com/emails", {
        method: "POST",
        headers: {
          Authorization: `Bearer ${resendKey}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          from: fromEmail,
          to: recipients,
          subject,
          text,
          html,
        }),
      });
      if (!res.ok) {
        const body = await res.text().catch(() => "");
        return { sent: false, provider: "resend", error: `HTTP ${res.status}: ${body.slice(0, 200)}` };
      }
      return { sent: true, provider: "resend", error: null };
    } catch (err: unknown) {
      return {
        sent: false,
        provider: "resend",
        error: err instanceof Error ? err.message : String(err),
      };
    }
  }

  if (brevoKey) {
    try {
      const res = await fetch("https://api.brevo.com/v3/smtp/email", {
        method: "POST",
        headers: {
          "api-key": brevoKey,
          "Content-Type": "application/json",
          Accept: "application/json",
        },
        body: JSON.stringify({
          sender: { email: fromEmail, name: "SumanMovies Monitor" },
          to: recipients.map((email) => ({ email })),
          subject,
          textContent: text,
          htmlContent: html,
        }),
      });
      if (!res.ok) {
        const body = await res.text().catch(() => "");
        return { sent: false, provider: "brevo", error: `HTTP ${res.status}: ${body.slice(0, 200)}` };
      }
      return { sent: true, provider: "brevo", error: null };
    } catch (err: unknown) {
      return {
        sent: false,
        provider: "brevo",
        error: err instanceof Error ? err.message : String(err),
      };
    }
  }

  return {
    sent: false,
    provider: null,
    error: "No email provider secret configured (set RESEND_API_KEY or BREVO_API_KEY)",
  };
}

function buildTelegramMessage(
  issues: ProviderCheckResult[],
  recoveries: ProviderCheckResult[],
  checkedAt: string
): string {
  const lines: string[] = [];

  if (issues.length > 0) {
    lines.push(`<b>SumanMovies Provider Alert</b> (${issues.length} issue${issues.length === 1 ? "" : "s"})`);
    lines.push(`<i>${escapeHtml(checkedAt)} (UTC)</i>`);
    lines.push("");
    for (const item of issues) {
      const icon =
        item.status === "domain_changed"
          ? "⚠️"
          : item.status === "unreachable"
          ? "🔴"
          : "🟡";
      const label =
        item.status === "domain_changed"
          ? "DOMAIN CHANGED"
          : item.status === "unreachable"
          ? "UNREACHABLE"
          : "DEGRADED";
      lines.push(`${icon} <b>${escapeHtml(item.provider)}</b> — <code>${label}</code>`);
      lines.push(`Configured: <code>${escapeHtml(item.configuredHost || item.configuredUrl)}</code>`);
      lines.push(`Detected: <code>${escapeHtml(item.resolvedHost || "Unreachable")}</code>`);
      if (item.redirectChain.length > 1) {
        lines.push(`Redirects: <code>${escapeHtml(item.redirectChain.join(" → "))}</code>`);
      }
      lines.push(`Details: ${escapeHtml(item.reason)}`);
      lines.push("");
    }
    lines.push("Update <code>PROVIDERS</code> in Cloudflare Worker <code>api-sumanmovies-backend</code>.");
  }

  if (recoveries.length > 0) {
    if (lines.length > 0) lines.push("");
    lines.push(`✅ <b>Recovered</b> (${recoveries.length})`);
    for (const item of recoveries) {
      lines.push(`• <b>${escapeHtml(item.provider)}</b> — <code>${escapeHtml(item.configuredHost || item.configuredUrl)}</code> (HTTP ${item.httpStatus ?? "N/A"}, ${item.latencyMs}ms)`);
    }
  }

  const full = lines.join("\n");
  return full.length > 3900 ? `${full.slice(0, 3890)}…` : full;
}

export async function loadDomainOverrides(env: Record<string, unknown>): Promise<Record<string, string>> {
  const typedEnv = env as EnvLike;
  if (!typedEnv.PROVIDER_MONITOR_KV) return {};
  try {
    const raw = await typedEnv.PROVIDER_MONITOR_KV.get(OVERRIDES_KEY);
    if (!raw) return {};
    const parsed = JSON.parse(raw);
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) return {};
    const out: Record<string, string> = {};
    for (const [k, v] of Object.entries(parsed)) {
      if (typeof v === "string" && /^https?:\/\//i.test(v.trim())) {
        out[k.trim()] = v.trim();
      }
    }
    return out;
  } catch {
    return {};
  }
}

export async function loadDeletedProviders(env: Record<string, unknown>): Promise<string[]> {
  const typedEnv = env as EnvLike;
  if (!typedEnv.PROVIDER_MONITOR_KV) return [];
  try {
    const raw = await typedEnv.PROVIDER_MONITOR_KV.get(DELETED_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed
      .filter((item): item is string => typeof item === "string" && item.trim().length > 0)
      .map((item) => item.trim());
  } catch {
    return [];
  }
}

export async function getEffectiveProviderDomains(
  env: Record<string, unknown>
): Promise<{ providers: Record<string, string>; overrides: Record<string, string>; deleted: string[] }> {
  const base = parseProviderDomains(env);
  const overrides = await loadDomainOverrides(env);
  const deleted = await loadDeletedProviders(env);
  const deletedLower = new Set(deleted.map((d) => d.toLowerCase()));
  const merged: Record<string, string> = {};
  for (const [k, v] of Object.entries(base)) {
    if (!deletedLower.has(k.toLowerCase())) {
      merged[k] = v;
    }
  }
  for (const [k, v] of Object.entries(overrides)) {
    if (!deletedLower.has(k.toLowerCase())) {
      merged[k] = v;
    }
  }
  return { providers: merged, overrides, deleted };
}

export function normalizeProviderUrl(rawUrl: string): string | null {
  const trimmed = rawUrl.trim();
  if (!trimmed) return null;
  const withScheme = /^https?:\/\//i.test(trimmed) ? trimmed : `https://${trimmed}`;
  try {
    const parsed = new URL(withScheme);
    if (parsed.protocol !== "https:" && parsed.protocol !== "http:") return null;
    if (!parsed.hostname || !parsed.hostname.includes(".")) return null;
    if (!parsed.pathname || parsed.pathname === "/") {
      return `${parsed.origin}/`;
    }
    return parsed.toString();
  } catch {
    return null;
  }
}

export function resolveCanonicalProviderName(
  input: string,
  providers: Record<string, string>
): string {
  const needle = input.trim().toLowerCase();
  for (const existing of Object.keys(providers)) {
    if (existing.toLowerCase() === needle) return existing;
  }
  return input.trim();
}

export async function setDomainOverride(
  env: Record<string, unknown>,
  providerInput: string,
  rawUrl: string
): Promise<{ ok: boolean; error?: string; provider?: string; url?: string }> {
  const typedEnv = env as EnvLike;
  if (!typedEnv.PROVIDER_MONITOR_KV) {
    return { ok: false, error: "PROVIDER_MONITOR_KV is not bound to this Worker." };
  }
  const normalizedUrl = normalizeProviderUrl(rawUrl);
  if (!normalizedUrl) {
    return { ok: false, error: "Invalid URL. Example: https://histream.app/" };
  }
  const base = parseProviderDomains(env);
  const overrides = await loadDomainOverrides(env);
  const canonicalName = resolveCanonicalProviderName(providerInput, { ...base, ...overrides });
  if (!canonicalName) {
    return { ok: false, error: "Missing provider name." };
  }
  overrides[canonicalName] = normalizedUrl;
  await typedEnv.PROVIDER_MONITOR_KV.put(OVERRIDES_KEY, JSON.stringify(overrides));
  const deleted = await loadDeletedProviders(env);
  const nextDeleted = deleted.filter((d) => d.toLowerCase() !== canonicalName.toLowerCase());
  if (nextDeleted.length !== deleted.length) {
    await typedEnv.PROVIDER_MONITOR_KV.put(DELETED_KEY, JSON.stringify(nextDeleted));
  }
  const state = await loadState(typedEnv);
  if (state[canonicalName]) {
    delete state[canonicalName];
    await saveState(typedEnv, state);
  }
  return { ok: true, provider: canonicalName, url: normalizedUrl };
}

export async function deleteProviderDomain(
  env: Record<string, unknown>,
  providerInput: string
): Promise<{ ok: boolean; error?: string; provider?: string; previousUrl?: string | null }> {
  const typedEnv = env as EnvLike;
  if (!typedEnv.PROVIDER_MONITOR_KV) {
    return { ok: false, error: "PROVIDER_MONITOR_KV is not bound to this Worker." };
  }
  const base = parseProviderDomains(env);
  const overrides = await loadDomainOverrides(env);
  const deleted = await loadDeletedProviders(env);
  const allKnown = { ...base, ...overrides };
  const canonicalName = resolveCanonicalProviderName(providerInput, allKnown);
  const previousUrl = allKnown[canonicalName] ?? null;

  if (!previousUrl) {
    return { ok: false, error: `Provider ${canonicalName} was not found.` };
  }

  if (overrides[canonicalName]) {
    delete overrides[canonicalName];
    await typedEnv.PROVIDER_MONITOR_KV.put(OVERRIDES_KEY, JSON.stringify(overrides));
  }

  if (!deleted.some((d) => d.toLowerCase() === canonicalName.toLowerCase())) {
    deleted.push(canonicalName);
    await typedEnv.PROVIDER_MONITOR_KV.put(DELETED_KEY, JSON.stringify(deleted));
  }

  const state = await loadState(typedEnv);
  if (state[canonicalName]) {
    delete state[canonicalName];
    await saveState(typedEnv, state);
  }

  return { ok: true, provider: canonicalName, previousUrl };
}

export async function resetDomainOverride(
  env: Record<string, unknown>,
  providerInput: string
): Promise<{ ok: boolean; error?: string; provider?: string; fallbackUrl?: string | null }> {
  const typedEnv = env as EnvLike;
  if (!typedEnv.PROVIDER_MONITOR_KV) {
    return { ok: false, error: "PROVIDER_MONITOR_KV is not bound to this Worker." };
  }
  const base = parseProviderDomains(env);
  const overrides = await loadDomainOverrides(env);
  const deleted = await loadDeletedProviders(env);
  const canonicalName = resolveCanonicalProviderName(providerInput, { ...base, ...overrides });
  const hadOverride = Boolean(overrides[canonicalName]);
  const wasDeleted = deleted.some((d) => d.toLowerCase() === canonicalName.toLowerCase());

  if (!hadOverride && !wasDeleted) {
    return { ok: false, error: `No Telegram override or deletion found for ${canonicalName}.` };
  }

  if (hadOverride) {
    delete overrides[canonicalName];
    await typedEnv.PROVIDER_MONITOR_KV.put(OVERRIDES_KEY, JSON.stringify(overrides));
  }
  if (wasDeleted) {
    const nextDeleted = deleted.filter((d) => d.toLowerCase() !== canonicalName.toLowerCase());
    await typedEnv.PROVIDER_MONITOR_KV.put(DELETED_KEY, JSON.stringify(nextDeleted));
  }
  const state = await loadState(typedEnv);
  if (state[canonicalName]) {
    delete state[canonicalName];
    await saveState(typedEnv, state);
  }
  return { ok: true, provider: canonicalName, fallbackUrl: base[canonicalName] ?? null };
}

export async function getLastMonitorState(
  env: Record<string, unknown>
): Promise<Record<string, ProviderMonitorState>> {
  return loadState(env as EnvLike);
}

export function buildDomainUpdateButtons(
  issues: ProviderCheckResult[]
): Array<Array<{ text: string; callback_data: string }>> {
  const buttons: Array<Array<{ text: string; callback_data: string }>> = [];
  const updatable = issues.filter(
    (item) =>
      item.status === "domain_changed" &&
      Boolean(item.resolvedHost) &&
      item.resolvedHost !== item.configuredHost &&
      (item.httpStatus === null || item.httpStatus < 500)
  );
  if (updatable.length >= 2) {
    buttons.push([
      {
        text: `⚡ Update All Domains (${updatable.length})`,
        callback_data: "upd_all",
      },
    ]);
  }
  for (const item of updatable) {
    const callbackData = `upd:${item.provider}`;
    if (callbackData.length <= 64) {
      buttons.push([
        {
          text: `✅ Update ${item.provider} → ${item.resolvedHost}`,
          callback_data: callbackData,
        },
      ]);
    }
  }
  return buttons;
}

export async function sendTelegramNotification(
  env: EnvLike,
  issues: ProviderCheckResult[],
  recoveries: ProviderCheckResult[],
  checkedAt: string
): Promise<{ sent: boolean; error: string | null }> {
  const botToken = readEnvString(env, "TELEGRAM_BOT_TOKEN");
  const rawChatIds = readEnvString(env, "TELEGRAM_CHAT_ID");

  if (!botToken || !rawChatIds) {
    return {
      sent: false,
      error: "TELEGRAM_BOT_TOKEN or TELEGRAM_CHAT_ID is not configured",
    };
  }

  const chatIds = rawChatIds
    .split(",")
    .map((id) => id.trim())
    .filter((id) => id.length > 0);

  if (chatIds.length === 0) {
    return { sent: false, error: "No valid chat ID in TELEGRAM_CHAT_ID" };
  }

  const message = buildTelegramMessage(issues, recoveries, checkedAt);
  const inlineKeyboard = buildDomainUpdateButtons(issues);
  let sentAny = false;
  const errors: string[] = [];

  for (const chatId of chatIds) {
    try {
      const payload: Record<string, unknown> = {
        chat_id: chatId,
        text: message,
        parse_mode: "HTML",
        disable_web_page_preview: true,
      };
      if (inlineKeyboard.length > 0) {
        payload.reply_markup = { inline_keyboard: inlineKeyboard };
      }
      const res = await fetch(`https://api.telegram.org/bot${botToken}/sendMessage`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      });
      if (!res.ok) {
        const body = await res.text().catch(() => "");
        errors.push(`chat ${chatId}: HTTP ${res.status} ${body.slice(0, 160)}`);
      } else {
        sentAny = true;
      }
    } catch (err: unknown) {
      errors.push(`chat ${chatId}: ${err instanceof Error ? err.message : String(err)}`);
    }
  }

  return {
    sent: sentAny,
    error: errors.length > 0 ? errors.join(" | ") : null,
  };
}

async function sendWebhookNotification(
  env: EnvLike,
  subject: string,
  text: string
): Promise<boolean> {
  const webhookUrl = readEnvString(env, "ALERT_WEBHOOK_URL");
  if (!webhookUrl) return false;
  try {
    const res = await fetch(webhookUrl, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        content: `**${subject}**\n${text}`,
        text: `${subject}\n${text}`,
      }),
    });
    return res.ok;
  } catch {
    return false;
  }
}

export async function runProviderHealthCheck(
  env: Record<string, unknown>,
  options: { sendAlerts?: boolean; forceAlert?: boolean } = {}
): Promise<MonitorSummary> {
  const typedEnv = env as EnvLike;
  const sendAlerts = options.sendAlerts ?? false;
  const forceAlert = options.forceAlert ?? false;
  const checkedAt = new Date().toISOString();
  const { providers } = await getEffectiveProviderDomains(env);
  const entries = Object.entries(providers);

  const results = await Promise.all(
    entries.map(([name, url]) => checkSingleProvider(name, url))
  );

  const cooldownRaw = Number(readEnvString(typedEnv, "ALERT_COOLDOWN_MINUTES"));
  const cooldownMs =
    (Number.isFinite(cooldownRaw) && cooldownRaw > 0 ? cooldownRaw : DEFAULT_COOLDOWN_MINUTES) *
    60 *
    1000;

  const previousState = await loadState(typedEnv);
  const nextState: Record<string, ProviderMonitorState> = {};
  const toAlert: ProviderCheckResult[] = [];
  const recoveries: ProviderCheckResult[] = [];
  const nowMs = Date.now();

  for (const result of results) {
    const prev = previousState[result.provider];
    let lastAlertedAt = prev?.lastAlertedAt ?? null;

    if (result.status === "healthy") {
      if (prev && (prev.status === "domain_changed" || prev.status === "unreachable")) {
        recoveries.push(result);
        lastAlertedAt = null;
      }
    } else if (result.status === "domain_changed" || result.status === "unreachable") {
      const sameIssue =
        prev &&
        prev.status === result.status &&
        prev.resolvedHost === result.resolvedHost;
      const lastMs = lastAlertedAt ? Date.parse(lastAlertedAt) : 0;
      const cooldownExpired = !lastMs || nowMs - lastMs >= cooldownMs;
      if (forceAlert || !sameIssue || cooldownExpired) {
        toAlert.push(result);
      }
    }

    nextState[result.provider] = {
      status: result.status,
      resolvedHost: result.resolvedHost,
      lastAlertedAt,
      lastCheckedAt: result.checkedAt,
      lastReason: result.reason,
    };
  }

  let emailSent = false;
  let emailProvider: string | null = null;
  let emailError: string | null = null;
  let telegramSent = false;
  let telegramError: string | null = null;
  let webhookSent = false;

  if (sendAlerts && (toAlert.length > 0 || recoveries.length > 0)) {
    const telegramResult = await sendTelegramNotification(typedEnv, toAlert, recoveries, checkedAt);
    telegramSent = telegramResult.sent;
    telegramError = telegramResult.error;

    const payload = buildAlertEmail(toAlert, recoveries, checkedAt);
    if (readEnvString(typedEnv, "RESEND_API_KEY") || readEnvString(typedEnv, "BREVO_API_KEY")) {
      const emailResult = await sendEmailNotification(typedEnv, payload.subject, payload.text, payload.html);
      emailSent = emailResult.sent;
      emailProvider = emailResult.provider;
      emailError = emailResult.error;
    }
    webhookSent = await sendWebhookNotification(typedEnv, payload.subject, payload.text);

    if (telegramSent || emailSent || webhookSent) {
      for (const alerted of toAlert) {
        nextState[alerted.provider].lastAlertedAt = checkedAt;
      }
    }
  }

  await saveState(typedEnv, nextState);

  return {
    checkedAt,
    total: results.length,
    healthy: results.filter((r) => r.status === "healthy").length,
    domainChanged: results.filter((r) => r.status === "domain_changed").length,
    unreachable: results.filter((r) => r.status === "unreachable").length,
    degraded: results.filter((r) => r.status === "degraded").length,
    results,
    alertsTriggered: toAlert.map((a) => a.provider),
    recoveries: recoveries.map((r) => r.provider),
    emailSent,
    emailProvider,
    emailError,
    telegramSent,
    telegramError,
    webhookSent,
  };
}
