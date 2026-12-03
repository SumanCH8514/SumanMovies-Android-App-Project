import Link from "next/link";
import { ArrowRight, Check, Pause, Play, Radio, Subtitles, Volume2 } from "lucide-react";
import { Container } from "@/components/ui/Container";
import { Reveal } from "@/components/motion/MotionPrimitives";

function ShowcasePreview({ id }: { id: string }) {
  if (id === "player") {
    return (
      <div className="overflow-hidden rounded-card border border-border bg-surface-elevated p-5 shadow-sm">
        <div className="flex items-center justify-between text-xs text-text-muted">
          <span className="font-medium text-text-primary">Media3 ExoPlayer &middot; 1080p</span>
          <span>HLS &middot; AC3 Audio</span>
        </div>
        <div className="mt-4 rounded-[10px] border border-border bg-bg-secondary p-4">
          <div className="flex items-center justify-between font-mono text-xs text-text-secondary">
            <span>24:18</span>
            <span className="rounded bg-surface px-2 py-0.5 font-sans text-[11px] text-text-primary">
              Next Episode
            </span>
            <span>43:49</span>
          </div>
          <div className="mt-2.5 h-1.5 w-full overflow-hidden rounded-full bg-surface">
            <div className="h-full w-[56%] rounded-full bg-accent" />
          </div>
          <div className="mt-4 flex items-center justify-between text-text-secondary">
            <div className="flex items-center gap-3">
              <Play className="h-4 w-4 text-text-primary" aria-hidden="true" />
              <Volume2 className="h-4 w-4" aria-hidden="true" />
              <Subtitles className="h-4 w-4" aria-hidden="true" />
            </div>
            <span className="rounded border border-border bg-surface px-2 py-0.5 text-[11px] font-medium text-text-primary">
              1.0x &middot; PiP
            </span>
          </div>
        </div>
      </div>
    );
  }

  if (id === "downloads") {
    return (
      <div className="overflow-hidden rounded-card border border-border bg-surface-elevated p-5 shadow-sm">
        <div className="flex items-center justify-between text-xs">
          <span className="font-medium text-text-primary">Foreground Download Queue</span>
          <span className="font-mono text-accent">4.8 MB/s</span>
        </div>
        <div className="mt-4 space-y-3">
          <div className="rounded-[10px] border border-border bg-bg-secondary p-3.5">
            <div className="flex items-center justify-between gap-2 text-xs">
              <span className="truncate font-medium text-text-primary">
                Episode 04 &middot; 1080p.mp4
              </span>
              <span className="shrink-0 text-text-muted">72%</span>
            </div>
            <div className="mt-2 h-1.5 w-full overflow-hidden rounded-full bg-surface">
              <div className="h-full w-[72%] rounded-full bg-accent" />
            </div>
            <div className="mt-2 flex items-center justify-between text-[11px] text-text-muted">
              <span>HLS segments &rarr; MP4 remux</span>
              <span className="inline-flex items-center gap-1 text-text-secondary">
                <Pause className="h-3 w-3" aria-hidden="true" /> Pause
              </span>
            </div>
          </div>
          <div className="flex items-center justify-between rounded-[10px] border border-border bg-bg-secondary px-3.5 py-2.5 text-xs">
            <span className="truncate text-text-secondary">Episode 03 &middot; 1080p.mp4</span>
            <span className="inline-flex items-center gap-1 font-medium text-emerald-600 dark:text-emerald-400">
              <Check className="h-3.5 w-3.5" aria-hidden="true" /> Saved
            </span>
          </div>
        </div>
      </div>
    );
  }

  if (id === "livetv") {
    const categories = ["Entertainment", "Movies", "Sports", "News", "Music"];
    return (
      <div className="overflow-hidden rounded-card border border-border bg-surface-elevated p-5 shadow-sm">
        <div className="flex items-center justify-between text-xs">
          <span className="font-medium text-text-primary">Live TV &amp; IPTV Directory</span>
          <span className="inline-flex items-center gap-1 text-emerald-600 dark:text-emerald-400">
            <Radio className="h-3.5 w-3.5" aria-hidden="true" /> M3U8
          </span>
        </div>
        <div className="mt-4 flex flex-wrap gap-2">
          {categories.map((cat, idx) => (
            <span
              key={cat}
              className={
                idx === 0
                  ? "rounded-[8px] bg-accent-button px-3 py-1.5 text-xs font-medium text-white"
                  : "rounded-[8px] border border-border bg-bg-secondary px-3 py-1.5 text-xs text-text-secondary"
              }
            >
              {cat}
            </span>
          ))}
        </div>
        <p className="mt-4 text-xs text-text-muted">
          Adaptive live-window recovery for continuous M3U8 playback.
        </p>
      </div>
    );
  }

  if (id === "anime") {
    const episodes = [
      { ep: "EP 01", tag: "SUB · DUB" },
      { ep: "EP 02", tag: "SUB · DUB" },
      { ep: "EP 03", tag: "SUB" },
      { ep: "EP 04", tag: "SUB" },
    ];
    return (
      <div className="overflow-hidden rounded-card border border-border bg-surface-elevated p-5 shadow-sm">
        <div className="flex items-center justify-between text-xs">
          <span className="font-medium text-text-primary">ReAnime &amp; AniList Hub</span>
          <span className="text-text-muted">Mirror Racing</span>
        </div>
        <div className="mt-4 grid grid-cols-2 gap-2.5">
          {episodes.map((item, idx) => (
            <div
              key={item.ep}
              className={
                idx === 0
                  ? "rounded-[8px] border border-accent bg-accent/10 px-3 py-2 text-xs"
                  : "rounded-[8px] border border-border bg-bg-secondary px-3 py-2 text-xs"
              }
            >
              <p className="font-semibold text-text-primary">{item.ep}</p>
              <p className="mt-0.5 text-[11px] text-text-muted">{item.tag}</p>
            </div>
          ))}
        </div>
      </div>
    );
  }

  const palettes = [
    { name: "Indigo", color: "#6366F1" },
    { name: "Crimson", color: "#E50914" },
    { name: "Gold", color: "#EAB308" },
    { name: "Purple", color: "#8B5CF6" },
    { name: "Cyan", color: "#06B6D4" },
    { name: "Emerald", color: "#10B981" },
    { name: "Mono", color: "#64748B" },
  ];
  return (
    <div className="overflow-hidden rounded-card border border-border bg-surface-elevated p-5 shadow-sm">
      <div className="flex items-center justify-between text-xs">
        <span className="font-medium text-text-primary">Appearance &amp; Palettes</span>
        <span className="text-text-muted">Dark / Light / System</span>
      </div>
      <div className="mt-4 flex flex-wrap gap-2.5">
        {palettes.map((p) => (
          <div
            key={p.name}
            className="flex items-center gap-2 rounded-[8px] border border-border bg-bg-secondary px-2.5 py-1.5 text-xs text-text-secondary"
          >
            <span
              className="h-3 w-3 rounded-full"
              style={{ backgroundColor: p.color }}
              aria-hidden="true"
            />
            <span>{p.name}</span>
          </div>
        ))}
      </div>
    </div>
  );
}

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
  },
];

export function ProductShowcases() {
  return (
    <section className="border-t border-border bg-bg-secondary py-14 md:py-24">
      <Container>
        <Reveal>
          <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
            <div className="max-w-2xl">
              <h2 className="text-[26px] font-bold tracking-tight text-text-primary sm:text-4xl">
                Designed around real playback engineering
              </h2>
              <p className="mt-2.5 text-sm leading-relaxed text-text-secondary sm:text-base">
                Every subsystem in SumanMovies is built natively in Kotlin and Jetpack Compose for
                responsive performance and clean usability.
              </p>
            </div>
            <Link
              href="/screenshots"
              className="inline-flex shrink-0 items-center gap-1.5 text-sm font-medium text-accent hover:underline"
            >
              <span>Screenshot gallery</span>
              <ArrowRight className="h-4 w-4" aria-hidden="true" />
            </Link>
          </div>
        </Reveal>

        <div className="mt-12 space-y-14 md:mt-16 md:space-y-20">
          {showcases.map((item, idx) => {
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
                  <p className="mt-3 text-sm leading-relaxed text-text-secondary sm:mt-4 sm:text-base">
                    {item.description}
                  </p>
                  <ul className="mt-4 space-y-2 sm:mt-5">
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
                  delay={0.06}
                  className={isReversed ? "lg:order-1 lg:col-span-6" : "lg:col-span-6"}
                >
                  <ShowcasePreview id={item.id} />
                </Reveal>
              </div>
            );
          })}
        </div>
      </Container>
    </section>
  );
}
