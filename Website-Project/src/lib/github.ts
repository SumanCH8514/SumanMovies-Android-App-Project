import type { ReleaseFeedResult } from "@/types";
import { siteConfig } from "@/config/site";
import {
  buildGitHubHeaders,
  getLatestStableRelease,
  parseRawReleases,
} from "@/lib/releases";

export async function fetchGitHubReleases(): Promise<ReleaseFeedResult> {
  const endpoint = `https://api.github.com/repos/${siteConfig.githubUsername}/${siteConfig.githubRepoName}/releases?per_page=20`;
  const fetchedAt = new Date().toISOString();

  try {
    const response = await fetch(endpoint, {
      headers: buildGitHubHeaders(),
      next: {
        revalidate: Math.max(300, Math.min(3600, siteConfig.releaseCacheSeconds || 1800)),
      },
    });

    if (response.status === 404) {
      return {
        status: "no_releases",
        latestStable: null,
        releases: [],
        fetchedAt,
      };
    }

    if (!response.ok) {
      return {
        status: "unavailable",
        latestStable: null,
        releases: [],
        fetchedAt,
        errorMessage: `GitHub API returned status ${response.status}`,
      };
    }

    const json = await response.json();
    const releases = parseRawReleases(json);
    const latestStable = getLatestStableRelease(releases);

    if (releases.length === 0 || !latestStable) {
      return {
        status: "no_releases",
        latestStable: null,
        releases,
        fetchedAt,
      };
    }

    return {
      status: "available",
      latestStable,
      releases,
      fetchedAt,
    };
  } catch (error) {
    return {
      status: "unavailable",
      latestStable: null,
      releases: [],
      fetchedAt,
      errorMessage: error instanceof Error ? error.message : "Failed to contact GitHub Releases",
    };
  }
}
