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
    : `v${androidAppSpecs.repositoryVersionName}`;

  const expoOut = [0.22, 1, 0.36, 1] as const;

  return (
    <section className="relative overflow-hidden border-b border-border bg-bg-primary py-10 sm:py-14 md:py-20 lg:py-24">
      <Container>
        <div className="grid grid-cols-1 items-center gap-10 lg:grid-cols-12 lg:gap-12">
          <div className="lg:col-span-7">
            <motion.p
              initial={{ opacity: 0, y: 8 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.3, ease: expoOut }}
              className="text-xs font-semibold uppercase tracking-wider text-accent"
            >
              Free to use &middot; Ad-free &middot; {siteConfig.brandTagline}
            </motion.p>

            <motion.h1
              initial={{ opacity: 0, y: 12 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.36, delay: 0.04, ease: expoOut }}
              className="mt-3 text-[32px] font-bold leading-[1.12] tracking-tight text-text-primary sm:text-5xl lg:text-[56px]"
            >
              Your Entertainment. Without Interruptions.
            </motion.h1>

            <motion.p
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.34, delay: 0.08, ease: expoOut }}
              className="mt-4 max-w-xl text-[15px] leading-relaxed text-text-secondary sm:mt-5 sm:text-lg"
            >
              Discover movies, series, anime, and live TV through a modern Android media
              experience. Enjoy high-quality playback, offline downloads, and a clean, ad-free
              interface.
            </motion.p>

            <motion.div
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.34, delay: 0.14, ease: expoOut }}
              className="mt-7 flex flex-col gap-2.5 sm:mt-8 sm:flex-row sm:flex-wrap sm:items-center sm:gap-3"
            >
              <Link
                href="/downloads#android-mobile"
                className="inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-[10px] bg-accent-button px-6 text-sm font-semibold text-white transition-colors duration-150 hover:bg-accent-hover active:scale-[0.99] sm:w-auto"
              >
                <Download className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>Download for Android</span>
              </Link>

              <Link
                href="/downloads#android-tv"
                className="inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-[10px] border border-border bg-bg-secondary px-5 text-sm font-medium text-text-primary transition-colors duration-150 hover:bg-surface active:scale-[0.99] sm:w-auto"
              >
                <Tv className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>Download for Android TV</span>
              </Link>

              <a
                href={siteConfig.githubRepoUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-[10px] border border-border bg-transparent px-5 text-sm font-medium text-text-secondary transition-colors duration-150 hover:bg-bg-secondary hover:text-text-primary sm:w-auto"
              >
                <Github className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>View on GitHub</span>
              </a>
            </motion.div>

            <motion.dl
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              transition={{ duration: 0.35, delay: 0.18, ease: expoOut }}
              className="mt-8 grid grid-cols-2 gap-x-6 gap-y-4 border-t border-border pt-6 sm:grid-cols-4"
            >
              <div>
                <dt className="text-xs text-text-muted">Version</dt>
                <dd className="mt-0.5 text-sm font-semibold text-text-primary">{versionText}</dd>
              </div>
              <div>
                <dt className="text-xs text-text-muted">Compatibility</dt>
                <dd className="mt-0.5 text-sm font-semibold text-text-primary">Android 8.0+</dd>
              </div>
              <div>
                <dt className="text-xs text-text-muted">APK Size</dt>
                <dd className="mt-0.5 text-sm font-semibold text-text-primary">
                  {mobileAsset ? formatBytes(mobileAsset.size) : "Release pending"}
                </dd>
              </div>
              <div>
                <dt className="text-xs text-text-muted">Published</dt>
                <dd className="mt-0.5 text-sm font-semibold text-text-primary">
                  {latest ? formatReleaseDate(latest.publishedAt) : `v${androidAppSpecs.repositoryVersionName}`}
                </dd>
              </div>
            </motion.dl>
          </div>

          <motion.div
            initial={{ opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.4, delay: 0.1, ease: expoOut }}
            className="lg:col-span-5"
          >
            <div className="mx-auto max-w-[440px] overflow-hidden rounded-card border border-border bg-bg-secondary p-4 shadow-sm sm:p-5 lg:max-w-none">
              <div className="flex items-center justify-between gap-3 border-b border-border pb-3">
                <div className="flex min-w-0 items-center gap-2.5">
                  <Image
                    src={withBasePath("/branding/app-icon.png")}
                    alt="SumanMovies app icon"
                    width={28}
                    height={28}
                    className="h-7 w-7 shrink-0 rounded-[7px] border border-border object-cover"
                  />
                  <div className="min-w-0">
                    <p className="truncate text-xs font-semibold text-text-primary">
                      SumanMovies Android
                    </p>
                    <p className="truncate text-[11px] text-text-muted">
                      Media3 {androidAppSpecs.media3Version} &middot; Material 3
                    </p>
                  </div>
                </div>
                <span className="shrink-0 rounded-[6px] border border-border bg-surface px-2 py-0.5 text-[11px] font-medium text-text-secondary">
                  v{androidAppSpecs.repositoryVersionName}
                </span>
              </div>

              <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-12">
                <div className="mx-auto w-full max-w-[210px] overflow-hidden rounded-[10px] border border-border bg-surface sm:col-span-5 sm:max-w-none">
                  <div className="relative aspect-[9/16] w-full">
                    <Image
                      src={withBasePath("/screenshots/mobile/homepage.jpg")}
                      alt="SumanMovies Android Home screen preview"
                      fill
                      priority
                      sizes="(max-width: 640px) 210px, 200px"
                      className="object-cover object-top"
                    />
                  </div>
                </div>

                <div className="flex flex-col justify-between divide-y divide-border sm:col-span-7">
                  <div className="pb-3 sm:pt-0">
                    <p className="text-xs font-semibold text-text-primary">Playback Engine</p>
                    <p className="mt-1 text-xs leading-relaxed text-text-secondary">
                      Adaptive HLS/DASH, Jellyfin FFmpeg audio decoding, PiP, and seek frame
                      previews.
                    </p>
                  </div>

                  <div className="py-3">
                    <p className="text-xs font-semibold text-text-primary">Offline Remuxer</p>
                    <p className="mt-1 text-xs leading-relaxed text-text-secondary">
                      Concurrent HLS TS segment downloading converted into seekable MP4 files.
                    </p>
                  </div>

                  <div className="pt-3">
                    <p className="text-xs font-semibold text-text-primary">Android TV Status</p>
                    <p className="mt-1 text-xs leading-relaxed text-text-muted">
                      Dedicated Leanback Android TV &amp; Google TV app with 10-foot D-pad &amp; voice navigation.
                    </p>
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
