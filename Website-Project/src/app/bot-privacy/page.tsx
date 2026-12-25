import Link from "next/link";
import { siteConfig } from "@/config/site";
import { buildBreadcrumbJsonLd, createPageMetadata } from "@/lib/metadata";
import { Breadcrumbs } from "@/components/ui/Breadcrumbs";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";

export const metadata = createPageMetadata({
  title: "Bot Privacy Policy",
  description:
    "Privacy Policy for the SumanMovies Provider Monitor Telegram Bot, explaining what minimal data is processed, how access is restricted, and how Cloudflare KV is used.",
  path: "/bot-privacy",
});

export default function BotPrivacyPolicyPage() {
  return (
    <>
      <JsonLd
        data={buildBreadcrumbJsonLd([
          { name: "Home", path: "/" },
          { name: "Privacy Policy", path: "/privacy-policy" },
          { name: "Bot Privacy Policy", path: "/bot-privacy" },
        ])}
      />
      <Container className="py-12 md:py-16">
        <Breadcrumbs
          items={[
            { label: "Privacy Policy", href: "/privacy-policy" },
            { label: "Bot Privacy Policy" },
          ]}
        />
        <article className="max-w-3xl space-y-8">
          <header>
            <h1 className="text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
              Privacy Policy — SumanMovies Provider Monitor Bot
            </h1>
            <p className="mt-2 text-sm text-text-secondary">
              Effective Date: December 25, 2026
            </p>
            <p className="mt-3 rounded-[10px] border border-amber-500/30 bg-amber-500/10 px-4 py-3 text-xs leading-relaxed text-text-primary">
              Private Administrative Tool: This bot is intended solely for authorized SumanMovies
              administrators to monitor provider availability and manage domain overrides.
            </p>
          </header>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">1. Overview</h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              SumanMovies Provider Monitor Bot (&ldquo;the Bot&rdquo;) is a private administrative
              utility operated alongside {siteConfig.name} solely to monitor the reachability and
              domain status of configured backend streaming providers and apply authorized domain
              updates.
            </p>
          </section>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">2. Information Processed</h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              The Bot processes only the minimum data necessary to operate:
            </p>
            <ul className="list-disc space-y-2 pl-5 text-sm text-text-secondary">
              <li>
                <strong className="text-text-primary">Telegram Chat ID:</strong> Used strictly to
                verify that incoming commands and button actions originate from authorized
                administrators.
              </li>
              <li>
                <strong className="text-text-primary">Command Text &amp; Callback Actions:</strong>{" "}
                Processed in real time to execute commands (
                <code className="rounded bg-surface px-1.5 py-0.5">/start</code>,{" "}
                <code className="rounded bg-surface px-1.5 py-0.5">/status</code>,{" "}
                <code className="rounded bg-surface px-1.5 py-0.5">/domains</code>,{" "}
                <code className="rounded bg-surface px-1.5 py-0.5">/set</code>,{" "}
                <code className="rounded bg-surface px-1.5 py-0.5">/reset</code>) and inline
                domain-update buttons.
              </li>
              <li>
                <strong className="text-text-primary">
                  Provider Configuration &amp; Health Data:
                </strong>{" "}
                Public provider hostnames, HTTP status codes, redirect chains, latency
                measurements, and timestamps stored in Cloudflare KV (
                <code className="rounded bg-surface px-1.5 py-0.5">PROVIDER_MONITOR_KV</code>) for
                domain overrides and alert deduplication.
              </li>
            </ul>
            <p className="text-sm leading-relaxed text-text-secondary">
              The Bot does not collect names, phone numbers, email addresses, passwords, payment
              details, contacts, location data, or message history from unauthorized users.
            </p>
          </section>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">3. Unauthorized Messages</h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              Messages or button clicks from any Telegram chat ID not explicitly authorized in the
              backend environment are ignored and are not stored.
            </p>
          </section>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">
              4. Infrastructure &amp; Third-Party Services
            </h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              The Bot runs on Cloudflare Workers with Cloudflare KV storage and communicates through
              the Telegram Bot API to send alerts and process commands. Operational data is never
              sold, rented, or shared with advertisers or unrelated third parties.
            </p>
          </section>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">
              5. Data Retention &amp; Security
            </h2>
            <ul className="list-disc space-y-2 pl-5 text-sm text-text-secondary">
              <li>
                Incoming webhook requests are verified using Telegram&apos;s secret token header (
                <code className="rounded bg-surface px-1.5 py-0.5">
                  X-Telegram-Bot-Api-Secret-Token
                </code>
                ).
              </li>
              <li>
                Bot tokens, authorized chat IDs, and administrative secrets are stored exclusively
                as encrypted Cloudflare Worker secrets.
              </li>
              <li>
                Only the latest provider health snapshot and active domain overrides are retained in
                Cloudflare KV.
              </li>
            </ul>
          </section>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">6. Changes &amp; Contact</h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              This policy may be updated as the Bot evolves. For questions, removal of stored
              override data, or the main app policy, visit the{" "}
              <Link href="/privacy-policy" className="font-medium text-accent hover:underline">
                {siteConfig.name} Privacy Policy
              </Link>{" "}
              or submit an inquiry through the{" "}
              <a
                href={siteConfig.githubIssuesUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="font-medium text-accent hover:underline"
              >
                official GitHub repository
              </a>
              .
            </p>
          </section>
        </article>
      </Container>
    </>
  );
}
