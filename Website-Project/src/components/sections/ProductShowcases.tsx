import Link from "next/link";
import Image from "next/image";
import { ArrowRight } from "lucide-react";
import { Container } from "@/components/ui/Container";
import { Reveal } from "@/components/motion/MotionPrimitives";
import { withBasePath } from "@/lib/utils";

const showcaseImages: Record<
  string,
  { src: string; alt: string; aspect: "landscape" | "portrait" }
> = {
  player: {
    src: "/screenshots/mobile/Modern Video Player.jpg",
    alt: "SumanMovies Media3 ExoPlayer interface",
    aspect: "landscape",
  },
  downloads: {
    src: "/screenshots/mobile/Download Manager.jpg",
    alt: "SumanMovies Offline Download Manager",
    aspect: "portrait",
  },
  livetv: {
    src: "/screenshots/mobile/Live TV & IPTV.jpg",
    alt: "SumanMovies Live TV and IPTV channels",
    aspect: "portrait",
  },
  anime: {
    src: "/screenshots/mobile/Anime Hub (ReAnime).jpg",
    alt: "SumanMovies ReAnime and AniList Anime Hub",
    aspect: "portrait",
  },
  personalization: {
    src: "/screenshots/mobile/Theme & Accent Customization.jpg",
    alt: "SumanMovies Theme and Accent Customization",
    aspect: "portrait",
  },
};

function ShowcasePreview({ id }: { id: string }) {
  const media = showcaseImages[id] ?? showcaseImages.player;
  if (media.aspect === "landscape") {
    return (
      <div className="overflow-hidden rounded-card border border-border bg-surface-elevated p-2 shadow-sm">
        <div className="relative aspect-video w-full overflow-hidden rounded-[10px] border border-border bg-bg-secondary">
          <Image
            src={withBasePath(media.src)}
            alt={media.alt}
            fill
            sizes="(max-width: 1024px) 100vw, 50vw"
            className="object-cover"
          />
        </div>
      </div>
    );
  }

  return (
    <div className="flex items-center justify-center rounded-card border border-border bg-surface-elevated p-4 shadow-sm sm:p-6">
      <div className="relative aspect-[9/19.5] w-full max-w-[230px] overflow-hidden rounded-[16px] border border-border bg-bg-secondary shadow-md">
        <Image
          src={withBasePath(media.src)}
          alt={media.alt}
          fill
          sizes="(max-width: 1024px) 230px, 230px"
          className="object-cover object-top"
        />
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
