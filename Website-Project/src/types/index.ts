export type PlatformVariant = "mobile" | "tv" | "universal";

export interface ReleaseAsset {
  id: number;
  name: string;
  size: number;
  downloadCount: number;
  downloadUrl: string;
  contentType: string;
  digest: string | null;
  variant: PlatformVariant;
  isSignedProduction: boolean;
}

export interface AppRelease {
  id: number;
  tagName: string;
  version: string;
  name: string;
  publishedAt: string;
  body: string;
  prerelease: boolean;
  draft: boolean;
  htmlUrl: string;
  assets: ReleaseAsset[];
  mobileAsset: ReleaseAsset | null;
  tvAsset: ReleaseAsset | null;
}

export interface ReleaseFeedResult {
  status: "available" | "no_releases" | "unavailable";
  latestStable: AppRelease | null;
  releases: AppRelease[];
  fetchedAt: string;
  errorMessage?: string;
}

export interface ProductFeature {
  id: string;
  title: string;
  description: string;
  category:
    | "discovery"
    | "player"
    | "downloads"
    | "anime"
    | "personalization"
    | "platform";
  iconName: string;
  qualification?: string;
}

export interface ScreenshotEntry {
  id: string;
  title: string;
  category: string;
  platform: "mobile" | "tv";
  description: string;
  alt: string;
  imageSrc: string | null;
  aspectRatio: "portrait" | "landscape";
  isPlaceholder: boolean;
}

export interface FaqItem {
  id: string;
  category: "General" | "Playback & Features" | "Downloads & Offline" | "Installation & Updates";
  question: string;
  answer: string;
}

export interface ChangelogEntry {
  version: string;
  date: string;
  summary: string;
  added: string[];
  changed: string[];
  fixed: string[];
}
