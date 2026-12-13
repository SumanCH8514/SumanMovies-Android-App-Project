"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { motion, useInView } from "framer-motion";
import { BookOpen, ChevronRight, Download, ExternalLink } from "lucide-react";
import {
  footerLegalLinks,
  footerProductLinks,
  footerResourceLinks,
} from "@/config/navigation";
import { siteConfig } from "@/config/site";
import { cn } from "@/lib/utils";
import { Container } from "@/components/ui/Container";
import { ThemeSwitcher } from "@/components/theme/ThemeSwitcher";

const horizonNodes = [
  { label: "Media3 1.5", x: 180, y: 176, leftPercent: "12.5%", topOffset: 72 },
  { label: "Zero Ads", x: 430, y: 122, leftPercent: "29.8%", topOffset: 36 },
  { label: "Offline MP4", x: 720, y: 102, leftPercent: "50%", topOffset: 22 },
  { label: "Android TV", x: 1010, y: 122, leftPercent: "70.2%", topOffset: 36 },
  { label: "AniList Hub", x: 1260, y: 176, leftPercent: "87.5%", topOffset: 72 },
];

const stars = [
  { left: "6%", top: "16%", size: 2, opacity: 0.45 },
  { left: "14%", top: "38%", size: 1.5, opacity: 0.35 },
  { left: "22%", top: "12%", size: 2, opacity: 0.6 },
  { left: "33%", top: "28%", size: 1.5, opacity: 0.4 },
  { left: "41%", top: "10%", size: 2, opacity: 0.5 },
  { left: "54%", top: "22%", size: 1.5, opacity: 0.35 },
  { left: "63%", top: "14%", size: 2, opacity: 0.55 },
  { left: "74%", top: "32%", size: 1.5, opacity: 0.4 },
  { left: "82%", top: "18%", size: 2, opacity: 0.5 },
  { left: "92%", top: "26%", size: 1.5, opacity: 0.45 },
  { left: "47%", top: "40%", size: 1.5, opacity: 0.3 },
  { left: "88%", top: "44%", size: 2, opacity: 0.35 },
];

export function SiteFooter() {
  const pathname = usePathname();
  const isGuideMobileHidden = pathname === "/guide";
  const currentYear = new Date().getFullYear();
  const [activeIndex, setActiveIndex] = useState(0);
  const wordmarkRef = useRef<HTMLDivElement>(null);
  const wordmarkInView = useInView(wordmarkRef, { once: true, amount: "some" });

  useEffect(() => {
    const timer = window.setInterval(() => {
      setActiveIndex((prev) => (prev + 1) % horizonNodes.length);
    }, 2500);

    return () => window.clearInterval(timer);
  }, []);

  const primaryLinks = [...footerProductLinks, ...footerResourceLinks.slice(0, 2)];
  const secondaryLinks = [...footerResourceLinks.slice(2), ...footerLegalLinks];

  return (
    <footer
      className={cn(
        "relative overflow-hidden bg-[#000000] text-white",
        isGuideMobileHidden && "hidden lg:block"
      )}
    >
      <div className="relative h-[240px] w-full overflow-hidden bg-[#000000] sm:h-[270px] md:h-[290px]">
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-x-0 top-0 z-10 h-10 bg-gradient-to-b from-bg-primary to-transparent"
        />
        <div aria-hidden="true" className="pointer-events-none absolute inset-0">
          {stars.map((star, index) => (
            <span
              key={index}
              className="absolute rounded-full bg-white"
              style={{
                left: star.left,
                top: star.top,
                width: star.size,
                height: star.size,
                opacity: star.opacity,
              }}
            />
          ))}
        </div>

        <svg
          viewBox="0 0 1440 260"
          preserveAspectRatio="none"
          aria-hidden="true"
          className="absolute inset-0 h-full w-full"
        >
          <defs>
            <radialGradient id="planet-horizon-fill" cx="50%" cy="100%" r="72%">
              <stop offset="0%" stopColor="#A954F6" stopOpacity="0.45" />
              <stop offset="48%" stopColor="#2f1165" stopOpacity="0.65" />
              <stop offset="100%" stopColor="#010100" stopOpacity="0.98" />
            </radialGradient>

            <linearGradient id="horizon-stroke-grad" x1="0%" y1="0%" x2="100%" y2="0%">
              <stop offset="0%" stopColor="#2f1165" stopOpacity="0.35" />
              <stop offset="50%" stopColor="#A954F6" stopOpacity="0.95" />
              <stop offset="100%" stopColor="#2f1165" stopOpacity="0.35" />
            </linearGradient>

            <filter id="horizon-glow" x="-20%" y="-40%" width="140%" height="180%">
              <feGaussianBlur stdDeviation="8" result="blur" />
              <feMerge>
                <feMergeNode in="blur" />
                <feMergeNode in="SourceGraphic" />
              </feMerge>
            </filter>
          </defs>

          <path
            d="M -60 260 Q 720 -20 1500 260 L 1500 260 L -60 260 Z"
            fill="url(#planet-horizon-fill)"
          />

          <path
            d="M -60 260 Q 720 -20 1500 260"
            fill="none"
            stroke="url(#horizon-stroke-grad)"
            strokeWidth="2.5"
            filter="url(#horizon-glow)"
          />

          <motion.path
            d="M -60 260 Q 720 -20 1500 260"
            fill="none"
            stroke="#FFFFFF"
            strokeWidth="2.5"
            strokeLinecap="round"
            strokeDasharray="120 1800"
            filter="url(#horizon-glow)"
            animate={{ strokeDashoffset: [1920, -1920] }}
            transition={{ duration: 5, ease: "linear", repeat: Infinity }}
          />

          {horizonNodes.map((node, index) => {
            const isActive = index === activeIndex;
            return (
              <g key={node.label}>
                <motion.circle
                  cx={node.x}
                  cy={node.y}
                  r={12}
                  fill="#A954F6"
                  animate={{
                    scale: isActive ? 1.5 : 0.9,
                    opacity: isActive ? 0.45 : 0.12,
                  }}
                  transition={{ duration: 0.45, ease: "easeOut" }}
                  style={{ transformOrigin: `${node.x}px ${node.y}px` }}
                />
                <motion.circle
                  cx={node.x}
                  cy={node.y}
                  fill={isActive ? "#FFFFFF" : "#A954F6"}
                  animate={{ r: isActive ? 6 : 4 }}
                  transition={{ duration: 0.35, ease: "easeOut" }}
                />
              </g>
            );
          })}
        </svg>

        <div className="pointer-events-none relative mx-auto h-full max-w-[1440px]">
          {horizonNodes.map((node, index) => {
            const isActive = index === activeIndex;
            return (
              <div
                key={node.label}
                className="absolute flex -translate-x-1/2 flex-col items-center"
                style={{ left: node.leftPercent, top: `${node.topOffset}px` }}
              >
                <motion.div
                  animate={{
                    y: isActive ? -5 : 0,
                    scale: isActive ? 1.08 : 1,
                    borderColor: isActive ? "#A954F6" : "rgba(255,255,255,0.16)",
                  }}
                  transition={{ duration: 0.35, ease: "easeOut" }}
                  className="whitespace-nowrap rounded-full border bg-[#0B0B0B]/90 px-2 py-0.5 text-[9px] font-semibold tracking-wide text-white shadow-lg backdrop-blur-md sm:px-3.5 sm:py-1 sm:text-[11px]"
                >
                  {node.label}
                </motion.div>
                <motion.div
                  animate={{ height: isActive ? 45 : 40 }}
                  transition={{ duration: 0.35, ease: "easeOut" }}
                  className="w-px bg-gradient-to-b from-[#A954F6] to-transparent"
                />
              </div>
            );
          })}
        </div>
      </div>

      <div className="bg-gradient-to-b from-[#040208] via-[#0B0B0B] to-[#0B0B0B]">
        <Container className="pt-10 pb-24 md:pt-14 md:pb-10">
          <div className="grid grid-cols-2 gap-x-6 gap-y-10 lg:grid-cols-[1.45fr_0.85fr_0.85fr_0.95fr] lg:gap-12">
            <div className="col-span-2 flex flex-col lg:col-span-1">
              <Link href="/" className="inline-flex w-fit items-center gap-3">
                <svg
                  viewBox="0 0 40 40"
                  fill="none"
                  xmlns="http://www.w3.org/2000/svg"
                  aria-hidden="true"
                  className="h-10 w-10 shrink-0 text-white"
                >
                  <rect
                    x="4"
                    y="12"
                    width="32"
                    height="22"
                    rx="4"
                    stroke="currentColor"
                    strokeWidth="2.2"
                  />
                  <path
                    d="M4 13.5L34.5 6.5L36 12H4V13.5Z"
                    stroke="currentColor"
                    strokeWidth="2"
                    strokeLinejoin="round"
                  />
                  <path
                    d="M11 12L14 7.5M19 12L22 7.5M27 12L30 7.5"
                    stroke="currentColor"
                    strokeWidth="2"
                    strokeLinecap="round"
                  />
                  <path
                    d="M17 18.5L26 23.5L17 28.5V18.5Z"
                    stroke="currentColor"
                    strokeWidth="2.2"
                    strokeLinejoin="round"
                  />
                </svg>
                <div className="flex flex-col">
                  <span className="font-display text-xl font-bold leading-none tracking-tight text-white">
                    {siteConfig.name}
                  </span>
                  <span className="mt-1 text-[11px] font-medium leading-none tracking-wide text-[#8C8C94]">
                    a SumanOnline Project
                  </span>
                </div>
              </Link>

              <p className="mt-4 max-w-[340px] text-sm leading-relaxed text-[#AAAAAA]">
                Free, ad-free Android &amp; Android TV media application built with Kotlin, Jetpack
                Compose, and Media3 ExoPlayer.
              </p>

              <div className="mt-7 flex flex-nowrap items-center gap-2 overflow-x-auto [scrollbar-width:none] sm:flex-wrap sm:gap-2.5 [&::-webkit-scrollbar]:hidden">
                <Link
                  href="/downloads"
                  className="inline-flex min-h-[36px] shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full border border-[#444444] bg-transparent px-3 text-[11px] font-semibold text-white transition-colors hover:border-[#666666] hover:bg-white/5 sm:min-h-[42px] sm:gap-2 sm:px-4 sm:text-xs"
                >
                  <Download className="h-3 w-3 shrink-0 sm:h-3.5 sm:w-3.5" aria-hidden="true" />
                  <span>Download APK</span>
                </Link>
                <Link
                  href="/installation"
                  className="inline-flex min-h-[36px] shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full border border-[#444444] bg-transparent px-3 text-[11px] font-semibold text-[#CCCCCC] transition-colors hover:border-[#666666] hover:bg-white/5 hover:text-white sm:min-h-[42px] sm:gap-2 sm:px-4 sm:text-xs"
                >
                  <BookOpen className="h-3 w-3 shrink-0 sm:h-3.5 sm:w-3.5" aria-hidden="true" />
                  <span>Install Guide</span>
                </Link>
                <a
                  href={siteConfig.githubRepoUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex min-h-[36px] shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full border border-[#444444] bg-transparent px-3 text-[11px] font-semibold text-[#CCCCCC] transition-colors hover:border-[#666666] hover:bg-white/5 hover:text-white sm:min-h-[42px] sm:gap-2 sm:px-4 sm:text-xs"
                >
                  <ExternalLink className="h-3 w-3 shrink-0 sm:h-3.5 sm:w-3.5" aria-hidden="true" />
                  <span>GitHub</span>
                </a>
              </div>
            </div>

            <div>
              <h2 className="text-[11px] font-semibold uppercase tracking-[0.16em] text-[#777777] sm:text-xs sm:tracking-[0.18em]">
                Product
              </h2>
              <ul className="mt-4 space-y-2.5 text-sm">
                {primaryLinks.map((link) => (
                  <li key={link.href}>
                    <Link
                      href={link.href}
                      className="group inline-flex items-center gap-2 text-[#AAAAAA] transition-colors duration-150 hover:text-white"
                    >
                      <ChevronRight
                        className="h-3.5 w-3.5 shrink-0 text-[#666666] transition-transform duration-150 group-hover:translate-x-0.5 group-hover:text-[#A954F6]"
                        aria-hidden="true"
                      />
                      <span>{link.label}</span>
                    </Link>
                  </li>
                ))}
              </ul>
            </div>

            <div>
              <h2 className="whitespace-nowrap text-[11px] font-semibold uppercase tracking-[0.16em] text-[#777777] sm:text-xs sm:tracking-[0.18em]">
                Resources &amp; Legal
              </h2>
              <ul className="mt-4 space-y-2.5 text-sm">
                {secondaryLinks.map((link) => (
                  <li key={link.href}>
                    <Link
                      href={link.href}
                      className="group inline-flex items-center gap-2 text-[#AAAAAA] transition-colors duration-150 hover:text-white"
                    >
                      <ChevronRight
                        className="h-3.5 w-3.5 shrink-0 text-[#666666] transition-transform duration-150 group-hover:translate-x-0.5 group-hover:text-[#A954F6]"
                        aria-hidden="true"
                      />
                      <span>{link.label}</span>
                    </Link>
                  </li>
                ))}
              </ul>
            </div>

            <div className="col-span-2 lg:col-span-1">
              <h2 className="text-xs font-semibold uppercase tracking-[0.18em] text-[#777777]">
                Project
              </h2>
              <div className="mt-4 space-y-2.5 text-sm text-[#AAAAAA]">
                <p>
                  <a
                    href={siteConfig.brandUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="transition-colors hover:text-white"
                  >
                    {siteConfig.brandTagline}
                  </a>
                </p>
                <p className="text-xs text-[#777777]">
                  Developed by <span className="text-[#CCCCCC]">{siteConfig.developer}</span>
                </p>
                <div className="pt-2">
                  <ThemeSwitcher compact />
                </div>
              </div>
            </div>
          </div>

          <div ref={wordmarkRef} className="relative mt-10 py-12 text-center md:mt-14 md:py-16">
            <div
              aria-hidden="true"
              className="pointer-events-none absolute inset-0 bg-[radial-gradient(ellipse_62%_55%_at_50%_54%,rgba(169,84,246,0.22),rgba(47,17,101,0.1)_48%,transparent_76%)]"
            />
            <div
              aria-hidden="true"
              className="pointer-events-none absolute inset-x-12 top-1/2 h-24 -translate-y-1/2 rounded-full bg-[radial-gradient(ellipse_at_center,rgba(255,255,255,0.08),transparent_68%)] blur-2xl"
            />

            <motion.div
              initial={{ y: 56, scale: 0.96, opacity: 0.15 }}
              animate={
                wordmarkInView
                  ? { y: 0, scale: 1, opacity: 1 }
                  : { y: 56, scale: 0.96, opacity: 0.15 }
              }
              transition={{ duration: 1.4, ease: [0.16, 1, 0.3, 1] }}
              className="relative z-10 inline-block"
            >
              <motion.p
                aria-hidden="true"
                animate={{
                  backgroundPosition: ["0% 50%", "100% 50%", "0% 50%"],
                  filter: [
                    "drop-shadow(0 0 18px rgba(169, 84, 246, 0.25))",
                    "drop-shadow(0 0 34px rgba(169, 84, 246, 0.45))",
                    "drop-shadow(0 0 18px rgba(169, 84, 246, 0.25))",
                  ],
                }}
                transition={{
                  backgroundPosition: { duration: 7, repeat: Infinity, ease: "easeInOut" },
                  filter: { duration: 3.6, repeat: Infinity, ease: "easeInOut" },
                }}
                style={{
                  backgroundImage:
                    "linear-gradient(110deg, #C4B5FD 0%, #FFFFFF 28%, #F4F3EE 46%, #A954F6 54%, #FFFFFF 64%, #D8D4CC 100%)",
                  backgroundSize: "220% 100%",
                  WebkitBackgroundClip: "text",
                  backgroundClip: "text",
                  color: "transparent",
                }}
                className="pointer-events-none select-none px-2 font-display text-[clamp(26px,8.4vw,124px)] font-extrabold uppercase leading-[0.96] tracking-[-0.03em]"
              >
                SUMAN_MOVIES
              </motion.p>

              <div
                aria-hidden="true"
                className="mx-auto mt-4 h-px w-3/4 bg-gradient-to-r from-transparent via-[#A954F6]/50 to-transparent"
              />
            </motion.div>
          </div>

          <div className="mt-8 flex flex-col items-start justify-between gap-4 border-t border-white/10 pt-7 text-xs text-[#888888] sm:flex-row sm:items-center sm:text-sm">
            <p>
              &copy; {currentYear}{" "}
              <strong className="font-semibold text-white">{siteConfig.name}</strong> &middot;{" "}
              {siteConfig.brandTagline}
            </p>
            <div className="flex items-center gap-5 font-medium text-[#AAAAAA]">
              <a
                href={siteConfig.githubRepoUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="transition-colors hover:text-white"
              >
                GitHub
              </a>
              <a
                href={siteConfig.githubReleasesUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="transition-colors hover:text-white"
              >
                Releases
              </a>
              <a
                href={siteConfig.githubIssuesUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="transition-colors hover:text-white"
              >
                Issues
              </a>
            </div>
          </div>
        </Container>
      </div>
    </footer>
  );
}
