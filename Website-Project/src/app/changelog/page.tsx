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
      <Container className="py-12 md:py-16">
        <Breadcrumbs items={[{ label: "Changelog" }]} />
        <header className="max-w-3xl">
          <h1 className="text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
            Release History &amp; Changelog
          </h1>
          <p className="mt-3 text-base leading-relaxed text-text-secondary sm:text-lg">
            Track SumanMovies versions, Media3 player enhancements, provider updates, and fixes.
          </p>
        </header>

        {hasGitHubReleases ? (
          <div className="mt-10 space-y-6">
            {releaseFeed.releases.map((release) => (
              <article
                key={release.id}
                className="rounded-card border border-border bg-surface-elevated p-6 sm:p-8"
              >
                <div className="flex flex-wrap items-center justify-between gap-4 border-b border-border pb-4">
                  <div className="flex items-center gap-3">
                    <span className="inline-flex items-center gap-1.5 rounded-[8px] border border-border bg-surface px-3 py-1 text-sm font-semibold text-text-primary">
                      <Tag className="h-3.5 w-3.5 text-accent" aria-hidden="true" />
                      <span>v{release.version}</span>
                    </span>
                    <span className="rounded-[6px] border border-border bg-bg-secondary px-2.5 py-0.5 text-xs font-medium text-text-secondary">
                      {release.prerelease ? "Prerelease" : "Stable"}
                    </span>
                  </div>
                  <time className="text-sm text-text-muted" dateTime={release.publishedAt}>
                    {formatReleaseDate(release.publishedAt)}
                  </time>
                </div>

                <h2 className="mt-4 text-xl font-semibold text-text-primary">{release.name}</h2>

                {release.body && (
                  <div className="mt-4">
                    <SafeMarkdown content={release.body} />
                  </div>
                )}

                {release.assets.length > 0 && (
                  <div className="mt-6 border-t border-border pt-4">
                    <p className="text-xs font-semibold uppercase tracking-wider text-text-muted">
                      Signed APK Assets
                    </p>
                    <div className="mt-3 flex flex-wrap gap-3">
                      {release.assets.map((asset) => (
                        <a
                          key={asset.id}
                          href={asset.downloadUrl}
                          rel="noopener noreferrer"
                          className="inline-flex min-h-[42px] items-center gap-2 rounded-[8px] border border-border bg-bg-secondary px-3.5 text-xs font-medium text-text-primary transition-colors duration-150 hover:bg-surface"
                        >
                          <Download className="h-3.5 w-3.5 text-accent" aria-hidden="true" />
                          <span>
                            {asset.name} ({formatBytes(asset.size)})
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
            <div className="flex items-start gap-3 rounded-card border border-border bg-bg-secondary p-5 text-sm text-text-secondary">
              <AlertCircle className="mt-0.5 h-5 w-5 shrink-0 text-accent" aria-hidden="true" />
              <div>
                <p className="font-semibold text-text-primary">
                  Documentation fallback from repository CHANGELOG.md
                </p>
                <p className="mt-1 text-xs leading-relaxed text-text-muted">
                  No published binary releases were found on GitHub Releases. The entries below
                  reflect the verified source repository changelog and do not represent published
                  signed APKs.{" "}
                  <a
                    href={siteConfig.githubReleasesUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex items-center gap-1 font-medium text-accent hover:underline"
                  >
                    <span>View GitHub Releases</span>
                    <ExternalLink className="h-3 w-3" aria-hidden="true" />
                  </a>
                </p>
              </div>
            </div>

            {repositoryChangelog.map((entry) => (
              <article
                key={entry.version}
                className="rounded-card border border-border bg-surface-elevated p-6 sm:p-8"
              >
                <div className="flex flex-wrap items-center justify-between gap-4 border-b border-border pb-4">
                  <div className="flex items-center gap-3">
                    <span className="inline-flex items-center gap-1.5 rounded-[8px] border border-border bg-surface px-3 py-1 text-sm font-semibold text-text-primary">
                      <Tag className="h-3.5 w-3.5 text-accent" aria-hidden="true" />
                      <span>v{entry.version}</span>
                    </span>
                    <span className="rounded-[6px] border border-border bg-bg-secondary px-2.5 py-0.5 text-xs font-medium text-text-muted">
                      Source Changelog
                    </span>
                  </div>
                  <time className="text-sm text-text-muted" dateTime={entry.date}>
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
                            <span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-accent" />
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
                            <span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-accent" />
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
                            <span className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-accent" />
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
