import Link from "next/link";
import { BookOpen, ExternalLink, ShieldCheck } from "lucide-react";
import { fetchGitHubReleases } from "@/lib/github";
import { buildBreadcrumbJsonLd, createPageMetadata } from "@/lib/metadata";
import { DownloadCenterCards } from "@/components/downloads/DownloadCenterCards";
import { Breadcrumbs } from "@/components/ui/Breadcrumbs";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";
import { siteConfig } from "@/config/site";

export const metadata = createPageMetadata({
  title: "Downloads",
  description:
    "Official Android APK downloads for SumanMovies from verified GitHub Releases. Ad-free, direct distribution with version and SHA-256 verification.",
  path: "/downloads",
});

export default async function DownloadsPage() {
  const releaseFeed = await fetchGitHubReleases();

  return (
    <>
      <JsonLd
        data={buildBreadcrumbJsonLd([
          { name: "Home", path: "/" },
          { name: "Downloads", path: "/downloads" },
        ])}
      />
      <Container className="py-12 md:py-16">
        <Breadcrumbs items={[{ label: "Downloads" }]} />
        <header className="max-w-3xl">
          <p className="text-xs font-semibold uppercase tracking-[0.18em] text-text-muted">
            Official Builds
          </p>
          <h1 className="mt-2.5 font-display text-[1.65rem] font-bold tracking-[-0.02em] whitespace-nowrap text-text-primary sm:text-4xl">
            Download SumanMovies
          </h1>
          <p className="mt-3 text-base leading-relaxed text-text-secondary sm:text-lg">
            Official Android APK releases are retrieved directly from GitHub Releases. Debug and
            test builds are automatically excluded from public distribution.
          </p>
        </header>

        <div className="mt-10">
          <DownloadCenterCards releaseFeed={releaseFeed} />
        </div>

        <section className="surface-panel mt-10 rounded-3xl p-6 sm:p-8">
          <div className="flex flex-col justify-between gap-6 lg:flex-row lg:items-center">
            <div className="min-w-0 max-w-3xl">
              <div className="flex items-center gap-3.5">
                <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full border border-border bg-surface text-text-primary">
                  <ShieldCheck className="h-5 w-5" aria-hidden="true" />
                </div>
                <h2 className="font-display text-lg font-semibold leading-snug text-text-primary sm:text-xl">
                  Release Verification &amp; Distribution Policy
                </h2>
              </div>

              <p className="mt-4 text-sm leading-relaxed text-text-secondary">
                Downloads are served directly from official GitHub Release assets without
                countdown timers, ad networks, or third-party mirrors.
              </p>

              <div className="mt-3.5 flex flex-col gap-2 sm:flex-row sm:flex-wrap sm:items-center">
                <span className="text-xs font-medium text-text-muted">Release naming:</span>
                <code className="max-w-full overflow-x-auto whitespace-nowrap rounded-lg border border-border bg-surface px-2.5 py-1 font-mono text-[11px] text-text-primary sm:text-xs">
                  SumanMovies-v&#123;version&#125;-mobile-release.apk
                </code>
                <code className="max-w-full overflow-x-auto whitespace-nowrap rounded-lg border border-border bg-surface px-2.5 py-1 font-mono text-[11px] text-text-primary sm:text-xs">
                  SumanMovies-v&#123;version&#125;-tv-release.apk
                </code>
              </div>
            </div>

            <div className="grid shrink-0 grid-cols-1 gap-2.5 sm:flex sm:flex-wrap sm:items-center lg:flex-col lg:items-stretch">
              <Link
                href="/installation"
                className="btn-pill-ghost inline-flex min-h-[44px] items-center justify-center gap-2 rounded-full px-5 text-xs font-semibold"
              >
                <BookOpen className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                <span>Read installation guide</span>
              </Link>
              <a
                href={siteConfig.githubReleasesUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="btn-pill-ghost inline-flex min-h-[44px] items-center justify-center gap-2 rounded-full px-5 text-xs font-semibold"
              >
                <ExternalLink className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                <span>Open GitHub Releases</span>
              </a>
            </div>
          </div>
        </section>
      </Container>
    </>
  );
}
