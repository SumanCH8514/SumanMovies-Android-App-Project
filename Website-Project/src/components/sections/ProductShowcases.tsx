import Link from "next/link";
import { ArrowRight, Download, Palette, Play, Radio, Sparkles } from "lucide-react";
import { Container } from "@/components/ui/Container";
import { InteractiveCard, Reveal } from "@/components/motion/MotionPrimitives";

const showcases = [
  {
    id: "player",
    eyebrow: "Advanced Media Player",
    title: "Built on Media3 ExoPlayer 1.5.0",
    description:
      "Stream adaptive HLS and DASH video with hardware-accelerated decoding and Jellyfin FFmpeg fallback for AC3, EAC3, TrueHD, and DTS audio tracks. Adjust brightness, volume, playback speed, subtitles, aspect ratio, or enter Picture-in-Picture effortlessly.",
    highlights: [
      "In-player Quality & Servers drawer",
      "TheIntroDB auto-skip & Next Episode prompt",
      "Proactive seek-bar frame previews",
    ],
    icon: Play,
    panelLabel: "16:9 Landscape Player Preview",
    panelDetail: "Gesture overlays · Audio & subtitle switcher · PiP",
  },
  {
    id: "downloads",
    eyebrow: "Offline Downloads",
    title: "Segmented HLS to seekable MP4",
    description:
      "Download authorized streams in the background with a persistent Android foreground service. Concurrent M3U8 TS segment downloads are automatically remuxed via MediaRemuxer into standard MP4 files with pause, resume, cancel, and live MB/s telemetry.",
    highlights: [
      "Persistent Room DB download queue",
      "Wi-Fi-only download preference",
      "Open in-app or via FileProvider",
    ],
    icon: Download,
    panelLabel: "Download Manager Preview",
    panelDetail: "Real-time MB/s speed · ETA · MP4 remuxing",
  },
  {
    id: "livetv",
    eyebrow: "Live TV",
    title: "Categorized IPTV channel browsing",
    description:
      "Browse live streams organized into Entertainment, Movies, Sports, News, and Music grids. Built-in Media3 recovery handles live-window drift automatically for uninterrupted channel playback.",
    highlights: [
      "Quick channel search and switching",
      "Adaptive M3U8 live playback",
      "Resilient behind-live-window recovery",
    ],
    icon: Radio,
    panelLabel: "Live TV Directory Preview",
    panelDetail: "Category grids · Instant M3U8 playback",
  },
  {
    id: "anime",
    eyebrow: "Anime Discovery",
    title: "AniList-powered anime & episode hub",
    description:
      "Explore ReAnime and AnimeXin catalogs enriched with AniList GraphQL metadata, relations, prequel/sequel links, and SUB/DUB indicators. Switch seamlessly between inline playback and sensor-landscape fullscreen.",
    highlights: [
      "Compact grid and rich list episode pickers",
      "Auto-play next episode & sequel transitions",
      "Concurrent mirror racing for fast startup",
    ],
    icon: Sparkles,
    panelLabel: "ReAnime Hub Preview",
    panelDetail: "AniList metadata · Inline & fullscreen player",
  },
  {
    id: "personalization",
    eyebrow: "Make It Your Own",
    title: "Dark, Light & 7 curated accent palettes",
    description:
      "Tailor the app to match your device and preference with Light, Dark, and System appearance modes, seven accent color palettes, and selectable home navigation styles—all synced optionally via Firestore.",
    highlights: [
      "Contrast-adaptive status & navigation bars",
      "Segmented controls or Top Glass Bar",
      "Local search history management",
    ],
    icon: Palette,
    panelLabel: "Theme Customization Preview",
    panelDetail: "7 Accent Palettes · Dark / Light / System",
  },
];

export function ProductShowcases() {
  return (
    <section className="border-t border-border bg-bg-secondary py-16 md:py-24">
      <Container>
        <Reveal>
          <div className="max-w-2xl">
            <h2 className="text-[28px] font-bold tracking-tight text-text-primary sm:text-4xl">
              Designed around real playback engineering
            </h2>
            <p className="mt-3 text-base text-text-secondary">
              Every subsystem in SumanMovies is built natively in Kotlin and Jetpack Compose for
              responsive performance and clean usability.
            </p>
          </div>
        </Reveal>

        <div className="mt-14 space-y-16 md:space-y-24">
          {showcases.map((item, idx) => {
            const Icon = item.icon;
            const isReversed = idx % 2 === 1;
            return (
              <div
                key={item.id}
                className="grid grid-cols-1 items-center gap-8 lg:grid-cols-12 lg:gap-12"
              >
                <Reveal
                  direction={isReversed ? "left" : "right"}
                  className={isReversed ? "lg:order-2 lg:col-span-6" : "lg:col-span-6"}
                >
                  <p className="text-xs font-semibold uppercase tracking-wider text-accent">
                    {item.eyebrow}
                  </p>
                  <h3 className="mt-2 text-2xl font-bold tracking-tight text-text-primary sm:text-3xl">
                    {item.title}
                  </h3>
                  <p className="mt-4 text-base leading-relaxed text-text-secondary">
                    {item.description}
                  </p>
                  <ul className="mt-5 space-y-2.5">
                    {item.highlights.map((point) => (
                      <li
                        key={point}
                        className="flex items-center gap-2.5 text-sm text-text-primary"
                      >
                        <span
                          className="h-1.5 w-1.5 shrink-0 rounded-full bg-accent"
                          aria-hidden="true"
                        />
                        <span>{point}</span>
                      </li>
                    ))}
                  </ul>
                </Reveal>

                <Reveal
                  direction={isReversed ? "right" : "left"}
                  delay={0.08}
                  className={isReversed ? "lg:order-1 lg:col-span-6" : "lg:col-span-6"}
                >
                  <InteractiveCard>
                    <div className="group flex aspect-video flex-col items-center justify-center rounded-card border border-border bg-surface-elevated p-8 text-center shadow-sm transition-colors duration-150 hover:border-accent/40">
                      <div className="flex h-12 w-12 items-center justify-center rounded-[10px] border border-border bg-surface text-accent transition-transform duration-200 group-hover:scale-105">
                        <Icon className="h-6 w-6" aria-hidden="true" />
                      </div>
                      <p className="mt-4 text-base font-semibold text-text-primary">
                        {item.panelLabel}
                      </p>
                      <p className="mt-1.5 text-sm text-text-muted">{item.panelDetail}</p>
                      <Link
                        href="/screenshots"
                        className="mt-5 inline-flex items-center gap-1.5 text-xs font-medium text-accent hover:underline"
                      >
                        <span>View screenshot gallery</span>
                        <ArrowRight className="h-3.5 w-3.5 transition-transform duration-150 group-hover:translate-x-0.5" aria-hidden="true" />
                      </Link>
                    </div>
                  </InteractiveCard>
                </Reveal>
              </div>
            );
          })}
        </div>
      </Container>
    </section>
  );
}
