import Link from "next/link";
import {
  AlertCircle,
  BookOpen,
  CheckCircle2,
  Download,
  ExternalLink,
  FileText,
  ShieldCheck,
  Smartphone,
  Tv,
} from "lucide-react";
import { androidAppSpecs } from "@/config/product";
import { siteConfig } from "@/config/site";
import { formatBytes, formatReleaseDate } from "@/lib/releases";
import { Reveal } from "@/components/motion/MotionPrimitives";
import type { ReleaseFeedResult } from "@/types";

export function DownloadCenterCards({ releaseFeed }: { releaseFeed: ReleaseFeedResult }) {
  const latest = releaseFeed.latestStable;
  const mobileAsset = latest?.mobileAsset ?? null;
  const latestTvRelease =
    (latest?.tvAsset ? latest : null) ??
    releaseFeed.releases.find((rel) => !rel.draft && !rel.prerelease && rel.tvAsset !== null) ??
    releaseFeed.releases.find((rel) => !rel.draft && rel.tvAsset !== null) ??
    null;
  const tvAsset = latestTvRelease?.tvAsset ?? null;
  const tvDisplayVersion =
    tvAsset?.name.match(/tv[-_ ]?v?(\d+\.\d+\.\d+)/i)?.[1] ??
    latestTvRelease?.version ??
    latest?.version ??
    null;

  return (
    <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
      <Reveal className="flex">
        <section
          id="android-mobile"
          aria-labelledby="mobile-download-heading"
          className="flex w-full flex-col justify-between rounded-card border border-border bg-surface-elevated p-5 shadow-sm transition-colors duration-150 hover:border-accent/35 sm:p-7"
        >
          <div>
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div className="flex items-center gap-3">
                <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-[10px] border border-border bg-surface text-accent">
                  <Smartphone className="h-5 w-5" aria-hidden="true" />
                </div>
                <div>
                  <h2
                    id="mobile-download-heading"
                    className="text-lg font-semibold text-text-primary sm:text-xl"
                  >
                    Android Mobile &amp; Tablet
                  </h2>
                  <p className="text-xs text-text-muted sm:text-sm">
                    Android 8.0+ phones &amp; tablets
                  </p>
                </div>
              </div>

              <span
                className={
                  mobileAsset
                    ? "inline-flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded-[8px] border border-emerald-500/30 bg-emerald-500/10 px-2.5 py-1 text-xs font-medium text-emerald-700 dark:text-emerald-400"
                    : "inline-flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded-[8px] border border-border bg-surface px-2.5 py-1 text-xs font-medium text-text-secondary"
                }
              >
                {mobileAsset ? (
                  <>
                    <CheckCircle2 className="h-3.5 w-3.5" aria-hidden="true" />
                    <span>
                      {mobileAsset.isSignedProduction
                        ? "Signed Release"
                        : mobileAsset.name.toLowerCase().includes("debug")
                          ? "Debug APK"
                          : "Release APK"}
                    </span>
                  </>
                ) : (
                  <>
                    <AlertCircle className="h-3.5 w-3.5" aria-hidden="true" />
                    <span>Pending Release</span>
                  </>
                )}
              </span>
            </div>

            <dl className="mt-6 divide-y divide-border border-y border-border text-sm">
              <div className="flex items-center justify-between gap-4 py-2.5">
                <dt className="text-xs text-text-muted sm:text-sm">Latest Version</dt>
                <dd className="text-right font-semibold text-text-primary">
                  {latest ? `v${latest.version}` : "No release yet"}
                </dd>
              </div>
              <div className="flex items-center justify-between gap-4 py-2.5">
                <dt className="text-xs text-text-muted sm:text-sm">Repository Build</dt>
                <dd className="text-right font-medium text-text-primary">
                  v{androidAppSpecs.repositoryVersionName} (Build{" "}
                  {androidAppSpecs.repositoryVersionCode})
                </dd>
              </div>
              <div className="flex items-center justify-between gap-4 py-2.5">
                <dt className="text-xs text-text-muted sm:text-sm">Minimum OS</dt>
                <dd className="text-right font-medium text-text-primary">
                  {androidAppSpecs.minAndroidVersion}
                </dd>
              </div>
              <div className="flex items-center justify-between gap-4 py-2.5">
                <dt className="text-xs text-text-muted sm:text-sm">APK Size</dt>
                <dd className="text-right font-medium text-text-primary">
                  {mobileAsset ? formatBytes(mobileAsset.size) : "Unavailable"}
                </dd>
              </div>
              <div className="flex items-center justify-between gap-4 py-2.5">
                <dt className="shrink-0 text-xs text-text-muted sm:text-sm">Architectures</dt>
                <dd className="text-right font-mono text-xs text-text-primary">
                  {androidAppSpecs.architectures.join(" · ")}
                </dd>
              </div>
              <div className="flex items-center justify-between gap-4 py-2.5">
                <dt className="text-xs text-text-muted sm:text-sm">Published</dt>
                <dd className="text-right font-medium text-text-primary">
                  {latest ? formatReleaseDate(latest.publishedAt) : "Not published"}
                </dd>
              </div>
            </dl>

            {mobileAsset?.digest && (
              <div className="mt-4 flex items-center gap-2 text-xs text-text-muted">
                <ShieldCheck className="h-4 w-4 shrink-0 text-accent" aria-hidden="true" />
                <span className="shrink-0 font-medium text-text-secondary">SHA-256</span>
                <code className="truncate font-mono text-[11px]">{mobileAsset.digest}</code>
              </div>
            )}

            {!mobileAsset && (
              <div className="mt-4 border-l-2 border-accent pl-3.5 text-sm text-text-secondary">
                <p className="font-semibold text-text-primary">
                  No production release available yet.
                </p>
                <p className="mt-1 text-xs leading-relaxed text-text-muted">
                  {releaseFeed.status === "unavailable"
                    ? "GitHub Releases could not be reached right now. Check the official repository releases page directly."
                    : "Debug and test APKs are excluded from public downloads. Once a release APK is published to GitHub Releases, it will appear here automatically."}
                </p>
              </div>
            )}
          </div>

          <div className="mt-6 space-y-3">
            {mobileAsset ? (
              <div>
                <a
                  href={mobileAsset.downloadUrl}
                  rel="noopener noreferrer"
                  className="inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-[10px] bg-accent-button px-5 text-sm font-semibold text-white transition-colors duration-150 hover:bg-accent-hover active:scale-[0.99]"
                >
                  <Download className="h-4 w-4 shrink-0" aria-hidden="true" />
                  <span className="whitespace-nowrap">
                    Download APK &middot; v{latest?.version} ({formatBytes(mobileAsset.size)})
                  </span>
                </a>
                <p className="mt-2 truncate text-center font-mono text-[11px] text-text-muted">
                  {mobileAsset.name}
                </p>
              </div>
            ) : (
              <a
                href={siteConfig.githubReleasesUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-[10px] bg-accent-button px-5 text-sm font-semibold text-white transition-colors duration-150 hover:bg-accent-hover"
              >
                <ExternalLink className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>Check GitHub Releases</span>
              </a>
            )}

            <div className="grid grid-cols-2 gap-2.5">
              <Link
                href="/installation#mobile"
                className="inline-flex min-h-[44px] items-center justify-center gap-1.5 whitespace-nowrap rounded-[10px] border border-border bg-bg-secondary px-3 text-xs font-medium text-text-primary transition-colors duration-150 hover:bg-surface"
              >
                <BookOpen className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                <span>Install Guide</span>
              </Link>
              <Link
                href="/changelog"
                className="inline-flex min-h-[44px] items-center justify-center gap-1.5 whitespace-nowrap rounded-[10px] border border-border bg-bg-secondary px-3 text-xs font-medium text-text-primary transition-colors duration-150 hover:bg-surface"
              >
                <FileText className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                <span>Release Notes</span>
              </Link>
            </div>
          </div>
        </section>
      </Reveal>

      <Reveal delay={0.06} className="flex">
        <section
          id="android-tv"
          aria-labelledby="tv-download-heading"
          className="flex w-full flex-col justify-between rounded-card border border-border bg-surface-elevated p-5 shadow-sm transition-colors duration-150 hover:border-accent/35 sm:p-7"
        >
          <div>
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div className="flex items-center gap-3">
                <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-[10px] border border-border bg-surface text-accent">
                  <Tv className="h-5 w-5" aria-hidden="true" />
                </div>
                <div>
                  <h2
                    id="tv-download-heading"
                    className="text-lg font-semibold text-text-primary sm:text-xl"
                  >
                    Android TV
                  </h2>
                  <p className="text-xs text-text-muted sm:text-sm">
                    Leanback &amp; D-pad TV compatibility
                  </p>
                </div>
              </div>

              <span
                className={
                  tvAsset
                    ? "inline-flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded-[8px] border border-emerald-500/30 bg-emerald-500/10 px-2.5 py-1 text-xs font-medium text-emerald-700 dark:text-emerald-400"
                    : "inline-flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded-[8px] border border-amber-500/30 bg-amber-500/10 px-2.5 py-1 text-xs font-medium text-amber-700 dark:text-amber-300"
                }
              >
                <AlertCircle className="h-3.5 w-3.5" aria-hidden="true" />
                <span>
                  {tvAsset
                    ? tvAsset.isSignedProduction
                      ? "Signed Release"
                      : "Release APK"
                    : androidAppSpecs.tvSupport.statusLabel}
                </span>
              </span>
            </div>

            <dl className="mt-6 divide-y divide-border border-y border-border text-sm">
              <div className="flex items-center justify-between gap-4 py-2.5">
                <dt className="text-xs text-text-muted sm:text-sm">Compatible Version</dt>
                <dd className="text-right font-semibold text-text-primary">
                  {tvAsset && tvDisplayVersion ? `v${tvDisplayVersion}` : "Unavailable"}
                </dd>
              </div>
              <div className="flex items-center justify-between gap-4 py-2.5">
                <dt className="text-xs text-text-muted sm:text-sm">Supported Devices</dt>
                <dd className="text-right font-medium text-text-primary">
                  {tvAsset ? "Android TV & Google TV" : "Not yet verified"}
                </dd>
              </div>
              <div className="flex items-center justify-between gap-4 py-2.5">
                <dt className="text-xs text-text-muted sm:text-sm">Minimum OS</dt>
                <dd className="text-right font-medium text-text-primary">
                  {androidAppSpecs.minAndroidVersion}
                </dd>
              </div>
              <div className="flex items-center justify-between gap-4 py-2.5">
                <dt className="text-xs text-text-muted sm:text-sm">APK Size</dt>
                <dd className="text-right font-medium text-text-primary">
                  {tvAsset ? formatBytes(tvAsset.size) : "Unavailable"}
                </dd>
              </div>
              <div className="flex items-center justify-between gap-4 py-2.5">
                <dt className="shrink-0 text-xs text-text-muted sm:text-sm">Leanback Launcher</dt>
                <dd className="text-right font-medium text-text-primary">
                  {tvAsset ? "Verified" : "Not declared in manifest"}
                </dd>
              </div>
            </dl>

            {!tvAsset && (
              <div className="mt-4 border-l-2 border-amber-500/60 pl-3.5 text-sm text-text-secondary">
                <p className="font-semibold text-text-primary">
                  Android TV build not yet available
                </p>
                <p className="mt-1 text-xs leading-relaxed text-text-muted">
                  {androidAppSpecs.tvSupport.explanation}
                </p>
              </div>
            )}
          </div>

          <div className="mt-6 space-y-3">
            {tvAsset ? (
              <div>
                <a
                  href={tvAsset.downloadUrl}
                  rel="noopener noreferrer"
                  className="inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-[10px] bg-accent-button px-5 text-sm font-semibold text-white transition-colors duration-150 hover:bg-accent-hover"
                >
                  <Download className="h-4 w-4 shrink-0" aria-hidden="true" />
                  <span className="whitespace-nowrap">
                    Download TV APK &middot; v{tvDisplayVersion} ({formatBytes(tvAsset.size)})
                  </span>
                </a>
                <p className="mt-2 truncate text-center font-mono text-[11px] text-text-muted">
                  {tvAsset.name}
                </p>
              </div>
            ) : (
              <button
                type="button"
                disabled
                aria-disabled="true"
                className="inline-flex min-h-[48px] w-full cursor-not-allowed items-center justify-center gap-2 rounded-[10px] border border-border bg-surface px-5 text-sm font-medium text-text-muted"
              >
                <Tv className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>Android TV APK Not Published Yet</span>
              </button>
            )}

            <div className="grid grid-cols-2 gap-2.5">
              <Link
                href="/installation#tv"
                className="inline-flex min-h-[44px] items-center justify-center gap-1.5 whitespace-nowrap rounded-[10px] border border-border bg-bg-secondary px-3 text-xs font-medium text-text-primary transition-colors duration-150 hover:bg-surface"
              >
                <BookOpen className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                <span>TV Guide</span>
              </Link>
              <a
                href={siteConfig.githubRepoUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex min-h-[44px] items-center justify-center gap-1.5 whitespace-nowrap rounded-[10px] border border-border bg-bg-secondary px-3 text-xs font-medium text-text-primary transition-colors duration-150 hover:bg-surface"
              >
                <ExternalLink className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                <span>Track on GitHub</span>
              </a>
            </div>
          </div>
        </section>
      </Reveal>
    </div>
  );
}
