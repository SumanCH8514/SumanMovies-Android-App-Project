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
    src: "/screenshots/mobile/Player Settings Model.jpg",
    alt: "SumanMovies App and Player Customization Settings",
    aspect: "landscape",
  },
};

function ShowcasePreview({ id }: { id: string }) {
  const media = showcaseImages[id] ?? showcaseImages.player;
  if (media.aspect === "landscape") {
    return (
      <div className="phone-frame w-full rounded-[1.5rem] p-1.5">
        <div className="relative aspect-[20/9] w-full overflow-hidden rounded-[1.1rem] bg-black">
          <Image
            src={withBasePath(media.src)}
            alt={media.alt}
            fill
            sizes="(max-width: 1024px) 100vw, 50vw"
            className="object-contain"
          />
        </div>
      </div>
    );
  }

  return (
    <div className="flex items-center justify-center">
      <div className="phone-frame w-full max-w-[260px]">
        <div className="relative aspect-[9/20] w-full overflow-hidden rounded-[1.75rem] bg-black">
          <Image
            src={withBasePath(media.src)}
            alt={media.alt}
            fill
            sizes="(max-width: 1024px) 260px, 260px"
            className="object-contain"
          />
        </div>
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
      "Explore ReAnime and AnimeXin catalogs enriched with AniList GraphQL metadata, a dedicated Donghua filter, preserved filter and scroll state, and resilient FlixCloud/Anikoto playback with automatic WebView fallback.",
    highlights: [
      "Donghua filter with persistent scroll & state",
      "FlixCloud URL refresh & HTTP 429 protection",
      "Anikoto Dub → Sub → ReAnime auto-recovery",
    ],
  },
  {
    id: "personalization",
    eyebrow: "Playback Automation",
    title: "Smart player settings & effortless binge controls",
    description:
      "Fine-tune how SumanMovies plays every episode with dedicated in-player settings—enable Auto-Play Next Episode, skip opening intros and closing credits automatically, and customize default audio, subtitles, and caption styling.",
    highlights: [
      "Auto-Play Next Episode",
      "Auto-Skip Intro & Outro / Credits",
      "Audio, subtitles & caption style presets",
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
              <h2 className="font-display text-[26px] font-bold tracking-[-0.02em] text-text-primary sm:text-4xl">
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
                  <p className="text-xs font-semibold uppercase tracking-[0.18em] text-text-muted">
                    {item.eyebrow}
                  </p>
                  <h3 className="mt-2 font-display text-2xl font-bold tracking-[-0.02em] text-text-primary sm:text-3xl">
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
