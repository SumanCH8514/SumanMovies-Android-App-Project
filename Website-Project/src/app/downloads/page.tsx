import Link from "next/link";
import { ShieldCheck } from "lucide-react";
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
          <h1 className="text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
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

        <section className="mt-12 rounded-card border border-border bg-bg-secondary p-6 sm:p-8">
          <div className="flex items-start gap-3">
            <ShieldCheck className="mt-0.5 h-5 w-5 shrink-0 text-accent" aria-hidden="true" />
            <div>
              <h2 className="text-lg font-semibold text-text-primary">
                Release Verification &amp; Distribution Policy
              </h2>
              <p className="mt-2 text-sm leading-relaxed text-text-secondary">
                Downloads are served directly from official GitHub Release assets without
                countdown timers, ad networks, or third-party mirrors. Recommended release naming
                follows <code className="rounded bg-surface px-1.5 py-0.5">SumanMovies-v&#123;version&#125;-mobile-release.apk</code>{" "}
                and <code className="rounded bg-surface px-1.5 py-0.5">SumanMovies-v&#123;version&#125;-tv-release.apk</code>.
              </p>
              <div className="mt-4 flex flex-wrap gap-4 text-sm font-medium">
                <Link href="/installation" className="text-accent hover:underline">
                  Read installation guide
                </Link>
                <a
                  href={siteConfig.githubReleasesUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="text-text-secondary hover:text-text-primary hover:underline"
                >
                  Open GitHub Releases
                </a>
              </div>
            </div>
          </div>
        </section>
      </Container>
    </>
  );
}
