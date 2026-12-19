"use client";

import { useEffect, useMemo, useState } from "react";
import { useSearchParams } from "next/navigation";
import Link from "next/link";
import {
  ArrowLeft,
  Calendar,
  Download,
  ExternalLink,
  Film,
  Loader2,
  Play,
  Share2,
  Smartphone,
  Star,
  Tv,
} from "lucide-react";

interface SharedDetails {
  title: string;
  overview: string | null;
  posterUrl: string | null;
  backdropUrl: string | null;
  year: string | null;
  rating: string | null;
  genres: string[];
  runtime: string | null;
  typeLabel: string;
}

interface LatestApkInfo {
  version: string;
  downloadUrl: string;
  releaseUrl: string;
  assetName: string;
  sizeLabel: string | null;
}

const GITHUB_RELEASE_API =
  "https://api.github.com/repos/SumanCH8514/SumanMovies-Android-App-Project/releases/latest";
const GITHUB_RELEASES_FALLBACK =
  "https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases/latest";
const TMDB_PROXY_BASE = "https://proxy.tmdb.sumanonline.com";
const TMDB_IMAGE_BASE = "https://image.tmdb.org/t/p";
const ANILIST_API = "https://graphql.anilist.co";

function stripHtml(value: string): string {
  return value.replace(/<[^>]+>/g, "").replace(/\s+/g, " ").trim();
}

function formatBytes(bytes?: number): string | null {
  if (!bytes || bytes <= 0) return null;
  const mb = bytes / (1024 * 1024);
  return `${mb.toFixed(1)} MB`;
}

function extractTmdbId(rawId: string): string | null {
  if (/^\d+$/.test(rawId)) return rawId;
  const match = rawId.match(/^tmdb:(\d+)$/i);
  return match ? match[1] : null;
}

function extractAnilistId(rawId: string): number | null {
  const reanimeMatch = rawId.match(/^reanime:(\d+)(?::|$)/i);
  if (reanimeMatch) return Number(reanimeMatch[1]);
  const numericMatch = rawId.match(/^(\d+)$/);
  if (numericMatch) return Number(numericMatch[1]);
  return null;
}

function buildDeepLinkUri(type: string, id: string): string {
  const params = new URLSearchParams();
  params.set("type", type);
  params.set("id", id);
  return `sumanmovies://share?${params.toString()}`;
}

function buildAndroidIntentUri(type: string, id: string, fallbackUrl: string): string {
  const params = new URLSearchParams();
  params.set("type", type);
  params.set("id", id);
  const encodedFallback = encodeURIComponent(fallbackUrl);
  return `intent://share?${params.toString()}#Intent;scheme=sumanmovies;package=com.sumanonline.sumanmovies;S.browser_fallback_url=${encodedFallback};end`;
}

function getTypeLabel(rawType: string): string {
  const lower = rawType.toLowerCase();
  if (lower === "anime") return "Anime";
  if (lower === "series" || lower === "tv") return "Series";
  return "Movie";
}

export function ShareContentClient() {
  const searchParams = useSearchParams();
  const rawType = (searchParams.get("type") ?? "movie").toLowerCase();
  const rawId = (searchParams.get("id") ?? "").trim();
  const fallbackTitle = (searchParams.get("title") ?? "").trim();
  const fallbackPoster = (searchParams.get("poster") ?? "").trim();
  const fallbackYear = (searchParams.get("year") ?? "").trim();

  const normalizedType = useMemo(() => {
    if (rawId.toLowerCase().startsWith("reanime:")) return "anime";
    if (rawType === "anime") return "anime";
    if (rawType === "series" || rawType === "tv") return "series";
    return "movie";
  }, [rawId, rawType]);

  const [details, setDetails] = useState<SharedDetails>({
    title: fallbackTitle || "Shared Title",
    overview: null,
    posterUrl: fallbackPoster || null,
    backdropUrl: null,
    year: fallbackYear || null,
    rating: null,
    genres: [],
    runtime: null,
    typeLabel: getTypeLabel(normalizedType),
  });
  const [isLoadingDetails, setIsLoadingDetails] = useState<boolean>(Boolean(rawId));
  const [latestApk, setLatestApk] = useState<LatestApkInfo>({
    version: "Latest",
    downloadUrl: GITHUB_RELEASES_FALLBACK,
    releaseUrl: GITHUB_RELEASES_FALLBACK,
    assetName: "SumanMovies APK",
    sizeLabel: null,
  });
  const [isLoadingApk, setIsLoadingApk] = useState<boolean>(true);
  const [copied, setCopied] = useState<boolean>(false);

  const deepLinkUri = useMemo(
    () => (rawId ? buildDeepLinkUri(normalizedType, rawId) : "sumanmovies://share"),
    [normalizedType, rawId],
  );

  useEffect(() => {
    if (!rawId || typeof window === "undefined") return;
    const ua = window.navigator.userAgent || "";
    const isAndroid = /Android/i.test(ua);
    if (!isAndroid) return;

    const alreadyAttemptedKey = `sumanmovies_share_opened_${normalizedType}_${rawId}`;
    try {
      if (window.sessionStorage.getItem(alreadyAttemptedKey) === "1") return;
      window.sessionStorage.setItem(alreadyAttemptedKey, "1");
    } catch {}

    const timer = window.setTimeout(() => {
      window.location.href = deepLinkUri;
    }, 150);

    return () => window.clearTimeout(timer);
  }, [deepLinkUri, normalizedType, rawId]);

  useEffect(() => {
    let cancelled = false;
    async function loadLatestRelease() {
      try {
        const res = await fetch(GITHUB_RELEASE_API, {
          headers: { Accept: "application/vnd.github+json" },
        });
        if (!res.ok) return;
        const data = (await res.json()) as {
          tag_name?: string;
          html_url?: string;
          assets?: Array<{
            name?: string;
            browser_download_url?: string;
            size?: number;
          }>;
        };
        const assets = data.assets ?? [];
        const preferredApk =
          assets.find((a) => a.name && /release.*\.apk$/i.test(a.name) && !/unsigned/i.test(a.name)) ??
          assets.find((a) => a.name && /\.apk$/i.test(a.name) && !/tv/i.test(a.name)) ??
          assets.find((a) => a.name && /\.apk$/i.test(a.name));

        if (!cancelled) {
          setLatestApk({
            version: data.tag_name ?? "Latest",
            downloadUrl: preferredApk?.browser_download_url ?? data.html_url ?? GITHUB_RELEASES_FALLBACK,
            releaseUrl: data.html_url ?? GITHUB_RELEASES_FALLBACK,
            assetName: preferredApk?.name ?? "SumanMovies Release APK",
            sizeLabel: formatBytes(preferredApk?.size),
          });
        }
      } catch {
      } finally {
        if (!cancelled) setIsLoadingApk(false);
      }
    }
    loadLatestRelease();
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    if (!rawId) {
      setIsLoadingDetails(false);
      return;
    }

    let cancelled = false;

    async function fetchDetails() {
      try {
        if (normalizedType === "anime") {
          const anilistId = extractAnilistId(rawId);
          if (anilistId) {
            const query = `query ($id: Int) { Media(id: $id, type: ANIME) { title { english romaji native } description(asHtml: false) averageScore genres episodes seasonYear startDate { year } coverImage { extraLarge large } bannerImage } }`;
            const res = await fetch(ANILIST_API, {
              method: "POST",
              headers: { "Content-Type": "application/json", Accept: "application/json" },
              body: JSON.stringify({ query, variables: { id: anilistId } }),
            });
            if (res.ok) {
              const json = (await res.json()) as {
                data?: {
                  Media?: {
                    title?: { english?: string; romaji?: string; native?: string };
                    description?: string;
                    averageScore?: number;
                    genres?: string[];
                    episodes?: number;
                    seasonYear?: number;
                    startDate?: { year?: number };
                    coverImage?: { extraLarge?: string; large?: string };
                    bannerImage?: string;
                  };
                };
              };
              const media = json.data?.Media;
              if (media && !cancelled) {
                const resolvedTitle =
                  media.title?.english || media.title?.romaji || media.title?.native || fallbackTitle || "Anime";
                setDetails({
                  title: resolvedTitle,
                  overview: media.description ? stripHtml(media.description) : null,
                  posterUrl: media.coverImage?.extraLarge || media.coverImage?.large || fallbackPoster || null,
                  backdropUrl: media.bannerImage || media.coverImage?.extraLarge || null,
                  year: String(media.seasonYear || media.startDate?.year || fallbackYear || "") || null,
                  rating: media.averageScore ? (media.averageScore / 10).toFixed(1) : null,
                  genres: (media.genres ?? []).slice(0, 4),
                  runtime: media.episodes ? `${media.episodes} Episodes` : null,
                  typeLabel: "Anime",
                });
                return;
              }
            }
          }
        }

        const tmdbId = extractTmdbId(rawId);
        if (tmdbId) {
          const endpoint = normalizedType === "movie" ? "movie" : "tv";
          const res = await fetch(`${TMDB_PROXY_BASE}/3/${endpoint}/${tmdbId}`);
          if (res.ok) {
            const data = (await res.json()) as {
              title?: string;
              name?: string;
              overview?: string;
              poster_path?: string;
              backdrop_path?: string;
              release_date?: string;
              first_air_date?: string;
              vote_average?: number;
              genres?: Array<{ name?: string }>;
              runtime?: number;
              number_of_seasons?: number;
            };
            if (!cancelled) {
              const dateStr = data.release_date || data.first_air_date || "";
              const yearStr = dateStr ? dateStr.slice(0, 4) : fallbackYear;
              const runtimeStr =
                endpoint === "movie" && data.runtime
                  ? `${Math.floor(data.runtime / 60)}h ${data.runtime % 60}m`
                  : endpoint === "tv" && data.number_of_seasons
                    ? `${data.number_of_seasons} Season${data.number_of_seasons > 1 ? "s" : ""}`
                    : null;
              setDetails({
                title: data.title || data.name || fallbackTitle || "Shared Title",
                overview: data.overview || null,
                posterUrl: data.poster_path ? `${TMDB_IMAGE_BASE}/w500${data.poster_path}` : fallbackPoster || null,
                backdropUrl: data.backdrop_path ? `${TMDB_IMAGE_BASE}/w1280${data.backdrop_path}` : null,
                year: yearStr || null,
                rating: data.vote_average && data.vote_average > 0 ? data.vote_average.toFixed(1) : null,
                genres: (data.genres ?? []).map((g) => g.name ?? "").filter(Boolean).slice(0, 4),
                runtime: runtimeStr,
                typeLabel: getTypeLabel(normalizedType),
              });
            }
          }
        }
      } catch {
      } finally {
        if (!cancelled) setIsLoadingDetails(false);
      }
    }

    fetchDetails();
    return () => {
      cancelled = true;
    };
  }, [fallbackPoster, fallbackTitle, fallbackYear, normalizedType, rawId]);

  const handleOpenInApp = () => {
    if (typeof window === "undefined") return;
    const ua = window.navigator.userAgent || "";
    if (/Android/i.test(ua) && rawId) {
      window.location.href = buildAndroidIntentUri(normalizedType, rawId, window.location.href);
      return;
    }
    window.location.href = deepLinkUri;
  };

  const handleCopyShareLink = async () => {
    if (typeof window === "undefined") return;
    try {
      await window.navigator.clipboard.writeText(window.location.href);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 2000);
    } catch {}
  };

  return (
    <div className="relative min-h-[calc(100vh-4rem)] overflow-hidden bg-bg-primary text-text-primary">
      {details.backdropUrl && (
        <div className="pointer-events-none absolute inset-0 overflow-hidden">
          <img
            src={details.backdropUrl}
            alt=""
            className="h-full w-full scale-105 object-cover opacity-20 blur-2xl"
          />
          <div className="absolute inset-0 bg-gradient-to-b from-bg-primary/60 via-bg-primary/85 to-bg-primary" />
        </div>
      )}

      <div className="relative mx-auto max-w-5xl px-4 py-10 sm:px-6 sm:py-16">
        <Link
          href="/"
          className="mb-8 inline-flex items-center gap-2 text-sm font-medium text-text-secondary transition-colors hover:text-text-primary"
        >
          <ArrowLeft className="h-4 w-4" />
          Back to SumanMovies
        </Link>

        <div className="grid gap-8 md:grid-cols-[260px_1fr] md:gap-10">
          <div className="mx-auto w-full max-w-[240px] md:mx-0 md:max-w-none">
            <div className="aspect-[2/3] overflow-hidden rounded-2xl border border-border bg-bg-secondary shadow-2xl">
              {details.posterUrl ? (
                <img
                  src={details.posterUrl}
                  alt={details.title}
                  className="h-full w-full object-cover"
                />
              ) : (
                <div className="flex h-full w-full flex-col items-center justify-center gap-3 text-text-secondary">
                  {normalizedType === "movie" ? (
                    <Film className="h-12 w-12 opacity-60" />
                  ) : (
                    <Tv className="h-12 w-12 opacity-60" />
                  )}
                  <span className="text-xs font-medium uppercase tracking-wider">
                    {details.typeLabel}
                  </span>
                </div>
              )}
            </div>
          </div>

          <div className="flex flex-col justify-center">
            <div className="mb-3 flex flex-wrap items-center gap-2">
              <span className="inline-flex items-center rounded-full border border-border bg-bg-secondary px-3 py-1 text-xs font-semibold uppercase tracking-wide text-text-primary">
                {details.typeLabel}
              </span>
              {details.year && (
                <span className="inline-flex items-center gap-1 rounded-full border border-border bg-bg-secondary px-3 py-1 text-xs font-medium text-text-secondary">
                  <Calendar className="h-3.5 w-3.5" />
                  {details.year}
                </span>
              )}
              {details.rating && (
                <span className="inline-flex items-center gap-1 rounded-full border border-amber-500/30 bg-amber-500/10 px-3 py-1 text-xs font-semibold text-amber-400">
                  <Star className="h-3.5 w-3.5 fill-amber-400" />
                  {details.rating}
                </span>
              )}
              {details.runtime && (
                <span className="inline-flex items-center rounded-full border border-border bg-bg-secondary px-3 py-1 text-xs font-medium text-text-secondary">
                  {details.runtime}
                </span>
              )}
            </div>

            <h1 className="font-display text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
              {details.title}
            </h1>

            {details.genres.length > 0 && (
              <div className="mt-4 flex flex-wrap gap-2">
                {details.genres.map((genre) => (
                  <span
                    key={genre}
                    className="rounded-lg border border-border bg-bg-secondary/70 px-2.5 py-1 text-xs font-medium text-text-secondary"
                  >
                    {genre}
                  </span>
                ))}
              </div>
            )}

            <div className="mt-5 text-sm leading-relaxed text-text-secondary sm:text-base">
              {isLoadingDetails ? (
                <span className="inline-flex items-center gap-2 text-text-secondary">
                  <Loader2 className="h-4 w-4 animate-spin" />
                  Fetching title details...
                </span>
              ) : details.overview ? (
                <p>{details.overview}</p>
              ) : (
                <p>
                  Watch this {details.typeLabel.toLowerCase()} in HD with multi-server streaming,
                  subtitles, Chromecast support, and offline downloads on the SumanMovies Android app.
                </p>
              )}
            </div>

            <div className="mt-8 flex flex-col gap-3 sm:flex-row sm:flex-wrap">
              <button
                type="button"
                onClick={handleOpenInApp}
                className="inline-flex items-center justify-center gap-2 rounded-xl bg-white px-6 py-3.5 text-sm font-semibold text-black transition-transform hover:scale-[1.01] active:scale-[0.99]"
              >
                <Play className="h-4 w-4 fill-black" />
                Open in SumanMovies App
              </button>

              <a
                href={latestApk.downloadUrl}
                className="inline-flex items-center justify-center gap-2 rounded-xl border border-border bg-bg-secondary px-6 py-3.5 text-sm font-semibold text-text-primary transition-colors hover:bg-bg-secondary/80"
              >
                {isLoadingApk ? (
                  <Loader2 className="h-4 w-4 animate-spin" />
                ) : (
                  <Download className="h-4 w-4" />
                )}
                <span>
                  Download APK ({latestApk.version}
                  {latestApk.sizeLabel ? ` · ${latestApk.sizeLabel}` : ""})
                </span>
              </a>

              <button
                type="button"
                onClick={handleCopyShareLink}
                className="inline-flex items-center justify-center gap-2 rounded-xl border border-border bg-transparent px-4 py-3.5 text-sm font-medium text-text-secondary transition-colors hover:text-text-primary"
              >
                <Share2 className="h-4 w-4" />
                {copied ? "Copied!" : "Copy Link"}
              </button>
            </div>

            <div className="mt-6 flex flex-wrap items-center gap-4 rounded-xl border border-border bg-bg-secondary/50 p-4 text-xs text-text-secondary">
              <div className="flex items-center gap-2">
                <Smartphone className="h-4 w-4 text-text-primary" />
                <span>
                  Have the app installed? It opens automatically on Android.
                </span>
              </div>
              <a
                href={latestApk.releaseUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1 font-medium text-text-primary underline-offset-4 hover:underline"
              >
                Release Notes
                <ExternalLink className="h-3.5 w-3.5" />
              </a>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
