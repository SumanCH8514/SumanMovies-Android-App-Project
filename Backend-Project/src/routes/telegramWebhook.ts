import { Hono } from "hono";
import {
  buildDomainUpdateButtons,
  deleteProviderDomain,
  getEffectiveProviderDomains,
  getLastMonitorState,
  resetDomainOverride,
  resolveCanonicalProviderName,
  runProviderHealthCheck,
  setDomainOverride,
} from "../services/providerMonitor";

export const telegramRouter = new Hono();

const DOMAINS_API_URL = "https://api.sumanmovies.sumanonline.com/api/v1/providers/domains";

function readEnv(env: Record<string, unknown>, key: string): string {
  const val = env[key];
  return typeof val === "string" ? val.trim() : "";
}

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

function isAuthorizedChat(env: Record<string, unknown>, chatId: string | number): boolean {
  const raw = readEnv(env, "TELEGRAM_CHAT_ID");
  if (!raw) return false;
  const allowed = raw
    .split(",")
    .map((id) => id.trim())
    .filter((id) => id.length > 0);
  return allowed.includes(String(chatId).trim());
}

async function telegramCall(
  botToken: string,
  method: string,
  body: Record<string, unknown>
): Promise<boolean> {
  try {
    const res = await fetch(`https://api.telegram.org/bot${botToken}/${method}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    });
    return res.ok;
  } catch {
    return false;
  }
}

async function sendReply(
  botToken: string,
  chatId: string | number,
  text: string,
  inlineKeyboard?: Array<Array<{ text: string; callback_data: string }>>
): Promise<void> {
  const payload: Record<string, unknown> = {
    chat_id: chatId,
    text: text.length > 3900 ? `${text.slice(0, 3890)}…` : text,
    parse_mode: "HTML",
    disable_web_page_preview: true,
  };
  if (inlineKeyboard && inlineKeyboard.length > 0) {
    payload.reply_markup = { inline_keyboard: inlineKeyboard };
  }
  await telegramCall(botToken, "sendMessage", payload);
}

telegramRouter.post("/setup-webhook", async (c) => {
  const env = (c.env || {}) as Record<string, unknown>;
  const adminSecret = readEnv(env, "ADMIN_ALERT_SECRET");
  if (!adminSecret) {
    return c.json({ error: "ADMIN_ALERT_SECRET is not configured" }, 503);
  }
  const authHeader = c.req.header("authorization") || "";
  const token = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
  if (!token || token !== adminSecret) {
    return c.json({ error: "Unauthorized" }, 401);
  }

  const botToken = readEnv(env, "TELEGRAM_BOT_TOKEN");
  const webhookSecret = readEnv(env, "TELEGRAM_WEBHOOK_SECRET");
  if (!botToken || !webhookSecret) {
    return c.json(
      { error: "TELEGRAM_BOT_TOKEN and TELEGRAM_WEBHOOK_SECRET must be configured" },
      503
    );
  }

  const host = c.req.header("host") || "api.sumanmovies.sumanonline.com";
  const webhookUrl = `https://${host}/api/v1/telegram/webhook`;
  const res = await fetch(`https://api.telegram.org/bot${botToken}/setWebhook`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      url: webhookUrl,
      secret_token: webhookSecret,
      allowed_updates: ["message", "callback_query"],
    }),
  });
  const data = await res.json().catch(() => ({}));
  return c.json({ webhookUrl, telegram: data }, res.ok ? 200 : 502);
});

telegramRouter.post("/webhook", async (c) => {
  const env = (c.env || {}) as Record<string, unknown>;
  const botToken = readEnv(env, "TELEGRAM_BOT_TOKEN");
  const webhookSecret = readEnv(env, "TELEGRAM_WEBHOOK_SECRET");

  if (!botToken || !webhookSecret) {
    return c.json({ error: "Telegram webhook is not configured" }, 503);
  }

  const incomingSecret = c.req.header("x-telegram-bot-api-secret-token") || "";
  if (incomingSecret !== webhookSecret) {
    return c.json({ error: "Forbidden" }, 403);
  }

  const update = await c.req.json().catch(() => null);
  if (!update || typeof update !== "object") {
    return c.json({ ok: true });
  }

  const callbackQuery = (update as Record<string, any>).callback_query;
  if (callbackQuery && callbackQuery.id) {
    const chatId = callbackQuery.message?.chat?.id ?? callbackQuery.from?.id;
    if (chatId === undefined || !isAuthorizedChat(env, chatId)) {
      await telegramCall(botToken, "answerCallbackQuery", {
        callback_query_id: callbackQuery.id,
        text: "Unauthorized chat.",
        show_alert: true,
      });
      return c.json({ ok: true });
    }

    const data = String(callbackQuery.data || "");
    if (data === "upd_all") {
      const state = await getLastMonitorState(env);
      const targets = Object.entries(state).filter(
        ([, entry]) => entry.status === "domain_changed" && Boolean(entry.resolvedHost)
      );
      if (targets.length === 0) {
        await telegramCall(botToken, "answerCallbackQuery", {
          callback_query_id: callbackQuery.id,
          text: "No pending domain changes found. Run /status first.",
          show_alert: true,
        });
        return c.json({ ok: true });
      }
      const updatedLines: string[] = [];
      const failedLines: string[] = [];
      for (const [providerName, entry] of targets) {
        const targetUrl = `https://${entry.resolvedHost}/`;
        const res = await setDomainOverride(env, providerName, targetUrl);
        if (res.ok) {
          updatedLines.push(`• <b>${escapeHtml(res.provider || providerName)}</b> → <code>${escapeHtml(res.url || targetUrl)}</code>`);
        } else {
          failedLines.push(`• <b>${escapeHtml(providerName)}</b>: ${escapeHtml(res.error || "Failed")}`);
        }
      }
      await telegramCall(botToken, "answerCallbackQuery", {
        callback_query_id: callbackQuery.id,
        text: `Updated ${updatedLines.length} domain${updatedLines.length === 1 ? "" : "s"}!`,
        show_alert: false,
      });
      const replyLines: string[] = [
        `✅ <b>Updated ${updatedLines.length} domain${updatedLines.length === 1 ? "" : "s"}</b>`,
        ...updatedLines,
      ];
      if (failedLines.length > 0) {
        replyLines.push("", "❌ <b>Failed:</b>", ...failedLines);
      }
      replyLines.push("", `Verify live: <a href="${DOMAINS_API_URL}">${DOMAINS_API_URL}</a>`);
      await sendReply(botToken, chatId, replyLines.join("\n"));
      return c.json({ ok: true });
    }

    if (data.startsWith("upd:")) {
      const providerName = data.slice(4).trim();
      const state = await getLastMonitorState(env);
      const entry = state[providerName];
      if (!entry?.resolvedHost) {
        await telegramCall(botToken, "answerCallbackQuery", {
          callback_query_id: callbackQuery.id,
          text: `No detected domain found for ${providerName}. Run /status first.`,
          show_alert: true,
        });
        return c.json({ ok: true });
      }

      const targetUrl = `https://${entry.resolvedHost}/`;
      const result = await setDomainOverride(env, providerName, targetUrl);
      if (!result.ok) {
        await telegramCall(botToken, "answerCallbackQuery", {
          callback_query_id: callbackQuery.id,
          text: result.error || "Update failed",
          show_alert: true,
        });
        await sendReply(
          botToken,
          chatId,
          `❌ Could not update <b>${escapeHtml(providerName)}</b>: ${escapeHtml(result.error || "Unknown error")}`
        );
        return c.json({ ok: true });
      }

      await telegramCall(botToken, "answerCallbackQuery", {
        callback_query_id: callbackQuery.id,
        text: `Updated ${result.provider} → ${entry.resolvedHost}`,
        show_alert: false,
      });
      await sendReply(
        botToken,
        chatId,
        `✅ Updated <b>${escapeHtml(result.provider || providerName)}</b>\nNew domain: <code>${escapeHtml(result.url || targetUrl)}</code>\nActive immediately for the Android app.\n\nVerify live: <a href="${DOMAINS_API_URL}">${DOMAINS_API_URL}</a>`
      );
      return c.json({ ok: true });
    }

    if (data.startsWith("del:")) {
      const providerName = data.slice(4).trim();
      const result = await deleteProviderDomain(env, providerName);
      if (!result.ok) {
        await telegramCall(botToken, "answerCallbackQuery", {
          callback_query_id: callbackQuery.id,
          text: result.error || "Delete failed",
          show_alert: true,
        });
        await sendReply(
          botToken,
          chatId,
          `❌ Could not delete <b>${escapeHtml(providerName)}</b>: ${escapeHtml(result.error || "Unknown error")}`
        );
        return c.json({ ok: true });
      }
      await telegramCall(botToken, "answerCallbackQuery", {
        callback_query_id: callbackQuery.id,
        text: `Deleted ${result.provider}`,
        show_alert: false,
      });
      await sendReply(
        botToken,
        chatId,
        `🗑 Deleted <b>${escapeHtml(result.provider || providerName)}</b>\nRemoved: <code>${escapeHtml(result.previousUrl || "N/A")}</code>\nUse <code>/reset ${escapeHtml(result.provider || providerName)}</code> anytime to restore it.\n\nVerify live: <a href="${DOMAINS_API_URL}">${DOMAINS_API_URL}</a>`
      );
      return c.json({ ok: true });
    }

    if (data === "del_cancel") {
      await telegramCall(botToken, "answerCallbackQuery", {
        callback_query_id: callbackQuery.id,
        text: "Cancelled",
        show_alert: false,
      });
      return c.json({ ok: true });
    }

    await telegramCall(botToken, "answerCallbackQuery", {
      callback_query_id: callbackQuery.id,
    });
    return c.json({ ok: true });
  }

  const message = (update as Record<string, any>).message;
  const chatId = message?.chat?.id;
  const rawText = typeof message?.text === "string" ? message.text.trim() : "";

  if (chatId === undefined || !rawText || !isAuthorizedChat(env, chatId)) {
    return c.json({ ok: true });
  }

  const parts = rawText.split(/\s+/);
  const command = parts[0].split("@")[0].toLowerCase();

  if (command === "/start" || command === "/help") {
    const kvBound = Boolean(env.PROVIDER_MONITOR_KV);
    const kvStatus = kvBound
      ? "✅ KV overrides enabled (instant updates active)"
      : "⚠️ Bind <code>PROVIDER_MONITOR_KV</code> to enable <code>/set</code>, <code>/reset</code>, and update buttons";
    await sendReply(
      botToken,
      chatId,
      [
        "<b>SumanMovies Provider Bot</b>",
        kvStatus,
        "",
        "<b>Commands:</b>",
        "/status — Live health summary of all providers",
        "/domains — List all active provider domains",
        "/set <code>&lt;Provider&gt; &lt;url&gt;</code> — Add or update a domain",
        "/update <code>&lt;Provider&gt; &lt;url&gt;</code> — Update an existing domain",
        "/delete <code>&lt;Provider&gt;</code> — Remove a domain from backend",
        "/reset <code>&lt;Provider&gt;</code> — Restore or revert to env.PROVIDERS",
      ].join("\n")
    );
    return c.json({ ok: true });
  }

  if (command === "/status") {
    const summary = await runProviderHealthCheck(env, { sendAlerts: false });
    const lines = [
      `<b>Provider Health</b> (${summary.total} total)`,
      `✅ Healthy: ${summary.healthy} | 🟡 Degraded: ${summary.degraded}`,
      `⚠️ Changed: ${summary.domainChanged} | 🔴 Unreachable: ${summary.unreachable}`,
    ];
    const problems = summary.results.filter(
      (r) => r.status === "domain_changed" || r.status === "unreachable"
    );
    if (problems.length > 0) {
      lines.push("");
      for (const item of problems) {
        const icon = item.status === "domain_changed" ? "⚠️" : "🔴";
        lines.push(
          `${icon} <b>${escapeHtml(item.provider)}</b>: <code>${escapeHtml(item.configuredHost)}</code> → <code>${escapeHtml(item.resolvedHost || "Unreachable")}</code> (HTTP ${item.httpStatus ?? "N/A"})`
        );
        if (item.redirectChain.length > 1) {
          lines.push(`   ↳ <code>${escapeHtml(item.redirectChain.join(" → "))}</code>`);
        }
      }
    }
    const buttons = buildDomainUpdateButtons(problems);
    await sendReply(botToken, chatId, lines.join("\n"), buttons);
    return c.json({ ok: true });
  }

  if (command === "/domains") {
    const { providers, overrides } = await getEffectiveProviderDomains(env);
    const names = Object.keys(providers).sort((a, b) => a.localeCompare(b));
    if (names.length === 0) {
      await sendReply(botToken, chatId, "No provider domains configured.");
      return c.json({ ok: true });
    }
    const lines = [`<b>Active Provider Domains</b> (${names.length})`];
    if (Object.keys(overrides).length > 0) {
      lines.push(`<i>${Object.keys(overrides).length} Telegram override(s) active</i>`);
    }
    lines.push("");
    for (const name of names) {
      const tag = overrides[name] ? " <b>[override]</b>" : "";
      lines.push(`• <b>${escapeHtml(name)}</b>${tag}: <code>${escapeHtml(providers[name])}</code>`);
    }
    await sendReply(botToken, chatId, lines.join("\n"));
    return c.json({ ok: true });
  }

  if (command === "/update") {
    if (parts.length < 3) {
      await sendReply(
        botToken,
        chatId,
        "Usage: <code>/update &lt;Provider&gt; &lt;https://new-domain.com/&gt;</code>\nExample: <code>/update 4KHDHub 4khdhub.lol</code>"
      );
      return c.json({ ok: true });
    }
    const providerArg = parts[1];
    const urlArg = parts[2];
    const { providers } = await getEffectiveProviderDomains(env);
    const canonicalName = resolveCanonicalProviderName(providerArg, providers);
    const previousUrl = providers[canonicalName];
    if (!previousUrl) {
      await sendReply(
        botToken,
        chatId,
        `❌ Provider <b>${escapeHtml(providerArg)}</b> was not found.\nUse <code>/domains</code> to see exact names, or <code>/set</code> to add a new provider.`
      );
      return c.json({ ok: true });
    }
    const result = await setDomainOverride(env, canonicalName, urlArg);
    if (!result.ok) {
      await sendReply(botToken, chatId, `❌ ${escapeHtml(result.error || "Failed to update domain.")}`);
      return c.json({ ok: true });
    }
    await sendReply(
      botToken,
      chatId,
      `✅ Updated <b>${escapeHtml(result.provider || canonicalName)}</b>\nPrevious: <code>${escapeHtml(previousUrl)}</code>\nNew domain: <code>${escapeHtml(result.url || urlArg)}</code>\nActive immediately for the Android app.\n\nVerify live: <a href="${DOMAINS_API_URL}">${DOMAINS_API_URL}</a>`
    );
    return c.json({ ok: true });
  }

  if (command === "/set") {
    if (parts.length < 3) {
      await sendReply(
        botToken,
        chatId,
        "Usage: <code>/set &lt;Provider&gt; &lt;https://new-domain.com/&gt;</code>"
      );
      return c.json({ ok: true });
    }
    const providerArg = parts[1];
    const urlArg = parts[2];
    const result = await setDomainOverride(env, providerArg, urlArg);
    if (!result.ok) {
      await sendReply(botToken, chatId, `❌ ${escapeHtml(result.error || "Failed to update domain.")}`);
      return c.json({ ok: true });
    }
    await sendReply(
      botToken,
      chatId,
      `✅ Updated <b>${escapeHtml(result.provider || providerArg)}</b>\nNew domain: <code>${escapeHtml(result.url || urlArg)}</code>\nActive immediately for the Android app.\n\nVerify live: <a href="${DOMAINS_API_URL}">${DOMAINS_API_URL}</a>`
    );
    return c.json({ ok: true });
  }

  if (command === "/delete") {
    if (parts.length < 2) {
      await sendReply(botToken, chatId, "Usage: <code>/delete &lt;Provider&gt;</code>");
      return c.json({ ok: true });
    }
    const providerArg = parts[1];
    const { providers } = await getEffectiveProviderDomains(env);
    const canonicalName = resolveCanonicalProviderName(providerArg, providers);
    const currentUrl = providers[canonicalName];
    if (!currentUrl) {
      await sendReply(
        botToken,
        chatId,
        `❌ Provider <b>${escapeHtml(canonicalName)}</b> is not currently active.`
      );
      return c.json({ ok: true });
    }
    const buttons = [
      [
        { text: `🗑 Confirm Delete ${canonicalName}`, callback_data: `del:${canonicalName}` },
        { text: "Cancel", callback_data: "del_cancel" },
      ],
    ];
    await sendReply(
      botToken,
      chatId,
      `⚠️ Remove <b>${escapeHtml(canonicalName)}</b> (<code>${escapeHtml(currentUrl)}</code>) from <code>/api/v1/providers/domains</code> and monitoring?`,
      buttons
    );
    return c.json({ ok: true });
  }

  if (command === "/reset") {
    if (parts.length < 2) {
      await sendReply(botToken, chatId, "Usage: <code>/reset &lt;Provider&gt;</code>");
      return c.json({ ok: true });
    }
    const providerArg = parts[1];
    const result = await resetDomainOverride(env, providerArg);
    if (!result.ok) {
      await sendReply(botToken, chatId, `❌ ${escapeHtml(result.error || "Failed to reset domain.")}`);
      return c.json({ ok: true });
    }
    const fallbackNote = result.fallbackUrl
      ? `<code>${escapeHtml(result.fallbackUrl)}</code>`
      : "removed (not in env.PROVIDERS)";
    await sendReply(
      botToken,
      chatId,
      `↩️ Reset <b>${escapeHtml(result.provider || providerArg)}</b> to env.PROVIDERS: ${fallbackNote}\n\nVerify live: <a href="${DOMAINS_API_URL}">${DOMAINS_API_URL}</a>`
    );
    return c.json({ ok: true });
  }

  return c.json({ ok: true });
});
