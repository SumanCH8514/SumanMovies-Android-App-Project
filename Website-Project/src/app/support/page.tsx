import Link from "next/link";
import { BookOpen, Bug, ExternalLink, HelpCircle } from "lucide-react";
import { siteConfig } from "@/config/site";
import { buildBreadcrumbJsonLd, createPageMetadata } from "@/lib/metadata";
import { Breadcrumbs } from "@/components/ui/Breadcrumbs";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";

export const metadata = createPageMetadata({
  title: "Support",
  description:
    "Get help with SumanMovies installation, playback troubleshooting, and bug reporting through official GitHub Issues and documentation.",
  path: "/support",
});

export default function SupportPage() {
  return (
    <>
      <JsonLd
        data={buildBreadcrumbJsonLd([
          { name: "Home", path: "/" },
          { name: "Support", path: "/support" },
        ])}
      />
      <Container className="py-12 md:py-16">
        <Breadcrumbs items={[{ label: "Support" }]} />
        <header className="max-w-3xl">
          <h1 className="text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
            Help &amp; Support
          </h1>
          <p className="mt-3 text-base leading-relaxed text-text-secondary sm:text-lg">
            Need help installing SumanMovies or reporting a playback issue? Use the official
            documentation and GitHub issue tracker below.
          </p>
        </header>

        <div className="mt-10 grid grid-cols-1 gap-6 md:grid-cols-3">
          <article className="flex flex-col justify-between rounded-card border border-border bg-surface-elevated p-6">
            <div>
              <div className="flex h-10 w-10 items-center justify-center rounded-[10px] border border-border bg-surface text-accent">
                <Bug className="h-5 w-5" aria-hidden="true" />
              </div>
              <h2 className="mt-4 text-lg font-semibold text-text-primary">Report a Bug</h2>
              <p className="mt-2 text-sm leading-relaxed text-text-secondary">
                Include your Android version, device model, app version, and steps to reproduce when
                opening an issue.
              </p>
            </div>
            <a
              href={siteConfig.githubIssuesUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="mt-6 inline-flex min-h-[44px] items-center justify-center gap-2 rounded-[10px] bg-accent-button px-4 text-sm font-medium text-white transition-colors duration-150 hover:bg-accent-hover"
            >
              <span>Open GitHub Issues</span>
              <ExternalLink className="h-4 w-4" aria-hidden="true" />
            </a>
          </article>

          <article className="flex flex-col justify-between rounded-card border border-border bg-surface-elevated p-6">
            <div>
              <div className="flex h-10 w-10 items-center justify-center rounded-[10px] border border-border bg-surface text-accent">
                <BookOpen className="h-5 w-5" aria-hidden="true" />
              </div>
              <h2 className="mt-4 text-lg font-semibold text-text-primary">Installation Guide</h2>
              <p className="mt-2 text-sm leading-relaxed text-text-secondary">
                Step-by-step APK installation instructions, Play Protect guidance, and troubleshooting
                for package errors.
              </p>
            </div>
            <Link
              href="/installation"
              className="mt-6 inline-flex min-h-[44px] items-center justify-center rounded-[10px] border border-border bg-bg-secondary px-4 text-sm font-medium text-text-primary transition-colors duration-150 hover:bg-surface"
            >
              View Installation Guide
            </Link>
          </article>

          <article className="flex flex-col justify-between rounded-card border border-border bg-surface-elevated p-6">
            <div>
              <div className="flex h-10 w-10 items-center justify-center rounded-[10px] border border-border bg-surface text-accent">
                <HelpCircle className="h-5 w-5" aria-hidden="true" />
              </div>
              <h2 className="mt-4 text-lg font-semibold text-text-primary">
                Frequently Asked Questions
              </h2>
              <p className="mt-2 text-sm leading-relaxed text-text-secondary">
                Quick answers covering Android compatibility, Android TV status, subtitles, and
                offline MP4 downloads.
              </p>
            </div>
            <Link
              href="/faq"
              className="mt-6 inline-flex min-h-[44px] items-center justify-center rounded-[10px] border border-border bg-bg-secondary px-4 text-sm font-medium text-text-primary transition-colors duration-150 hover:bg-surface"
            >
              Browse FAQ
            </Link>
          </article>
        </div>
      </Container>
    </>
  );
}
