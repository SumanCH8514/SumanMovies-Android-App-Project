import Link from "next/link";
import {
  BookOpen,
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
          className="surface-panel flex w-full flex-col justify-between rounded-3xl p-6 transition-colors duration-200 hover:border-text-muted/30 sm:p-8"
        >
          <div>
            <div className="flex items-center justify-between gap-2.5">
              <div className="flex min-w-0 items-center gap-3">
                <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-[10px] border border-border bg-surface text-accent">
                  <Smartphone className="h-5 w-5" aria-hidden="true" />
                </div>
                <div className="min-w-0">
                  <h2
                    id="mobile-download-heading"
                    className="truncate text-base font-semibold text-text-primary sm:text-xl"
                  >
                    Android Mobile
                  </h2>
                  <p className="truncate text-xs text-text-muted sm:text-sm">
                    Android 8.0+ phones &amp; tablets
                  </p>
                </div>
              </div>

              <span className="inline-flex shrink-0 items-center gap-2 whitespace-nowrap rounded-full border border-border bg-surface/80 px-3 py-1 text-[11px] font-medium tracking-wide text-text-primary">
                <span
                  aria-hidden="true"
                  className={
                    mobileAsset
                      ? mobileAsset.name.toLowerCase().includes("debug")
                        ? "h-1.5 w-1.5 rounded-full bg-amber-400"
                        : "h-1.5 w-1.5 rounded-full bg-emerald-400"
                      : "h-1.5 w-1.5 rounded-full bg-text-muted"
                  }
                />
                <span>
                  {mobileAsset
                    ? mobileAsset.isSignedProduction
                      ? "Signed Release"
                      : mobileAsset.name.toLowerCase().includes("debug")
                        ? "Debug Build"
                        : "Release Build"
                    : "Pending Release"}
                </span>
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
                  className="btn-pill-primary inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-full px-5 text-sm font-semibold"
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
                className="btn-pill-primary inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-full px-5 text-sm font-semibold"
              >
                <ExternalLink className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>Check GitHub Releases</span>
              </a>
            )}

            <div className="grid grid-cols-2 gap-2.5">
              <Link
                href="/installation#mobile"
                className="btn-pill-ghost inline-flex min-h-[44px] items-center justify-center gap-1.5 whitespace-nowrap rounded-full px-3 text-xs font-medium"
              >
                <BookOpen className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                <span>Install Guide</span>
              </Link>
              <Link
                href="/changelog"
                className="btn-pill-ghost inline-flex min-h-[44px] items-center justify-center gap-1.5 whitespace-nowrap rounded-full px-3 text-xs font-medium"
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
          className="surface-panel flex w-full flex-col justify-between rounded-3xl p-6 transition-colors duration-200 hover:border-text-muted/30 sm:p-8"
        >
          <div>
            <div className="flex items-center justify-between gap-2.5">
              <div className="flex min-w-0 items-center gap-3">
                <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-[10px] border border-border bg-surface text-accent">
                  <Tv className="h-5 w-5" aria-hidden="true" />
                </div>
                <div className="min-w-0">
                  <h2
                    id="tv-download-heading"
                    className="truncate text-base font-semibold text-text-primary sm:text-xl"
                  >
                    Android TV
                  </h2>
                  <p className="truncate text-xs text-text-muted sm:text-sm">
                    Leanback &amp; D-pad TV compatibility
                  </p>
                </div>
              </div>

              <span className="inline-flex shrink-0 items-center gap-2 whitespace-nowrap rounded-full border border-border bg-surface/80 px-3 py-1 text-[11px] font-medium tracking-wide text-text-primary">
                <span
                  aria-hidden="true"
                  className={
                    tvAsset
                      ? tvAsset.name.toLowerCase().includes("debug")
                        ? "h-1.5 w-1.5 rounded-full bg-amber-400"
                        : "h-1.5 w-1.5 rounded-full bg-emerald-400"
                      : "h-1.5 w-1.5 rounded-full bg-amber-400"
                  }
                />
                <span>
                  {tvAsset
                    ? tvAsset.isSignedProduction
                      ? "Signed Release"
                      : "Release Build"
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
                  className="btn-pill-primary inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-full px-5 text-sm font-semibold"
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
                className="btn-pill-ghost inline-flex min-h-[44px] items-center justify-center gap-1.5 whitespace-nowrap rounded-full px-3 text-xs font-medium"
              >
                <BookOpen className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                <span>TV Guide</span>
              </Link>
              <a
                href={siteConfig.githubRepoUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="btn-pill-ghost inline-flex min-h-[44px] items-center justify-center gap-1.5 whitespace-nowrap rounded-full px-3 text-xs font-medium"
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
