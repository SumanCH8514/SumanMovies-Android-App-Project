"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import Image from "next/image";
import { ChevronLeft, ChevronRight, Download } from "lucide-react";
import { cn, withBasePath } from "@/lib/utils";

interface GuideScreen {
  id: string;
  tabLabel: string;
  title: string;
  summary: string;
  tips: string[];
  imageSrc: string;
  imageAlt: string;
  aspect: "portrait" | "landscape";
}

const guideScreens: GuideScreen[] = [
  {
    id: "home",
    tabLabel: "Home",
    title: "Home screen",
    summary:
      "Browse trending hero showcases, switch between Movies, Series, Anime, and Drama, and jump straight back into Continue Watching.",
    tips: [
      "Scroll the shelves to browse movies, web series, and anime.",
      "Tap any poster to open details, or resume from Continue Watching.",
      "Use the top search bar to query across all active providers.",
    ],
    imageSrc: "/screenshots/mobile/homepage.jpg",
    imageAlt: "SumanMovies Home screen guide",
    aspect: "portrait",
  },
  {
    id: "details",
    tabLabel: "Details",
    title: "Details & Seasons",
    summary:
      "Inspect full TMDB metadata, cast, trailers, and live server availability before starting playback or queuing an offline download.",
    tips: [
      "View TMDB ratings, cast, trailers, and live server availability.",
      "Switch seasons, pick any episode, or queue offline downloads.",
      "Add titles to your Library with optional Firestore cloud sync.",
    ],
    imageSrc: "/screenshots/mobile/Content Details & Seasons.jpg",
    imageAlt: "SumanMovies Content Details and Seasons guide",
    aspect: "portrait",
  },
  {
    id: "player",
    tabLabel: "Player",
    title: "Video Player",
    summary:
      "Powered by Media3 ExoPlayer 1.5.0 with intuitive swipe gestures, multi-audio FFmpeg decoding, styled captions, and Chromecast.",
    tips: [
      "Swipe left for brightness, right for volume, or double-tap to seek.",
      "Switch audio tracks, styled subtitles, speed, or cast to your TV.",
      "Enable Auto-Play Next Episode and Auto-Skip Intro in Player Settings.",
    ],
    imageSrc: "/screenshots/mobile/Modern Video Player.jpg",
    imageAlt: "SumanMovies Modern Video Player guide",
    aspect: "landscape",
  },
  {
    id: "servers",
    tabLabel: "Servers",
    title: "Quality & Servers",
    summary:
      "Switch streaming providers, resolutions, and direct mirrors directly inside the player without losing your playback position.",
    tips: [
      "Switch streaming providers, resolutions, and direct mirrors mid-playback.",
      "4K streams automatically fall back to 1080p on non-HEVC devices.",
      "Start an offline download directly from the active stream drawer.",
    ],
    imageSrc: "/screenshots/mobile/Quality & Servers Drawer.jpg",
    imageAlt: "SumanMovies Quality and Servers drawer guide",
    aspect: "portrait",
  },
  {
    id: "downloads",
    tabLabel: "Downloads",
    title: "Offline Downloads",
    summary:
      "Download authorized streams in the background with live MB/s telemetry and automatic HLS-to-MP4 remuxing.",
    tips: [
      "Segmented HLS streams remux automatically into seekable MP4 files.",
      "Pause, resume, or play downloaded titles offline from your Library.",
      "Enforce Wi-Fi-only downloads in Settings to save mobile data.",
    ],
    imageSrc: "/screenshots/mobile/Download Manager.jpg",
    imageAlt: "SumanMovies Offline Download Manager guide",
    aspect: "portrait",
  },
  {
    id: "anime",
    tabLabel: "Anime",
    title: "Anime Hub",
    summary:
      "Dedicated ReAnime and AnimeXin hubs enriched with AniList metadata, Dub/Sub filters, and mirror-raced playback.",
    tips: [
      "Browse AniList-enriched catalogs with Latest, Dub, and Genre filters.",
      "Switch seamlessly between HD-1, HD-2, and Anikoto (Dub / Sub).",
      "Jump between prequels, sequels, and related seasons effortlessly.",
    ],
    imageSrc: "/screenshots/mobile/Anime Hub (ReAnime).jpg",
    imageAlt: "SumanMovies Anime Hub guide",
    aspect: "portrait",
  },
  {
    id: "seasons",
    tabLabel: "Seasons",
    title: "Seasons & Episodes",
    summary:
      "Browse complete season episode guides with episode thumbnails, runtimes, and one-tap playback or downloading.",
    tips: [
      "Switch between seasons with clean horizontal season pills.",
      "Inspect episode stills, titles, and runtimes before playing.",
      "Tap any episode to launch playback on your preferred server.",
    ],
    imageSrc: "/screenshots/mobile/Seasons Page.jpg",
    imageAlt: "SumanMovies Seasons and Episodes browser guide",
    aspect: "portrait",
  },
  {
    id: "livetv",
    tabLabel: "Live TV",
    title: "Live TV & IPTV",
    summary:
      "Watch categorized live channels across India & Hindi, Sports, News, Entertainment, and Music with quick channel search.",
    tips: [
      "Filter channels instantly by category tabs or search by channel name.",
      "Adaptive M3U8 playback recovers automatically from live-window drift.",
      "Tap Play on any channel card for instant fullscreen live streaming.",
    ],
    imageSrc: "/screenshots/mobile/Live TV & IPTV.jpg",
    imageAlt: "SumanMovies Live TV and IPTV guide",
    aspect: "portrait",
  },
  {
    id: "audio-subs",
    tabLabel: "Audio & Subs",
    title: "Multi-Audio & Subtitles",
    summary:
      "Switch between embedded and FFmpeg-decoded audio languages and subtitle tracks mid-playback without restarting the stream.",
    tips: [
      "Select preferred audio tracks including AC3, EAC3, TrueHD, and DTS.",
      "Enable, disable, or switch subtitle languages in real time.",
      "Track qualifiers help distinguish multiple tracks of the same language.",
    ],
    imageSrc: "/screenshots/mobile/Multi-audio selector model .jpg",
    imageAlt: "SumanMovies Multi-Audio and Subtitle selector guide",
    aspect: "landscape",
  },
  {
    id: "player-settings",
    tabLabel: "Automation",
    title: "Player Settings & Automation",
    summary:
      "Configure binge-watching automation, backdrop loading cards, default tracks, and custom caption styling inside Player Settings.",
    tips: [
      "Toggle Auto-Play Next Episode for seamless series and anime marathons.",
      "Enable Auto-Skip Intro and Auto-Skip Outro / Credits via TheIntroDB.",
      "Customize caption size, contrast, and backdrop poster loading.",
    ],
    imageSrc: "/screenshots/mobile/Player Settings Model.jpg",
    imageAlt: "SumanMovies Player Settings and Automation guide",
    aspect: "landscape",
  },
  {
    id: "themes",
    tabLabel: "Themes",
    title: "App Customization & Themes",
    summary:
      "Personalize SumanMovies with Dark, Light, or Device themes, 7 accent color palettes, and selectable home navigation styles.",
    tips: [
      "Choose between Segmented Control or Top Glass Bar home navigation.",
      "Pick from 7 accent palettes and apply your accent color to the player.",
      "Switch between Modern (OTT Cinematic) and Classic player layouts.",
    ],
    imageSrc: "/screenshots/mobile/Theme & Accent Customization.jpg",
    imageAlt: "SumanMovies App Customization and Themes guide",
    aspect: "portrait",
  },
];

export function UserGuideViewer() {
  const [activeIndex, setActiveIndex] = useState(0);
  const tablistRef = useRef<HTMLDivElement>(null);
  const tabRefs = useRef<(HTMLButtonElement | null)[]>([]);
  const current = guideScreens[activeIndex] ?? guideScreens[0];
  const stepCounter = `${String(activeIndex + 1).padStart(2, "0")} / ${String(
    guideScreens.length
  ).padStart(2, "0")}`;

  useEffect(() => {
    const container = tablistRef.current;
    const activeTab = tabRefs.current[activeIndex];
    if (!container || !activeTab) return;

    const targetLeft =
      activeTab.offsetLeft - container.clientWidth / 2 + activeTab.offsetWidth / 2;

    const prefersReducedMotion =
      typeof window !== "undefined" &&
      window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    container.scrollTo({
      left: Math.max(0, targetLeft),
      behavior: prefersReducedMotion ? "auto" : "smooth",
    });
  }, [activeIndex]);

  const goPrev = () => {
    setActiveIndex((prev) => (prev - 1 + guideScreens.length) % guideScreens.length);
  };

  const goNext = () => {
    setActiveIndex((prev) => (prev + 1) % guideScreens.length);
  };

  return (
    <div className="mx-auto flex max-w-5xl flex-col items-center">
      <div className="flex w-full justify-center">
        <div
          ref={tablistRef}
          role="tablist"
          aria-label="SumanMovies app screens"
          className="relative flex w-fit max-w-full items-center gap-1 overflow-x-auto rounded-full border border-border bg-surface/70 p-1 [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
        >
          {guideScreens.map((screen, idx) => {
            const isActive = idx === activeIndex;
            return (
              <button
                key={screen.id}
                ref={(el) => {
                  tabRefs.current[idx] = el;
                }}
                type="button"
                role="tab"
                aria-selected={isActive}
                onClick={() => setActiveIndex(idx)}
                className={cn(
                  "inline-flex min-h-[36px] shrink-0 items-center rounded-full px-3.5 text-xs font-semibold transition-all duration-200 sm:min-h-[38px] sm:px-4",
                  isActive
                    ? "bg-accent-button text-accent-foreground shadow-sm"
                    : "text-text-secondary hover:text-text-primary"
                )}
              >
                {screen.tabLabel}
              </button>
            );
          })}
        </div>
      </div>

      <div
        role="tabpanel"
        aria-label={current.tabLabel}
        className="mt-8 grid w-full grid-cols-1 items-center gap-8 lg:mt-10 lg:grid-cols-12 lg:gap-12"
      >
        <div
          className={cn(
            "flex justify-center",
            current.aspect === "landscape" ? "lg:col-span-7" : "lg:col-span-5"
          )}
        >
          {current.aspect === "landscape" ? (
            <div className="phone-frame w-full max-w-[540px] rounded-[1.5rem] p-1.5">
              <div className="relative aspect-[20/9] w-full overflow-hidden rounded-[1.1rem] bg-black">
                <Image
                  src={withBasePath(current.imageSrc)}
                  alt={current.imageAlt}
                  fill
                  sizes="(max-width: 1024px) 100vw, 540px"
                  className="object-contain"
                />
              </div>
            </div>
          ) : (
            <div className="phone-frame w-[230px] sm:w-[255px] lg:w-[270px]">
              <div className="relative aspect-[9/20] w-full overflow-hidden rounded-[1.75rem] bg-black">
                <Image
                  src={withBasePath(current.imageSrc)}
                  alt={current.imageAlt}
                  fill
                  sizes="(max-width: 640px) 230px, 270px"
                  className="object-contain"
                />
              </div>
            </div>
          )}
        </div>

        <div
          className={cn(
            "flex flex-col items-center text-center lg:items-start lg:text-left",
            current.aspect === "landscape" ? "lg:col-span-5" : "lg:col-span-7"
          )}
        >
          <p className="font-mono text-xs font-medium tracking-[0.22em] text-text-muted">
            {stepCounter}
          </p>

          <h2 className="mt-2 font-display text-xl font-bold tracking-[-0.02em] text-text-primary sm:text-2xl lg:text-3xl">
            {current.title}
          </h2>

          <p className="mt-3 hidden max-w-lg text-sm leading-relaxed text-text-secondary lg:block lg:text-base">
            {current.summary}
          </p>

          <ul className="mt-5 w-full max-w-md space-y-3 text-left lg:max-w-lg">
            {current.tips.map((tip) => (
              <li
                key={tip}
                className="flex items-start gap-3 text-sm leading-relaxed text-text-secondary"
              >
                <span
                  aria-hidden="true"
                  className="mt-2.5 h-[2px] w-3.5 shrink-0 rounded-full bg-text-muted"
                />
                <span>{tip}</span>
              </li>
            ))}
          </ul>

          <div className="mt-8 flex flex-wrap items-center justify-center gap-3 lg:justify-start">
            <button
              type="button"
              onClick={goPrev}
              aria-label="Previous screen"
              className="inline-flex h-11 w-11 items-center justify-center rounded-full border border-border bg-surface/70 text-text-primary transition-colors hover:bg-surface-elevated"
            >
              <ChevronLeft className="h-4 w-4" aria-hidden="true" />
            </button>
            <button
              type="button"
              onClick={goNext}
              className="btn-pill-primary inline-flex min-h-[44px] items-center gap-1.5 rounded-full px-6 text-sm font-semibold"
            >
              <span>Next</span>
              <ChevronRight className="h-4 w-4" aria-hidden="true" />
            </button>
            <Link
              href="/downloads"
              className="btn-pill-ghost hidden min-h-[44px] items-center gap-2 rounded-full px-5 text-xs font-semibold lg:inline-flex"
            >
              <Download className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Download APK</span>
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
