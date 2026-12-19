import Link from "next/link";
import { AlertCircle, Download, ExternalLink, Tag } from "lucide-react";
import { repositoryChangelog } from "@/config/product";
import { siteConfig } from "@/config/site";
import { fetchGitHubReleases } from "@/lib/github";
import { buildBreadcrumbJsonLd, createPageMetadata } from "@/lib/metadata";
import { formatBytes, formatReleaseDate } from "@/lib/releases";
import { Breadcrumbs } from "@/components/ui/Breadcrumbs";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";
import { SafeMarkdown } from "@/components/ui/SafeMarkdown";

export const metadata = createPageMetadata({
  title: "Changelog",
  description:
    "Release history, version updates, new features, improvements, and bug fixes for SumanMovies.",
  path: "/changelog",
});

export default async function ChangelogPage() {
  const releaseFeed = await fetchGitHubReleases();
  const hasGitHubReleases = releaseFeed.releases.length > 0;

  return (
    <>
      <JsonLd
        data={buildBreadcrumbJsonLd([
          { name: "Home", path: "/" },
          { name: "Changelog", path: "/changelog" },
        ])}
      />
      <Container className="overflow-x-hidden py-8 sm:py-12 md:py-16">
        <Breadcrumbs items={[{ label: "Changelog" }]} />

        <header className="flex flex-col justify-between gap-6 border-b border-border pb-8 md:flex-row md:items-end">
          <div className="max-w-2xl">
            <p className="text-xs font-semibold uppercase tracking-[0.18em] text-text-muted">
              Release History
            </p>
            <h1 className="mt-2.5 font-display text-3xl font-bold tracking-[-0.02em] text-text-primary sm:text-4xl">
              Release Notes &amp; Changelog
            </h1>
            <p className="mt-3 text-base leading-relaxed text-text-secondary sm:text-lg">
              Track SumanMovies versions, Media3 player enhancements, provider updates, and fixes.
            </p>
          </div>

          <div className="flex w-full flex-wrap items-center gap-2.5 sm:w-auto sm:gap-3">
            <Link
              href="/downloads"
              className="btn-pill-primary inline-flex min-h-[42px] flex-1 items-center justify-center gap-2 rounded-full px-5 text-xs font-semibold sm:flex-initial"
            >
              <Download className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
              <span>Download Latest</span>
            </Link>
            <a
              href={siteConfig.githubReleasesUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="btn-pill-ghost inline-flex min-h-[42px] flex-1 items-center justify-center gap-2 rounded-full px-4 text-xs font-semibold sm:flex-initial"
            >
              <ExternalLink className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
              <span>GitHub Releases</span>
            </a>
          </div>
        </header>

        {hasGitHubReleases ? (
          <div className="mt-8 space-y-5 sm:mt-10 sm:space-y-6">
            {releaseFeed.releases.map((release, index) => (
              <article
                key={release.id}
                className="surface-panel min-w-0 overflow-hidden rounded-2xl p-4 sm:rounded-3xl sm:p-8"
              >
                <div className="flex flex-wrap items-center justify-between gap-2.5 border-b border-border pb-3.5 sm:gap-4 sm:pb-4">
                  <div className="flex flex-wrap items-center gap-2.5">
                    <span className="inline-flex items-center gap-1.5 rounded-full border border-border bg-surface px-3.5 py-1 font-display text-sm font-semibold text-text-primary">
                      <Tag className="h-3.5 w-3.5 text-text-muted" aria-hidden="true" />
                      <span>v{release.version}</span>
                    </span>
                    <span className="inline-flex items-center gap-2 rounded-full border border-border bg-bg-secondary px-3 py-1 text-xs font-medium text-text-secondary">
                      <span
                        aria-hidden="true"
                        className={
                          release.prerelease
                            ? "h-1.5 w-1.5 rounded-full bg-amber-400"
                            : "h-1.5 w-1.5 rounded-full bg-emerald-400"
                        }
                      />
                      <span>
                        {index === 0 && !release.prerelease
                          ? "Latest Stable"
                          : release.prerelease
                            ? "Prerelease"
                            : "Stable"}
                      </span>
                    </span>
                  </div>
                  <time className="text-xs font-medium text-text-muted" dateTime={release.publishedAt}>
                    {formatReleaseDate(release.publishedAt)}
                  </time>
                </div>

                <h2 className="mt-4 font-display text-lg font-semibold tracking-tight text-text-primary sm:mt-5 sm:text-xl">
                  {release.name}
                </h2>

                {release.body && (
                  <div className="mt-3 min-w-0 sm:mt-4">
                    <SafeMarkdown content={release.body} skipHeading={release.name} />
                  </div>
                )}

                {release.assets.length > 0 && (
                  <div className="mt-5 border-t border-border pt-4 sm:mt-6 sm:pt-5">
                    <p className="text-xs font-semibold uppercase tracking-[0.16em] text-text-muted">
                      APK Assets
                    </p>
                    <div className="mt-3 flex flex-wrap gap-2.5">
                      {release.assets.map((asset) => (
                        <a
                          key={asset.id}
                          href={asset.downloadUrl}
                          rel="noopener noreferrer"
                          className="btn-pill-ghost inline-flex min-h-[40px] max-w-full min-w-0 items-center gap-2 rounded-2xl px-3.5 py-2 text-xs font-medium sm:rounded-full sm:px-4"
                        >
                          <Download className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                          <span className="truncate">
                            {asset.name} &middot; {formatBytes(asset.size)}
                          </span>
                        </a>
                      ))}
                    </div>
                  </div>
                )}
              </article>
            ))}
          </div>
        ) : (
          <div className="mt-10 space-y-6">
            <div className="surface-panel flex items-start gap-3 rounded-3xl p-5 text-sm text-text-secondary">
              <AlertCircle className="mt-0.5 h-5 w-5 shrink-0 text-text-primary" aria-hidden="true" />
              <div>
                <p className="font-semibold text-text-primary">
                  Documentation fallback from repository CHANGELOG.md
                </p>
                <p className="mt-1 text-xs leading-relaxed text-text-muted">
                  No published binary releases were found on GitHub Releases. The entries below
                  reflect the verified source repository changelog.
                </p>
              </div>
            </div>

            {repositoryChangelog.map((entry) => (
              <article key={entry.version} className="surface-panel rounded-3xl p-6 sm:p-8">
                <div className="flex flex-wrap items-center justify-between gap-4 border-b border-border pb-4">
                  <div className="flex items-center gap-2.5">
                    <span className="inline-flex items-center gap-1.5 rounded-full border border-border bg-surface px-3.5 py-1 font-display text-sm font-semibold text-text-primary">
                      <Tag className="h-3.5 w-3.5 text-text-muted" aria-hidden="true" />
                      <span>v{entry.version}</span>
                    </span>
                    <span className="rounded-full border border-border bg-bg-secondary px-3 py-1 text-xs font-medium text-text-muted">
                      Source Changelog
                    </span>
                  </div>
                  <time className="text-xs font-medium text-text-muted" dateTime={entry.date}>
                    {entry.date}
                  </time>
                </div>

                <p className="mt-4 text-sm leading-relaxed text-text-secondary">{entry.summary}</p>

                <div className="mt-5 grid grid-cols-1 gap-6 md:grid-cols-3">
                  {entry.added.length > 0 && (
                    <div>
                      <h3 className="text-xs font-semibold uppercase tracking-wider text-text-primary">
                        Added
                      </h3>
                      <ul className="mt-2.5 space-y-2 text-sm text-text-secondary">
                        {entry.added.map((item) => (
                          <li key={item} className="flex items-start gap-2">
                            <span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-text-primary" />
                            <span>{item}</span>
                          </li>
                        ))}
                      </ul>
                    </div>
                  )}

                  {entry.changed.length > 0 && (
                    <div>
                      <h3 className="text-xs font-semibold uppercase tracking-wider text-text-primary">
                        Changed
                      </h3>
                      <ul className="mt-2.5 space-y-2 text-sm text-text-secondary">
                        {entry.changed.map((item) => (
                          <li key={item} className="flex items-start gap-2">
                            <span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-text-muted" />
                            <span>{item}</span>
                          </li>
                        ))}
                      </ul>
                    </div>
                  )}

                  {entry.fixed.length > 0 && (
                    <div>
                      <h3 className="text-xs font-semibold uppercase tracking-wider text-text-primary">
                        Fixed
                      </h3>
                      <ul className="mt-2.5 space-y-2 text-sm text-text-secondary">
                        {entry.fixed.map((item) => (
                          <li key={item} className="flex items-start gap-2">
                            <span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-text-muted" />
                            <span>{item}</span>
                          </li>
                        ))}
                      </ul>
                    </div>
                  )}
                </div>
              </article>
            ))}
          </div>
        )}
      </Container>
    </>
  );
}
