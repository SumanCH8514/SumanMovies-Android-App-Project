"use client";

import Link from "next/link";
import Image from "next/image";
import { motion } from "framer-motion";
import { Download, Github, ShieldCheck, Tv } from "lucide-react";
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
    <section className="hero-radial relative overflow-hidden border-b border-border bg-bg-primary pt-7 pb-12 sm:py-16 md:py-20 lg:py-24">
      <Container>
        <div className="grid grid-cols-1 items-center gap-8 lg:grid-cols-12 lg:gap-10">
          <div className="text-center lg:col-span-6 lg:text-left">
            <motion.div
              initial={{ opacity: 0, y: 8 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.35, ease: expoOut }}
              className="inline-flex items-center gap-2 rounded-full border border-border bg-surface/70 px-3 py-1 text-[10px] font-semibold uppercase tracking-[0.14em] text-text-secondary sm:px-3.5 sm:py-1.5 sm:text-[11px]"
            >
              <span className="h-1.5 w-1.5 rounded-full bg-emerald-400" aria-hidden="true" />
              <span>Available for Android &amp; Android TV</span>
            </motion.div>

            <motion.h1
              initial={{ opacity: 0, y: 14 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.45, delay: 0.05, ease: expoOut }}
              className="mt-4 font-display text-[2.1rem] font-bold leading-[1.06] tracking-[-0.02em] text-text-primary sm:mt-5 sm:text-5xl lg:text-[3.55rem]"
            >
              Your World of Entertainment.
            </motion.h1>

            <motion.p
              initial={{ opacity: 0, y: 12 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.4, delay: 0.1, ease: expoOut }}
              className="mx-auto mt-3 max-w-md text-[0.9rem] leading-relaxed text-text-secondary sm:mt-4 sm:text-base lg:mx-0"
            >
              Movies, web series, anime, and live TV — cleanly brought together in one ad-free
              native Android experience.
            </motion.p>

            <motion.div
              initial={{ opacity: 0, y: 12 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.4, delay: 0.15, ease: expoOut }}
              className="mt-6 grid grid-cols-2 gap-2.5 sm:mt-7 sm:flex sm:flex-wrap sm:items-center sm:justify-center sm:gap-3 lg:justify-start"
            >
              <Link
                href="/downloads#android-mobile"
                className="btn-pill-primary inline-flex min-h-[46px] items-center justify-center gap-2 rounded-full px-4 text-[13px] font-semibold sm:min-h-[52px] sm:w-auto sm:px-7 sm:text-[15px]"
              >
                <Download className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>Download App</span>
              </Link>

              <Link
                href="/features"
                className="btn-pill-ghost inline-flex min-h-[46px] items-center justify-center gap-2 rounded-full px-4 text-[13px] font-medium sm:min-h-[50px] sm:w-auto sm:px-6 sm:text-sm"
              >
                <span>Explore features</span>
              </Link>
            </motion.div>

            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              transition={{ duration: 0.4, delay: 0.2, ease: expoOut }}
              className="mt-5 flex flex-nowrap items-center justify-center gap-x-2 overflow-x-auto whitespace-nowrap text-[11px] text-text-secondary [scrollbar-width:none] sm:mt-6 sm:flex-wrap sm:gap-x-3 sm:text-xs lg:justify-start [&::-webkit-scrollbar]:hidden"
            >
              <span className="font-semibold text-text-primary">
                <span className="hidden sm:inline">Latest Version: </span>
                {versionText}
              </span>
              <span aria-hidden="true" className="text-text-muted">
                &middot;
              </span>
              <span>Android 8.0+</span>
              <span aria-hidden="true" className="text-text-muted">
                &middot;
              </span>
              <span>{mobileAsset ? formatBytes(mobileAsset.size) : "APK"}</span>
              <span aria-hidden="true" className="text-text-muted">
                &middot;
              </span>
              <span>
                {latest ? formatReleaseDate(latest.publishedAt) : "Free & Ad-Free"}
              </span>
            </motion.div>

            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              transition={{ duration: 0.4, delay: 0.24, ease: expoOut }}
              className="mt-3 flex flex-nowrap items-center justify-center gap-1.5 overflow-x-auto [scrollbar-width:none] sm:mt-4 sm:flex-wrap sm:gap-2.5 lg:justify-start [&::-webkit-scrollbar]:hidden"
            >
              <span className="inline-flex shrink-0 items-center gap-1 whitespace-nowrap rounded-full border border-border bg-bg-secondary px-2.5 py-1 text-[11px] text-text-secondary sm:gap-1.5 sm:px-3 sm:py-1.5 sm:text-xs">
                <ShieldCheck className="h-3 w-3 text-text-primary sm:h-3.5 sm:w-3.5" aria-hidden="true" />
                <span>Verified &middot; Zero ads</span>
              </span>

              <Link
                href="/downloads#android-tv"
                className="inline-flex shrink-0 items-center gap-1 whitespace-nowrap rounded-full border border-border bg-bg-secondary px-2.5 py-1 text-[11px] text-text-secondary transition-colors hover:bg-surface hover:text-text-primary sm:gap-1.5 sm:px-3 sm:py-1.5 sm:text-xs"
              >
                <Tv className="h-3 w-3 sm:h-3.5 sm:w-3.5" aria-hidden="true" />
                <span>Android TV</span>
              </Link>

              <a
                href={siteConfig.githubRepoUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex shrink-0 items-center gap-1 whitespace-nowrap rounded-full border border-border bg-bg-secondary px-2.5 py-1 text-[11px] text-text-secondary transition-colors hover:bg-surface hover:text-text-primary sm:gap-1.5 sm:px-3 sm:py-1.5 sm:text-xs"
              >
                <Github className="h-3 w-3 sm:h-3.5 sm:w-3.5" aria-hidden="true" />
                <span>Open Source</span>
              </a>
            </motion.div>
          </div>

          <motion.div
            initial={{ opacity: 0, y: 18 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.55, delay: 0.12, ease: expoOut }}
            className="lg:col-span-6"
          >
            <div className="relative mx-auto flex h-[340px] max-w-[520px] items-center justify-center sm:h-[460px] lg:h-[500px]">
              <div className="phone-frame absolute left-2 top-8 w-[140px] -rotate-6 opacity-85 transition-transform duration-500 hover:-translate-y-2 hover:opacity-100 sm:left-4 sm:top-12 sm:w-[190px] lg:left-2">
                <div className="relative aspect-[9/20] w-full overflow-hidden rounded-[1.75rem] bg-black">
                  <Image
                    src={withBasePath("/screenshots/mobile/Content Details.jpg")}
                    alt="SumanMovies Content Details screen"
                    fill
                    sizes="(max-width: 640px) 140px, 190px"
                    className="object-contain"
                  />
                </div>
              </div>

              <div className="phone-frame animate-float-slow relative z-10 w-[172px] sm:w-[235px]">
                <div className="relative aspect-[9/20] w-full overflow-hidden rounded-[1.75rem] bg-black">
                  <Image
                    src={withBasePath("/screenshots/mobile/homepage.jpg")}
                    alt="SumanMovies Home screen"
                    fill
                    priority
                    sizes="(max-width: 640px) 172px, 235px"
                    className="object-contain"
                  />
                </div>
              </div>

              <div className="phone-frame absolute right-2 top-10 w-[140px] rotate-6 opacity-85 transition-transform duration-500 hover:-translate-y-2 hover:opacity-100 sm:right-4 sm:top-14 sm:w-[190px] lg:right-2">
                <div className="relative aspect-[9/20] w-full overflow-hidden rounded-[1.75rem] bg-black">
                  <Image
                    src={withBasePath("/screenshots/mobile/Anime Hub (ReAnime).jpg")}
                    alt="SumanMovies Anime Hub screen"
                    fill
                    sizes="(max-width: 640px) 140px, 190px"
                    className="object-contain"
                  />
                </div>
              </div>
            </div>
          </motion.div>
        </div>
      </Container>
    </section>
  );
}
