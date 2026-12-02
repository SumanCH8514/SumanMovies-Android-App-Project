"use client";

import Link from "next/link";
import Image from "next/image";
import { motion } from "framer-motion";
import { Download, Github, Tv } from "lucide-react";
import { androidAppSpecs } from "@/config/product";
import { siteConfig } from "@/config/site";
import { formatBytes, formatReleaseDate } from "@/lib/releases";
import { withBasePath } from "@/lib/utils";
import type { ReleaseFeedResult } from "@/types";
import { Container } from "@/components/ui/Container";

export function HeroShowcase({ releaseFeed }: { releaseFeed: ReleaseFeedResult }) {
  const latest = releaseFeed.latestStable;
  const mobileAsset = latest?.mobileAsset ?? null;
  const versionText = latest
    ? `v${latest.version}`
    : `v${androidAppSpecs.repositoryVersionName} (Source)`;

  const expoOut = [0.22, 1, 0.36, 1] as const;

  return (
    <section className="relative overflow-hidden border-b border-border bg-bg-primary py-12 md:py-20 lg:py-24">
      <Container>
        <div className="grid grid-cols-1 items-center gap-12 lg:grid-cols-12 lg:gap-10">
          <div className="lg:col-span-7">
            <motion.div
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.36, ease: expoOut }}
              className="inline-flex items-center gap-2 rounded-[8px] border border-border bg-bg-secondary px-3 py-1.5 text-xs font-medium text-text-secondary"
            >
              <motion.span
                animate={{ scale: [1, 1.35, 1], opacity: [0.8, 1, 0.8] }}
                transition={{ duration: 2.4, repeat: Infinity, ease: "easeInOut" }}
                className="h-2 w-2 rounded-full bg-accent"
                aria-hidden="true"
              />
              <span>Free to use &middot; No ads &middot; {siteConfig.brandTagline}</span>
            </motion.div>

            <motion.h1
              initial={{ opacity: 0, y: 14 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.42, delay: 0.06, ease: expoOut }}
              className="mt-5 text-[34px] font-bold leading-[1.1] tracking-tight text-text-primary sm:text-5xl lg:text-[58px]"
            >
              Your Entertainment. Without Interruptions.
            </motion.h1>

            <motion.p
              initial={{ opacity: 0, y: 12 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.4, delay: 0.12, ease: expoOut }}
              className="mt-5 max-w-xl text-base leading-relaxed text-text-secondary sm:text-lg"
            >
              Discover movies, series, anime, and live TV through a modern Android media
              experience. Enjoy high-quality playback, offline downloads, and a clean, ad-free
              interface.
            </motion.p>

            <motion.p
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.36, delay: 0.16, ease: expoOut }}
              className="mt-4 text-sm font-medium text-text-primary"
            >
              Free to use. No ads. Just entertainment.
            </motion.p>

            <motion.div
              initial={{ opacity: 0, y: 12 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.4, delay: 0.2, ease: expoOut }}
              className="mt-8 flex flex-col gap-3 sm:flex-row sm:flex-wrap sm:items-center"
            >
              <Link
                href="/downloads#android-mobile"
                className="inline-flex min-h-[50px] w-full items-center justify-center gap-2 rounded-[10px] bg-accent-button px-6 text-sm font-semibold text-white transition-all duration-150 hover:-translate-y-0.5 hover:bg-accent-hover active:scale-[0.98] sm:w-auto"
              >
                <Download className="h-4 w-4" aria-hidden="true" />
                <span>Download for Android</span>
              </Link>

              <Link
                href="/downloads#android-tv"
                className="inline-flex min-h-[50px] w-full items-center justify-center gap-2 rounded-[10px] border border-border bg-bg-secondary px-5 text-sm font-medium text-text-primary transition-all duration-150 hover:-translate-y-0.5 hover:bg-surface active:scale-[0.98] sm:w-auto"
              >
                <Tv className="h-4 w-4" aria-hidden="true" />
                <span>Download for Android TV</span>
              </Link>

              <a
                href={siteConfig.githubRepoUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex min-h-[50px] w-full items-center justify-center gap-2 rounded-[10px] border border-border bg-transparent px-5 text-sm font-medium text-text-secondary transition-all duration-150 hover:-translate-y-0.5 hover:bg-bg-secondary hover:text-text-primary active:scale-[0.98] sm:w-auto"
              >
                <Github className="h-4 w-4" aria-hidden="true" />
                <span>View on GitHub</span>
              </a>
            </motion.div>

            <motion.dl
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.4, delay: 0.26, ease: expoOut }}
              className="mt-8 grid grid-cols-2 gap-4 border-t border-border pt-6 sm:grid-cols-4"
            >
              <div>
                <dt className="text-xs text-text-muted">Version</dt>
                <dd className="mt-1 text-sm font-semibold text-text-primary">{versionText}</dd>
              </div>
              <div>
                <dt className="text-xs text-text-muted">Compatibility</dt>
                <dd className="mt-1 text-sm font-semibold text-text-primary">Android 8.0+</dd>
              </div>
              <div>
                <dt className="text-xs text-text-muted">APK Size</dt>
                <dd className="mt-1 text-sm font-semibold text-text-primary">
                  {mobileAsset ? formatBytes(mobileAsset.size) : "Release pending"}
                </dd>
              </div>
              <div>
                <dt className="text-xs text-text-muted">Published</dt>
                <dd className="mt-1 text-sm font-semibold text-text-primary">
                  {latest ? formatReleaseDate(latest.publishedAt) : "Repository v1.2.0"}
                </dd>
              </div>
            </motion.dl>
          </div>

          <motion.div
            initial={{ opacity: 0, scale: 0.96, y: 14 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            transition={{ duration: 0.48, delay: 0.12, ease: expoOut }}
            className="lg:col-span-5"
          >
            <div className="relative mx-auto max-w-[440px] lg:max-w-none">
              <motion.div
                animate={{ opacity: [0.35, 0.55, 0.35], scale: [0.98, 1.03, 0.98] }}
                transition={{ duration: 6, repeat: Infinity, ease: "easeInOut" }}
                className="pointer-events-none absolute -inset-4 -z-10 rounded-[28px] bg-accent/15 blur-2xl"
                aria-hidden="true"
              />
              <div className="overflow-hidden rounded-card border border-border bg-bg-secondary p-4 shadow-sm sm:p-5">
                <div className="flex items-center justify-between border-b border-border pb-3">
                  <div className="flex items-center gap-2.5">
                    <Image
                      src={withBasePath("/branding/app-icon.png")}
                      alt="SumanMovies app icon"
                      width={28}
                      height={28}
                      className="h-7 w-7 rounded-[7px] border border-border object-cover"
                    />
                    <div>
                      <p className="text-xs font-semibold text-text-primary">SumanMovies Android</p>
                      <p className="text-[11px] text-text-muted">
                        Media3 {androidAppSpecs.media3Version} &middot; Compose Material 3
                      </p>
                    </div>
                  </div>
                  <span className="rounded-[6px] border border-border bg-surface px-2 py-0.5 text-[11px] font-medium text-text-secondary">
                    v{androidAppSpecs.repositoryVersionName}
                  </span>
                </div>

                <div className="mt-4 grid grid-cols-12 gap-4">
                  <div className="col-span-5 overflow-hidden rounded-[10px] border border-border bg-surface">
                    <div className="relative aspect-[9/16] w-full">
                      <Image
                        src={withBasePath("/branding/splash-banner.png")}
                        alt="SumanMovies official Android splash artwork"
                        fill
                        priority
                        sizes="(max-width: 768px) 45vw, 200px"
                        className="object-cover"
                      />
                    </div>
                  </div>

                  <div className="col-span-7 flex flex-col justify-between gap-3">
                    <div className="rounded-[10px] border border-border bg-surface-elevated p-3.5">
                      <p className="text-xs font-semibold text-text-primary">Playback Engine</p>
                      <p className="mt-1 text-xs leading-relaxed text-text-secondary">
                        Adaptive HLS/DASH, Jellyfin FFmpeg audio decoding, PiP, and seek frame
                        previews.
                      </p>
                    </div>

                    <div className="rounded-[10px] border border-border bg-surface-elevated p-3.5">
                      <p className="text-xs font-semibold text-text-primary">Offline Remuxer</p>
                      <p className="mt-1 text-xs leading-relaxed text-text-secondary">
                        Concurrent HLS TS segment downloading converted into seekable MP4 files.
                      </p>
                    </div>

                    <div className="rounded-[10px] border border-border bg-surface-elevated p-3.5">
                      <p className="text-xs font-semibold text-text-primary">
                        Android TV Status
                      </p>
                      <p className="mt-1 text-xs leading-relaxed text-text-muted">
                        Dedicated Leanback TV support is not yet verified in the current manifest.
                      </p>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </motion.div>
        </div>
      </Container>
    </section>
  );
}
