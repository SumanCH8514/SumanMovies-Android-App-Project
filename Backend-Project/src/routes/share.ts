import { Hono } from "hono";

export const shareRouter = new Hono();

const BRAND_NAME = "SumanMovies";
const BRAND_ICON =
  "https://cdn.photos.sumanonline.com/R29vZ2xl/AVvXsEjOBsZegZgVmfO_IywlUkERPXNlTllsNJUY3YiOACh7O8_5mMkJ6a98DdwvROninbaPBP6P-S0IZKBt_B8f5L8ITG85me3nvVEj4nAiz84QWnFGo-1sgwodJM3W-3ssn7szcItCHV6f7CMXxPtuWbkT3wMK1fQsiNrv60chhOu8HZNgu2AyHxYRSp6LBCk/s400/SumanMovies%20Cinematic%20App%20Icon.png";
const GITHUB_RELEASE_API =
  "https://api.github.com/repos/SumanCH8514/SumanMovies-Android-App-Project/releases/latest";
const GITHUB_RELEASES_FALLBACK =
  "https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases/latest";
const TMDB_PROXY_BASE = "https://proxy.tmdb.sumanonline.com";
const TMDB_IMAGE_BASE = "https://image.tmdb.org/t/p";
const ANILIST_API = "https://graphql.anilist.co";
const PUBLIC_SITE_URL = "https://sumanmoviesapp.sumanonline.com";

interface ResolvedShareData {
  title: string;
  overview: string;
  posterUrl: string | null;
  backdropUrl: string | null;
  year: string | null;
  rating: string | null;
  genres: string[];
  runtime: string | null;
  typeLabel: string;
  ogType: string;
}

interface LatestApkMeta {
  version: string;
  downloadUrl: string;
  releaseUrl: string;
  sizeLabel: string | null;
}

function escapeHtml(value: string): string {
  return value
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function stripTags(value: string): string {
  return value.replace(/<[^>]+>/g, "").replace(/\s+/g, " ").trim();
}

function truncateText(value: string, maxLength: number): string {
  if (value.length <= maxLength) return value;
  return `${value.slice(0, maxLength - 1).trimEnd()}…`;
}

function safeHttpUrl(raw?: string | null): string | null {
  if (!raw) return null;
  const trimmed = raw.trim();
  if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
    return trimmed;
  }
  return null;
}

function formatBytes(bytes?: number): string | null {
  if (!bytes || bytes <= 0) return null;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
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

async function resolveLatestApk(): Promise<LatestApkMeta> {
  const fallback: LatestApkMeta = {
    version: "Latest",
    downloadUrl: GITHUB_RELEASES_FALLBACK,
    releaseUrl: GITHUB_RELEASES_FALLBACK,
    sizeLabel: null,
  };
  try {
    const res = await fetch(GITHUB_RELEASE_API, {
      headers: {
        Accept: "application/vnd.github+json",
        "User-Agent": "SumanMovies-Share-Worker/1.0",
      },
    });
    if (!res.ok) return fallback;
    const data = (await res.json()) as {
      tag_name?: string;
      html_url?: string;
      assets?: Array<{ name?: string; browser_download_url?: string; size?: number }>;
    };
    const assets = data.assets ?? [];
    const preferred =
      assets.find((a) => a.name && /release.*\.apk$/i.test(a.name) && !/unsigned/i.test(a.name)) ??
      assets.find((a) => a.name && /\.apk$/i.test(a.name) && !/tv/i.test(a.name)) ??
      assets.find((a) => a.name && /\.apk$/i.test(a.name));
    return {
      version: data.tag_name ?? "Latest",
      downloadUrl: preferred?.browser_download_url ?? data.html_url ?? GITHUB_RELEASES_FALLBACK,
      releaseUrl: data.html_url ?? GITHUB_RELEASES_FALLBACK,
      sizeLabel: formatBytes(preferred?.size),
    };
  } catch {
    return fallback;
  }
}

async function resolveMediaDetails(
  normalizedType: string,
  rawId: string,
  fallbackTitle: string,
  fallbackPoster: string | null,
  fallbackYear: string | null
): Promise<ResolvedShareData> {
  const typeLabel =
    normalizedType === "anime" ? "Anime" : normalizedType === "series" ? "Series" : "Movie";
  const ogType = normalizedType === "movie" ? "video.movie" : "video.tv_show";
  const defaultOverview = `Watch this ${typeLabel.toLowerCase()} in HD with multi-server streaming, subtitles, Chromecast support, and offline downloads on ${BRAND_NAME}.`;

  const fallback: ResolvedShareData = {
    title: fallbackTitle || `Watch on ${BRAND_NAME}`,
    overview: defaultOverview,
    posterUrl: fallbackPoster,
    backdropUrl: null,
    year: fallbackYear,
    rating: null,
    genres: [],
    runtime: null,
    typeLabel,
    ogType,
  };

  if (!rawId) return fallback;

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
          if (media) {
            return {
              title:
                media.title?.english ||
                media.title?.romaji ||
                media.title?.native ||
                fallback.title,
              overview: media.description ? stripTags(media.description) : defaultOverview,
              posterUrl: media.coverImage?.extraLarge || media.coverImage?.large || fallbackPoster,
              backdropUrl: media.bannerImage || media.coverImage?.extraLarge || null,
              year:
                String(media.seasonYear || media.startDate?.year || fallbackYear || "") || null,
              rating: media.averageScore ? (media.averageScore / 10).toFixed(1) : null,
              genres: (media.genres ?? []).slice(0, 4),
              runtime: media.episodes ? `${media.episodes} Episodes` : null,
              typeLabel: "Anime",
              ogType: "video.tv_show",
            };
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
        const dateStr = data.release_date || data.first_air_date || "";
        const yearStr = dateStr ? dateStr.slice(0, 4) : fallbackYear;
        const runtimeStr =
          endpoint === "movie" && data.runtime
            ? `${Math.floor(data.runtime / 60)}h ${data.runtime % 60}m`
            : endpoint === "tv" && data.number_of_seasons
              ? `${data.number_of_seasons} Season${data.number_of_seasons > 1 ? "s" : ""}`
              : null;
        return {
          title: data.title || data.name || fallback.title,
          overview: data.overview?.trim() || defaultOverview,
          posterUrl: data.poster_path ? `${TMDB_IMAGE_BASE}/w500${data.poster_path}` : fallbackPoster,
          backdropUrl: data.backdrop_path ? `${TMDB_IMAGE_BASE}/w1280${data.backdrop_path}` : null,
          year: yearStr || null,
          rating: data.vote_average && data.vote_average > 0 ? data.vote_average.toFixed(1) : null,
          genres: (data.genres ?? []).map((g) => g.name ?? "").filter(Boolean).slice(0, 4),
          runtime: runtimeStr,
          typeLabel,
          ogType,
        };
      }
    }
  } catch {
  }

  return fallback;
}

function renderShareHtml(
  details: ResolvedShareData,
  apk: LatestApkMeta,
  canonicalUrl: string,
  deepLinkUri: string,
  intentUri: string
): string {
  const ogTitleText = `${details.title}${details.year ? ` (${details.year})` : ""} · ${BRAND_NAME}`;
  const ogDescriptionText = truncateText(
    `${details.typeLabel}${details.rating ? ` · ★ ${details.rating}` : ""}${details.runtime ? ` · ${details.runtime}` : ""} — ${details.overview}`,
    220
  );
  const ogImageUrl = details.backdropUrl || details.posterUrl || BRAND_ICON;

  const t = escapeHtml(ogTitleText);
  const d = escapeHtml(ogDescriptionText);
  const img = escapeHtml(ogImageUrl);
  const canon = escapeHtml(canonicalUrl);
  const titleSafe = escapeHtml(details.title);
  const overviewSafe = escapeHtml(details.overview);
  const typeSafe = escapeHtml(details.typeLabel);
  const yearSafe = details.year ? escapeHtml(details.year) : "";
  const ratingSafe = details.rating ? escapeHtml(details.rating) : "";
  const runtimeSafe = details.runtime ? escapeHtml(details.runtime) : "";
  const posterSafe = details.posterUrl ? escapeHtml(details.posterUrl) : "";
  const backdropSafe = details.backdropUrl ? escapeHtml(details.backdropUrl) : "";
  const dlUrlSafe = escapeHtml(apk.downloadUrl);
  const relUrlSafe = escapeHtml(apk.releaseUrl);
  const apkLabelSafe = escapeHtml(
    `Download APK (${apk.version}${apk.sizeLabel ? ` · ${apk.sizeLabel}` : ""})`
  );
  const deepJson = JSON.stringify(deepLinkUri);
  const intentJson = JSON.stringify(intentUri);

  const genreBadges = details.genres
    .map((g) => `<span class="genre">${escapeHtml(g)}</span>`)
    .join("");

  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>${t}</title>
  <meta name="description" content="${d}" />
  <meta name="theme-color" content="#09090b" />
  <link rel="canonical" href="${canon}" />
  <meta property="og:site_name" content="${BRAND_NAME}" />
  <meta property="og:type" content="${escapeHtml(details.ogType)}" />
  <meta property="og:url" content="${canon}" />
  <meta property="og:title" content="${t}" />
  <meta property="og:description" content="${d}" />
  <meta property="og:image" content="${img}" />
  <meta property="og:image:alt" content="${titleSafe}" />
  <meta name="twitter:card" content="summary_large_image" />
  <meta name="twitter:title" content="${t}" />
  <meta name="twitter:description" content="${d}" />
  <meta name="twitter:image" content="${img}" />
  <style>
    *{box-sizing:border-box;margin:0;padding:0}
    body{min-height:100vh;background:#09090b;color:#f4f4f5;font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,Inter,sans-serif;overflow-x:hidden}
    .bg{position:fixed;inset:0;z-index:0;overflow:hidden;pointer-events:none}
    .bg img{width:100%;height:100%;object-fit:cover;opacity:.22;filter:blur(28px);transform:scale(1.08)}
    .bg::after{content:"";position:absolute;inset:0;background:linear-gradient(180deg,rgba(9,9,11,.55),rgba(9,9,11,.9) 65%,#09090b)}
    .wrap{position:relative;z-index:1;max-width:960px;margin:0 auto;padding:28px 20px 56px}
    .brand{display:inline-flex;align-items:center;gap:10px;text-decoration:none;color:#f4f4f5;font-weight:700;font-size:15px;margin-bottom:28px}
    .brand img{width:30px;height:30px;border-radius:8px}
    .card{display:grid;grid-template-columns:250px 1fr;gap:32px;align-items:center}
    .poster{width:100%;aspect-ratio:2/3;border-radius:16px;overflow:hidden;border:1px solid rgba(255,255,255,.12);background:#18181b;box-shadow:0 24px 60px rgba(0,0,0,.6)}
    .poster img{width:100%;height:100%;object-fit:cover;display:block}
    .poster-fallback{width:100%;height:100%;display:flex;align-items:center;justify-content:center;color:#a1a1aa;font-size:13px;letter-spacing:.08em;text-transform:uppercase}
    .badges{display:flex;flex-wrap:wrap;gap:8px;margin-bottom:14px}
    .badge{font-size:12px;font-weight:600;padding:5px 11px;border-radius:999px;border:1px solid rgba(255,255,255,.14);background:rgba(24,24,27,.85);color:#e4e4e7}
    .badge.rating{border-color:rgba(245,158,11,.35);background:rgba(245,158,11,.14);color:#fbbf24}
    h1{font-size:clamp(26px,4vw,40px);line-height:1.12;letter-spacing:-.02em;font-weight:800;margin-bottom:14px}
    .genres{display:flex;flex-wrap:wrap;gap:8px;margin-bottom:16px}
    .genre{font-size:12px;padding:4px 10px;border-radius:8px;border:1px solid rgba(255,255,255,.1);background:rgba(39,39,42,.65);color:#d4d4d8}
    .desc{font-size:15px;line-height:1.65;color:#a1a1aa;margin-bottom:26px}
    .actions{display:flex;flex-wrap:wrap;gap:12px}
    .btn{display:inline-flex;align-items:center;justify-content:center;gap:8px;padding:13px 22px;border-radius:12px;font-size:14px;font-weight:700;text-decoration:none;cursor:pointer;border:1px solid transparent;transition:transform .12s ease}
    .btn:active{transform:scale(.98)}
    .btn-primary{background:#fff;color:#09090b}
    .btn-secondary{background:rgba(24,24,27,.9);color:#f4f4f5;border-color:rgba(255,255,255,.16)}
    .note{margin-top:22px;padding:12px 14px;border-radius:12px;border:1px solid rgba(255,255,255,.1);background:rgba(24,24,27,.6);font-size:12px;color:#a1a1aa;display:flex;flex-wrap:wrap;justify-content:space-between;gap:10px}
    .note a{color:#f4f4f5;text-underline-offset:3px}
    @media(max-width:720px){.card{grid-template-columns:1fr;text-align:center}.poster{max-width:210px;margin:0 auto}.badges,.genres,.actions{justify-content:center}.note{justify-content:center}}
  </style>
</head>
<body>
  ${backdropSafe ? `<div class="bg"><img src="${backdropSafe}" alt="" /></div>` : ""}
  <main class="wrap">
    <a class="brand" href="${PUBLIC_SITE_URL}">
      <img src="${BRAND_ICON}" alt="${BRAND_NAME}" />
      <span>${BRAND_NAME}</span>
    </a>
    <section class="card">
      <div class="poster">
        ${posterSafe ? `<img src="${posterSafe}" alt="${titleSafe}" />` : `<div class="poster-fallback">${typeSafe}</div>`}
      </div>
      <div>
        <div class="badges">
          <span class="badge">${typeSafe}</span>
          ${yearSafe ? `<span class="badge">${yearSafe}</span>` : ""}
          ${ratingSafe ? `<span class="badge rating">★ ${ratingSafe}</span>` : ""}
          ${runtimeSafe ? `<span class="badge">${runtimeSafe}</span>` : ""}
        </div>
        <h1>${titleSafe}</h1>
        ${genreBadges ? `<div class="genres">${genreBadges}</div>` : ""}
        <p class="desc">${overviewSafe}</p>
        <div class="actions">
          <button id="open-app" class="btn btn-primary" type="button">Open in ${BRAND_NAME} App</button>
          <a class="btn btn-secondary" href="${dlUrlSafe}">${apkLabelSafe}</a>
        </div>
        <div class="note">
          <span>Installed on Android? The app opens automatically.</span>
          <a href="${relUrlSafe}" target="_blank" rel="noopener noreferrer">Release Notes</a>
        </div>
      </div>
    </section>
  </main>
  <script>
    (function(){
      var deep=${deepJson};
      var intent=${intentJson};
      var isAndroid=/Android/i.test(navigator.userAgent||"");
      var btn=document.getElementById("open-app");
      if(btn){btn.addEventListener("click",function(){window.location.href=isAndroid?intent:deep;});}
      if(isAndroid){
        try{
          var k="sm_share_open_"+deep;
          if(sessionStorage.getItem(k)!=="1"){
            sessionStorage.setItem(k,"1");
            setTimeout(function(){window.location.href=deep;},180);
          }
        }catch(e){}
      }
    })();
  </script>
</body>
</html>`;
}

async function handleShareRequest(c: any, pathType?: string, pathId?: string) {
  const rawType = (c.req.query("type") || pathType || "movie").toLowerCase();
  const rawId = (c.req.query("id") || pathId || "").trim();
  const fallbackTitle = (c.req.query("title") || "").trim();
  const fallbackPoster = safeHttpUrl(c.req.query("poster"));
  const fallbackYear = (c.req.query("year") || "").trim() || null;

  const normalizedType =
    rawId.toLowerCase().startsWith("reanime:") || rawType === "anime"
      ? "anime"
      : rawType === "series" || rawType === "tv"
        ? "series"
        : "movie";

  const [details, apk] = await Promise.all([
    resolveMediaDetails(normalizedType, rawId, fallbackTitle, fallbackPoster, fallbackYear),
    resolveLatestApk(),
  ]);

  const currentUrl = new URL(c.req.url);
  const canonicalUrl = `${currentUrl.origin}${currentUrl.pathname}${currentUrl.search}`;
  const deepParams = new URLSearchParams({ type: normalizedType, id: rawId });
  const deepLinkUri = `sumanmovies://share?${deepParams.toString()}`;
  const intentUri = `intent://share?${deepParams.toString()}#Intent;scheme=sumanmovies;package=com.sumanonline.sumanmovies;S.browser_fallback_url=${encodeURIComponent(canonicalUrl)};end`;

  c.header("Cache-Control", "public, max-age=300");
  return c.html(renderShareHtml(details, apk, canonicalUrl, deepLinkUri, intentUri));
}

shareRouter.get("/", async (c) => handleShareRequest(c));
shareRouter.get("/:type/:id", async (c) =>
  handleShareRequest(c, c.req.param("type"), c.req.param("id"))
);
