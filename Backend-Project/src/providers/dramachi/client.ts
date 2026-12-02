import { CatalogItem, MediaDetails, ReleaseStream, SubtitleOption } from "../../types";

const DEFAULT_BASE_URL = "https://api.nodeobjects.com/";
const IMAGE_CDN_BASE = "https://static.nodeobjects.com/thumbnail/";

function parseSeasonNumber(raw: string): number | null {
  const m1 = raw.match(/(?:season|s)\s*0*(\d+)/i);
  if (m1) return parseInt(m1[1], 10);
  const m2 = raw.match(/^\s*0*(\d+)\s*$/);
  if (m2) return parseInt(m2[1], 10);
  return null;
}

function parseEpisodeFromTitle(title: string): { season: number | null; episode: number | null } {
  const seMatch = title.match(/S0*(\d+)\s*E0*(\d+)(?!\d)/i);
  if (seMatch) {
    return {
      season: parseInt(seMatch[1], 10),
      episode: parseInt(seMatch[2], 10),
    };
  }
  const epMatch = title.match(/(?<![a-zA-Z])E(?:pisode|p)?\.?\s*0*(\d+)(?!\d)/i);
  if (epMatch) {
    return { season: null, episode: parseInt(epMatch[1], 10) };
  }
  const cleaned = title
    .replace(/(?<![a-zA-Z0-9])(?:2160|1080|720|540|480|360)p(?![a-zA-Z])/gi, "")
    .replace(/(?<![a-zA-Z0-9])4k(?![a-zA-Z])/gi, "")
    .replace(/(?<![0-9])(?:19|20)\d{2}(?![0-9])/g, "")
    .trim();
  const numMatch = cleaned.match(/(?<![a-zA-Z0-9])0*(\d{1,3})\s*$/);
  if (numMatch) {
    return { season: null, episode: parseInt(numMatch[1], 10) };
  }
  return { season: null, episode: null };
}

function cleanDisplayFilename(raw: string): string {
  const trimmed = raw.trim();
  const lastDot = trimmed.lastIndexOf(".");
  const ext = lastDot > 0 ? trimmed.slice(lastDot) : "";
  const stem = lastDot > 0 ? trimmed.slice(0, lastDot) : trimmed;
  const cleanedStem = stem
    .replace(/(?:[._\-\s]+)?kimoitv(?:\.com)?/gi, "")
    .replace(/[._\-\s]+$/g, "");
  return (cleanedStem || stem) + ext;
}

function parseSizeToBytes(rawSize?: string): number | undefined {
  if (!rawSize) return undefined;
  const match = rawSize.match(/([\d.]+)\s*(GB|MB|KB|B)/i);
  if (!match) return undefined;
  const val = parseFloat(match[1]);
  if (Number.isNaN(val) || val <= 0) return undefined;
  const unit = match[2].toUpperCase();
  if (unit === "GB") return Math.round(val * 1024 * 1024 * 1024);
  if (unit === "MB") return Math.round(val * 1024 * 1024);
  if (unit === "KB") return Math.round(val * 1024);
  return Math.round(val);
}

export class DramachiClient {
  private baseUrl: string;

  constructor(baseUrl = DEFAULT_BASE_URL) {
    this.baseUrl = baseUrl.endsWith("/") ? baseUrl : `${baseUrl}/`;
  }

  public async search(query: string, page = 1): Promise<CatalogItem[]> {
    const trimmed = query.trim();
    if (!trimmed) return [];

    const url = `${this.baseUrl}?interface=search&q=${encodeURIComponent(trimmed)}&filter=all&page=${Math.max(1, page)}`;
    const resp = await fetch(url);
    if (!resp.ok) return [];

    const json: any = await resp.json();
    const items = json?.data || [];
    if (!Array.isArray(items)) return [];

    return items.map((item: any) => {
      const content = String(item?.content || "").toLowerCase();
      const isMovie = content === "movie" || content === "movies";
      const thumb = item?.thumb || item?.poster || "";
      const posterUrl = thumb.startsWith("http") ? thumb : thumb ? `${IMAGE_CDN_BASE}${thumb.replace(/^\//, "")}` : undefined;

      return {
        id: String(item?.id || ""),
        provider: "dramachi",
        title: item?.title || "Unknown",
        mediaType: isMovie ? "movie" : "series",
        year: item?.year ? String(item.year) : undefined,
        posterUrl,
      };
    });
  }

  public async getDetails(titleId: string): Promise<MediaDetails> {
    const url = `${this.baseUrl}?interface=title_v2&id=${encodeURIComponent(titleId)}`;
    const resp = await fetch(url);
    if (!resp.ok) {
      throw new Error(`Dramachi details failed: ${resp.status}`);
    }

    const data: any = await resp.json();
    const album = Array.isArray(data?.album) ? data.album[0] : (data?.album || data);
    const title = album?.title || "Unknown";

    const content = String(album?.content || "").toLowerCase();
    const isMovie = content === "movie" || content === "movies";

    const thumb = album?.thumb || album?.poster || "";
    const posterUrl = thumb.startsWith("http") ? thumb : thumb ? `${IMAGE_CDN_BASE}${thumb.replace(/^\//, "")}` : undefined;

    const seasons: { seasonNumber: number; episodeCount: number }[] = [];
    const seasonsMap = data?.seasons;
    if (seasonsMap && typeof seasonsMap === "object") {
      let fallbackIdx = 1;
      for (const [key, val] of Object.entries(seasonsMap)) {
        const sObj = val as any;
        const parsedSeason =
          parseSeasonNumber(key) ??
          parseSeasonNumber(String(sObj?.season_name || ""));
        const episodes = sObj?.episodes;
        const count = Array.isArray(episodes) ? episodes.length : 1;
        seasons.push({
          seasonNumber: parsedSeason ?? fallbackIdx++,
          episodeCount: count,
        });
      }
      seasons.sort((a, b) => a.seasonNumber - b.seasonNumber);
    }

    const rawGenres = album?.genre || album?.genres;
    const genres: string[] = Array.isArray(rawGenres)
      ? rawGenres.map((g: any) => String(g))
      : typeof rawGenres === "string"
      ? rawGenres.split(",").map((s) => s.trim())
      : [];

    return {
      id: titleId,
      provider: "dramachi",
      title,
      mediaType: isMovie ? "movie" : "series",
      year: album?.year ? String(album.year) : undefined,
      description: album?.storyline || undefined,
      posterUrl,
      genres,
      seasons,
      director: album?.director || undefined,
    };
  }

  private async fetchFileStream(
    fid: string,
    disk: string
  ): Promise<{ url: string; filename: string; ext: string; size?: string }> {
    const url = `${this.baseUrl}?interface=getFile&fid=${encodeURIComponent(fid)}&findex=${encodeURIComponent(disk)}`;
    const resp = await fetch(url);
    if (!resp.ok) {
      throw new Error(`Dramachi getFile failed: ${resp.status}`);
    }

    const data: any = await resp.json();
    const hostInfo = data?.hostInfo || data?.host_info;
    const fileInfo = data?.fileInfo?.[0] || data?.file_info?.[0];

    if (!hostInfo?.host || !fileInfo?.url) {
      throw new Error("Missing host_info or file_info in Dramachi response");
    }

    const host = String(hostInfo.host).replace(/\/+$/, "");
    const filePath = String(fileInfo.url).replace(/^\/+/, "");
    const streamUrl = host.startsWith("http") ? `${host}/cdn/${filePath}` : `https://${host}/cdn/${filePath}`;
    const filename = String(fileInfo?.filename || fileInfo?.f_title || `${fid}.mkv`);
    const ext = String(fileInfo?.ext || filename.split(".").pop() || "mkv").toUpperCase();
    const size = fileInfo?.size ? String(fileInfo.size) : undefined;

    return { url: streamUrl, filename, ext, size };
  }

  private selectSeasonVersions(
    seasonsMap: Record<string, any> | undefined,
    requestedSeason: number
  ): { rip: string; audioLang?: string }[] {
    if (!seasonsMap || typeof seasonsMap !== "object") {
      return requestedSeason <= 1 ? [{ rip: "hd Rip" }] : [];
    }

    const entries = Object.entries(seasonsMap).map(([key, val]) => {
      const sObj = val as any;
      const num = parseSeasonNumber(key) ?? parseSeasonNumber(String(sObj?.season_name || ""));
      return { key, val: sObj, num };
    });

    if (entries.length === 0) {
      return requestedSeason <= 1 ? [{ rip: "hd Rip" }] : [];
    }

    let selected: { key: string; val: any; num: number | null } | undefined;
    if (requestedSeason <= 0) {
      selected = entries.find((e) => e.key.toLowerCase() === "hd rip") || entries[0];
    } else {
      const numericEntries = entries.filter((e) => e.num !== null);
      if (numericEntries.length > 0) {
        selected = numericEntries.find((e) => e.num === requestedSeason);
      } else if (requestedSeason === 1) {
        selected = entries[0];
      }
    }

    if (!selected) return [];

    const versions = Array.isArray(selected.val?.versions) ? selected.val.versions : [];
    if (versions.length === 0) {
      return [{ rip: selected.key }];
    }

    const hasMultiple = versions.length > 1;
    const out: { rip: string; audioLang?: string }[] = [];
    for (const v of versions) {
      const rip = String(v?.rip || selected.key).trim();
      const vName = String(v?.version_name || "").trim();
      if (rip && !out.some((item) => item.rip.toLowerCase() === rip.toLowerCase())) {
        out.push({
          rip,
          audioLang: hasMultiple && vName ? vName : undefined,
        });
      }
    }
    return out.slice(0, 3);
  }

  public async episodeStreams(
    id: string,
    season = 1,
    episode = 1
  ): Promise<{ streams: ReleaseStream[]; subtitles: SubtitleOption[] }> {
    const titleUrl = `${this.baseUrl}?interface=title_v2&id=${encodeURIComponent(id)}`;
    const titleResp = await fetch(titleUrl);
    if (!titleResp.ok) return { streams: [], subtitles: [] };

    const rawTitleData: any = await titleResp.json().catch(() => null);
    if (!rawTitleData) return { streams: [], subtitles: [] };

    const album = Array.isArray(rawTitleData?.album) ? rawTitleData.album[0] : (rawTitleData?.album || rawTitleData);
    const content = String(album?.content || "").toLowerCase();
    const category = String(album?.category || "").toLowerCase();
    const seasonsMap = rawTitleData?.seasons;
    const seasonKeys = seasonsMap && typeof seasonsMap === "object" ? Object.keys(seasonsMap) : [];
    const hasNumericSeasons = seasonKeys.some((k) => parseSeasonNumber(k) !== null);
    const isMovie =
      season <= 0 ||
      ((content === "movie" || content === "movies") && !category.includes("series") && !hasNumericSeasons);

    const seasonVersions = this.selectSeasonVersions(seasonsMap, isMovie ? 0 : season);
    if (seasonVersions.length === 0) {
      return { streams: [], subtitles: [] };
    }

    const matchedItems: { ep: any; audioLang?: string }[] = [];
    await Promise.all(
      seasonVersions.map(async ({ rip, audioLang }) => {
        const eplistUrl = `${this.baseUrl}?interface=eplist&season=${encodeURIComponent(rip)}&id=${encodeURIComponent(id)}`;
        const resp = await fetch(eplistUrl);
        if (!resp.ok) return;

        const data: any = await resp.json().catch(() => null);
        const episodeList = data?.episode_list || [];
        if (!Array.isArray(episodeList) || episodeList.length === 0) return;

        let targets: any[];
        if (isMovie) {
          targets = episodeList;
        } else {
          const parsed = episodeList.map((ep: any) => ({
            ep,
            ...parseEpisodeFromTitle(String(ep?.f_title || "")),
          }));
          const hasAnyParsed = parsed.some((p) => p.episode !== null);
          if (hasAnyParsed) {
            targets = parsed
              .filter((p) => p.episode === episode && (p.season === null || p.season === season))
              .map((p) => p.ep);
          } else {
            const ordered = [...episodeList].reverse();
            const idx = episode - 1;
            targets = idx >= 0 && idx < ordered.length ? [ordered[idx]] : [];
          }
        }

        for (const ep of targets) {
          if (ep?.fid && ep?.disk) {
            matchedItems.push({ ep, audioLang });
          }
        }
      })
    );

    if (matchedItems.length === 0) {
      return { streams: [], subtitles: [] };
    }

    const streams: ReleaseStream[] = [];
    await Promise.all(
      matchedItems.map(async ({ ep, audioLang }) => {
        try {
          const fileStream = await this.fetchFileStream(String(ep.fid), String(ep.disk));
          const quality = ep?.quality ? String(ep.quality) : "720p";
          const cleanName = cleanDisplayFilename(fileStream.filename);
          const format: "MP4" | "MKV" = fileStream.ext === "MP4" ? "MP4" : "MKV";
          streams.push({
            quality,
            format,
            url: fileStream.url,
            headers: {},
            sizeBytes: parseSizeToBytes(fileStream.size || ep?.size),
            directFile: true,
            label: cleanName,
            audioLangs: audioLang,
          });
        } catch {}
      })
    );

    return { streams, subtitles: [] };
  }
}
