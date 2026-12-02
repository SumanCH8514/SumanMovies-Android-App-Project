import type { AppRelease, ReleaseAsset } from "@/types";
import { siteConfig } from "@/config/site";
import {
  GitHubReleasesArraySchema,
  detectPlatformVariant,
  isProductionSignedApk,
  isPublicReleaseApk,
} from "@/lib/validation";
import type { z } from "zod";
import type { GitHubReleaseSchema } from "@/lib/validation";

type RawRelease = z.infer<typeof GitHubReleaseSchema>;

export function normalizeRelease(raw: RawRelease): AppRelease {
  const normalizedAssets: ReleaseAsset[] = raw.assets
    .filter((asset) => isPublicReleaseApk(asset.name, asset.browser_download_url))
    .map((asset) => ({
      id: asset.id,
      name: asset.name,
      size: asset.size,
      downloadCount: asset.download_count,
      downloadUrl: asset.browser_download_url,
      contentType: asset.content_type,
      digest: asset.digest ?? null,
      variant: detectPlatformVariant(asset.name),
      isSignedProduction: isProductionSignedApk(asset.name, asset.browser_download_url),
    }))
    .sort((a, b) => Number(b.isSignedProduction) - Number(a.isSignedProduction));

  const mobileAsset =
    normalizedAssets.find((a) => a.variant === "mobile") ??
    normalizedAssets.find((a) => a.variant === "universal") ??
    null;

  const tvAsset =
    normalizedAssets.find((a) => a.variant === "tv") ??
    normalizedAssets.find((a) => a.variant === "universal") ??
    null;

  const version = raw.tag_name.replace(/^v/i, "").trim();

  return {
    id: raw.id,
    tagName: raw.tag_name,
    version,
    name: raw.name?.trim() || `SumanMovies ${raw.tag_name}`,
    publishedAt: raw.published_at || raw.created_at || "",
    body: raw.body?.trim() || "",
    prerelease: raw.prerelease,
    draft: raw.draft,
    htmlUrl: raw.html_url,
    assets: normalizedAssets,
    mobileAsset,
    tvAsset,
  };
}

export function formatBytes(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return "0 B";
  const units = ["B", "KB", "MB", "GB"];
  let value = bytes;
  let unitIndex = 0;
  while (value >= 1024 && unitIndex < units.length - 1) {
    value /= 1024;
    unitIndex += 1;
  }
  return `${value >= 10 ? value.toFixed(1) : value.toFixed(2)} ${units[unitIndex]}`;
}

export function formatReleaseDate(isoString: string): string {
  if (!isoString) return "Unavailable";
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) return "Unavailable";
  return new Intl.DateTimeFormat("en-US", {
    year: "numeric",
    month: "short",
    day: "numeric",
  }).format(date);
}

export function parseRawReleases(payload: unknown): AppRelease[] {
  const parsed = GitHubReleasesArraySchema.safeParse(payload);
  if (!parsed.success) return [];
  return parsed.data
    .filter((rel) => !rel.draft)
    .map(normalizeRelease)
    .sort((a, b) => {
      const timeA = a.publishedAt ? new Date(a.publishedAt).getTime() : 0;
      const timeB = b.publishedAt ? new Date(b.publishedAt).getTime() : 0;
      return timeB - timeA;
    });
}

export function getLatestStableRelease(releases: AppRelease[]): AppRelease | null {
  return (
    releases.find((rel) => !rel.draft && !rel.prerelease && rel.assets.length > 0) ?? null
  );
}

export function buildGitHubHeaders(): HeadersInit {
  const headers: Record<string, string> = {
    Accept: "application/vnd.github+json",
    "X-GitHub-Api-Version": "2022-11-28",
    "User-Agent": `${siteConfig.githubRepoName}-Website`,
  };
  const token = process.env.GITHUB_TOKEN?.trim();
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  return headers;
}
