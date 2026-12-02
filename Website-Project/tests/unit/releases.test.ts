import { describe, expect, it } from "vitest";
import { formatBytes, getLatestStableRelease, parseRawReleases } from "@/lib/releases";
import { sanitizeMarkdownLines } from "@/lib/utils";

describe("Release parsing and formatting", () => {
  it("excludes drafts and filters unsigned assets", () => {
    const payload = [
      {
        id: 1,
        tag_name: "v1.2.0",
        name: "Release v1.2.0",
        published_at: "2026-12-02T12:00:00Z",
        body: "## Changes\n- Added feature",
        prerelease: false,
        draft: false,
        html_url: "https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases/tag/v1.2.0",
        assets: [
          {
            id: 10,
            name: "SumanMovies-v1.2.0-release-unsigned.apk",
            size: 15000000,
            download_count: 5,
            browser_download_url:
              "https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases/download/v1.2.0/SumanMovies-v1.2.0-release-unsigned.apk",
          },
          {
            id: 11,
            name: "SumanMovies-v1.2.0-mobile-release.apk",
            size: 16777216,
            download_count: 12,
            browser_download_url:
              "https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases/download/v1.2.0/SumanMovies-v1.2.0-mobile-release.apk",
          },
        ],
      },
      {
        id: 2,
        tag_name: "v1.3.0-draft",
        name: "Draft",
        published_at: "2026-12-03T12:00:00Z",
        prerelease: false,
        draft: true,
        html_url: "https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases/tag/v1.3.0",
        assets: [],
      },
    ];

    const releases = parseRawReleases(payload);
    expect(releases).toHaveLength(1);
    expect(releases[0]?.assets).toHaveLength(2);
    expect(releases[0]?.mobileAsset?.name).toBe("SumanMovies-v1.2.0-mobile-release.apk");
    expect(releases[0]?.mobileAsset?.isSignedProduction).toBe(true);
    expect(releases[0]?.tvAsset).toBeNull();

    const stable = getLatestStableRelease(releases);
    expect(stable?.version).toBe("1.2.0");
  });

  it("formats byte sizes cleanly", () => {
    expect(formatBytes(0)).toBe("0 B");
    expect(formatBytes(1048576)).toBe("1.00 MB");
    expect(formatBytes(16777216)).toBe("16.0 MB");
  });

  it("strips raw HTML tags from release markdown", () => {
    const lines = sanitizeMarkdownLines("## Title\n<script>alert(1)</script>\n- Item 1");
    expect(lines).toEqual(["## Title", "alert(1)", "- Item 1"]);
  });
});
