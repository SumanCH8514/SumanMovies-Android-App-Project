import { z } from "zod";
import type { PlatformVariant } from "@/types";

export const GitHubAssetSchema = z.object({
  id: z.number(),
  name: z.string(),
  size: z.number().nonnegative(),
  download_count: z.number().nonnegative().default(0),
  browser_download_url: z.string().url(),
  content_type: z.string().default("application/vnd.android.package-archive"),
  digest: z.string().nullable().optional(),
});

export const GitHubReleaseSchema = z.object({
  id: z.number(),
  tag_name: z.string(),
  name: z.string().nullable().optional(),
  published_at: z.string().nullable().optional(),
  created_at: z.string().optional(),
  body: z.string().nullable().optional(),
  prerelease: z.boolean().default(false),
  draft: z.boolean().default(false),
  html_url: z.string().url(),
  assets: z.array(GitHubAssetSchema).default([]),
});

export const GitHubReleasesArraySchema = z.array(GitHubReleaseSchema);

const TRUSTED_DOWNLOAD_HOSTS = new Set([
  "github.com",
  "objects.githubusercontent.com",
  "release-assets.githubusercontent.com",
  "sumanonline.com",
]);

export function isTrustedDownloadUrl(rawUrl: string): boolean {
  try {
    const parsed = new URL(rawUrl);
    if (parsed.protocol !== "https:") return false;
    return (
      TRUSTED_DOWNLOAD_HOSTS.has(parsed.hostname) ||
      parsed.hostname.endsWith(".githubusercontent.com")
    );
  } catch {
    return false;
  }
}

export function isProductionSignedApk(assetName: string, downloadUrl: string): boolean {
  if (!isTrustedDownloadUrl(downloadUrl)) return false;
  const lower = assetName.toLowerCase().trim();
  if (!lower.endsWith(".apk")) return false;
  const blockedPatterns = [
    "unsigned",
    "debug",
    "test",
    "source",
    ".aab",
    "unaligned",
    "staging",
    "dev-",
  ];
  return !blockedPatterns.some((token) => lower.includes(token));
}

export function isPublicReleaseApk(assetName: string, downloadUrl: string): boolean {
  if (!isTrustedDownloadUrl(downloadUrl)) return false;
  const lower = assetName.toLowerCase().trim();
  if (!lower.endsWith(".apk")) return false;
  if (isProductionSignedApk(assetName, downloadUrl)) return true;
  const blockedPatterns = [
    "debug",
    "test",
    "source",
    ".aab",
    "unaligned",
    "staging",
    "dev-",
  ];
  if (blockedPatterns.some((token) => lower.includes(token))) return false;
  return lower.includes("release-unsigned");
}

export function detectPlatformVariant(assetName: string): PlatformVariant {
  const lower = assetName.toLowerCase();
  if (lower.includes("universal")) return "universal";
  if (lower.includes("-tv-") || lower.includes("_tv_") || lower.includes("android-tv") || lower.includes("leanback")) {
    return "tv";
  }
  return "mobile";
}
