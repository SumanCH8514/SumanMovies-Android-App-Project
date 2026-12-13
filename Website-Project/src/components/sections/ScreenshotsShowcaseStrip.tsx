"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import Link from "next/link";
import Image from "next/image";
import { ArrowRight, ChevronLeft, ChevronRight, Sparkles } from "lucide-react";
import { Container } from "@/components/ui/Container";
import { Reveal } from "@/components/motion/MotionPrimitives";
import { withBasePath } from "@/lib/utils";

const screenCards = [
  {
    title: "Home & Discover",
    subtitle: "Trending hero & shelves",
    src: "/screenshots/mobile/homepage.jpg",
    alt: "SumanMovies Home and Discover screen",
  },
  {
    title: "Content Details",
    subtitle: "Overview, cast & artwork",
    src: "/screenshots/mobile/Content Details.jpg",
    alt: "SumanMovies Content Details screen",
  },
  {
    title: "Details & Seasons",
    subtitle: "TMDB metadata & episodes",
    src: "/screenshots/mobile/Content Details & Seasons.jpg",
    alt: "SumanMovies Content Details and Seasons screen",
  },
  {
    title: "Seasons & Episodes",
    subtitle: "Full season episode guide",
    src: "/screenshots/mobile/Seasons Page.jpg",
    alt: "SumanMovies Seasons browser screen",
  },
  {
    title: "Anime Hub",
    subtitle: "AniList & SUB/DUB tags",
    src: "/screenshots/mobile/Anime Hub (ReAnime).jpg",
    alt: "SumanMovies Anime Hub screen",
  },
  {
    title: "Live TV & IPTV",
    subtitle: "Categorized live channels",
    src: "/screenshots/mobile/Live TV & IPTV.jpg",
    alt: "SumanMovies Live TV and IPTV screen",
  },
  {
    title: "Quality & Servers",
    subtitle: "Multi-mirror stream picker",
    src: "/screenshots/mobile/Quality & Servers Drawer.jpg",
    alt: "SumanMovies Quality and Servers drawer",
  },
  {
    title: "Offline Manager",
    subtitle: "HLS to MP4 background queue",
    src: "/screenshots/mobile/Download Manager.jpg",
    alt: "SumanMovies Offline Download Manager screen",
  },
];

export function ScreenshotsShowcaseStrip() {
  const trackRef = useRef<HTMLDivElement>(null);
  const [paused, setPaused] = useState(false);
  const [dragging, setDragging] = useState(false);
  const dragState = useRef({ active: false, startX: 0, scrollLeft: 0 });

  const slideByCard = useCallback((direction: 1 | -1) => {
    const track = trackRef.current;
    if (!track) return;

    const firstCard = track.firstElementChild as HTMLElement | null;
    const step = firstCard ? firstCard.offsetWidth + 24 : 280;
    const maxScroll = track.scrollWidth - track.clientWidth;

    if (maxScroll <= 0) return;

    if (direction === 1 && track.scrollLeft >= maxScroll - 8) {
      track.scrollTo({ left: 0, behavior: "smooth" });
      return;
    }

    if (direction === -1 && track.scrollLeft <= 8) {
      track.scrollTo({ left: maxScroll, behavior: "smooth" });
      return;
    }

    track.scrollBy({ left: direction * step, behavior: "smooth" });
  }, []);

  useEffect(() => {
    if (paused || dragging) return;
    if (typeof window !== "undefined" && window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      return;
    }

    const timer = window.setInterval(() => {
      slideByCard(1);
    }, 3200);

    return () => window.clearInterval(timer);
  }, [paused, dragging, slideByCard]);

  const handlePointerDown = (event: React.PointerEvent<HTMLDivElement>) => {
    if (event.pointerType === "touch") return;
    const track = trackRef.current;
    if (!track) return;

    dragState.current = {
      active: true,
      startX: event.clientX,
      scrollLeft: track.scrollLeft,
    };
    setDragging(true);
  };

  const handlePointerMove = (event: React.PointerEvent<HTMLDivElement>) => {
    if (!dragState.current.active) return;
    const track = trackRef.current;
    if (!track) return;

    const delta = event.clientX - dragState.current.startX;
    track.scrollLeft = dragState.current.scrollLeft - delta;
  };

  const endDrag = () => {
    if (!dragState.current.active) return;
    dragState.current.active = false;
    setDragging(false);
  };

  return (
    <section
      id="screenshots"
      className="border-t border-border bg-bg-primary py-16 md:py-24"
    >
      <Container>
        <Reveal>
          <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
            <div className="max-w-2xl">
              <p className="text-xs font-semibold uppercase tracking-[0.18em] text-text-muted">
                Screenshots
              </p>
              <h2 className="mt-2.5 font-display text-[1.75rem] font-bold leading-tight tracking-[-0.02em] text-text-primary sm:text-4xl">
                Designed around your screen.
              </h2>
            </div>

            <Link
              href="/screenshots"
              className="inline-flex shrink-0 items-center gap-1.5 text-sm font-medium text-text-primary hover:underline"
            >
              <span>All 18 screenshots</span>
              <ArrowRight className="h-4 w-4" aria-hidden="true" />
            </Link>
          </div>
        </Reveal>

        <div
          className="mt-10 flex items-center gap-3 sm:gap-4"
          onMouseEnter={() => setPaused(true)}
          onMouseLeave={() => {
            setPaused(false);
            endDrag();
          }}
          onFocus={() => setPaused(true)}
          onBlur={() => setPaused(false)}
        >
          <button
            type="button"
            onClick={() => slideByCard(-1)}
            aria-label="Previous screenshot"
            className="hidden h-11 w-11 shrink-0 -translate-y-4 items-center justify-center rounded-full border border-border bg-surface/80 text-text-primary shadow-md backdrop-blur-md transition-all duration-200 hover:scale-105 hover:bg-surface-elevated active:scale-95 md:inline-flex"
          >
            <ChevronLeft className="h-5 w-5" aria-hidden="true" />
          </button>

          <div className="relative min-w-0 flex-1">
            <div
              aria-hidden="true"
              className="pointer-events-none absolute inset-y-0 left-0 z-10 hidden w-8 bg-gradient-to-r from-bg-primary to-transparent sm:block"
            />
            <div
              aria-hidden="true"
              className="pointer-events-none absolute inset-y-0 right-0 z-10 hidden w-8 bg-gradient-to-l from-bg-primary to-transparent sm:block"
            />

            <div
              ref={trackRef}
              onTouchStart={() => setPaused(true)}
              onTouchEnd={() => setPaused(false)}
              onPointerDown={handlePointerDown}
              onPointerMove={handlePointerMove}
              onPointerUp={endDrag}
              onPointerCancel={endDrag}
              className="flex snap-x snap-mandatory gap-5 overflow-x-auto pb-2 select-none [scrollbar-width:none] sm:gap-6 [&::-webkit-scrollbar]:hidden"
              style={{ cursor: dragging ? "grabbing" : "grab" }}
            >
            {screenCards.map((card) => (
              <div
                key={card.title}
                className="w-[235px] shrink-0 snap-start sm:w-[255px] lg:w-[270px]"
              >
                <div className="group flex flex-col">
                  <div className="phone-frame transition-transform duration-500 group-hover:-translate-y-1.5">
                    <div className="relative aspect-[9/20] w-full overflow-hidden rounded-[1.75rem] bg-black">
                      <Image
                        src={withBasePath(card.src)}
                        alt={card.alt}
                        fill
                        draggable={false}
                        sizes="(max-width: 640px) 235px, (max-width: 1024px) 255px, 270px"
                        className="pointer-events-none object-contain"
                      />
                    </div>
                  </div>
                  <div className="mt-3.5 px-1">
                    <p className="font-display text-sm font-semibold text-text-primary">
                      {card.title}
                    </p>
                    <p className="text-xs text-text-muted">{card.subtitle}</p>
                  </div>
                </div>
              </div>
            ))}

            <div className="w-[235px] shrink-0 snap-start sm:w-[255px] lg:w-[270px]">
              <div className="flex h-full flex-col">
                <div className="phone-frame flex flex-1">
                  <div className="surface-panel flex aspect-[9/20] w-full flex-col items-center justify-center rounded-[1.75rem] p-6 text-center">
                    <div className="flex h-11 w-11 items-center justify-center rounded-full border border-border bg-surface text-text-primary">
                      <Sparkles className="h-5 w-5" aria-hidden="true" />
                    </div>
                    <p className="mt-5 font-display text-lg font-bold leading-snug text-text-primary">
                      And much more inside...
                    </p>
                    <p className="mt-2 text-xs leading-relaxed text-text-muted">
                      Player &middot; Subtitles &middot; Multi-Audio &middot; 4K
                    </p>
                    <Link
                      href="/screenshots"
                      className="btn-pill-ghost mt-6 inline-flex items-center gap-1.5 rounded-full px-4 py-2 text-xs font-semibold"
                    >
                      <span>Open gallery</span>
                      <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
                    </Link>
                  </div>
                </div>
                <div className="mt-3.5 px-1">
                  <p className="font-display text-sm font-semibold text-text-primary">
                    Full App Tour
                  </p>
                  <p className="text-xs text-text-muted">18 verified mobile screens</p>
                </div>
              </div>
            </div>
          </div>
          </div>

          <button
            type="button"
            onClick={() => slideByCard(1)}
            aria-label="Next screenshot"
            className="hidden h-11 w-11 shrink-0 -translate-y-4 items-center justify-center rounded-full border border-border bg-surface/80 text-text-primary shadow-md backdrop-blur-md transition-all duration-200 hover:scale-105 hover:bg-surface-elevated active:scale-95 md:inline-flex"
          >
            <ChevronRight className="h-5 w-5" aria-hidden="true" />
          </button>
        </div>

        <div className="mt-4 flex items-center justify-center gap-3 md:hidden">
          <button
            type="button"
            onClick={() => slideByCard(-1)}
            aria-label="Previous screenshot"
            className="inline-flex h-10 w-10 items-center justify-center rounded-full border border-border bg-surface/80 text-text-primary transition-colors hover:bg-surface-elevated"
          >
            <ChevronLeft className="h-4 w-4" aria-hidden="true" />
          </button>
          <button
            type="button"
            onClick={() => slideByCard(1)}
            aria-label="Next screenshot"
            className="inline-flex h-10 w-10 items-center justify-center rounded-full border border-border bg-surface/80 text-text-primary transition-colors hover:bg-surface-elevated"
          >
            <ChevronRight className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>
      </Container>
    </section>
  );
}
