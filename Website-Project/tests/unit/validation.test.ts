import { describe, expect, it } from "vitest";
import {
  detectPlatformVariant,
  isProductionSignedApk,
  isPublicReleaseApk,
  isTrustedDownloadUrl,
} from "@/lib/validation";

describe("APK validation and platform detection", () => {
  it("accepts signed production APKs from trusted GitHub release URLs", () => {
    expect(
      isProductionSignedApk(
        "SumanMovies-v1.2.0-mobile-release.apk",
        "https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases/download/v1.2.0/SumanMovies-v1.2.0-mobile-release.apk"
      )
    ).toBe(true);
  });

  it("allows installable debug APKs for public distribution while excluding unsigned and test builds", () => {
    const base =
      "https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases/download/v1.2.0/";
    expect(isPublicReleaseApk("SumanMovies-v1.2.0-debug.apk", `${base}b.apk`)).toBe(true);
    expect(isPublicReleaseApk("SumanMovies-v1.2.0-mobile-release.apk", `${base}m.apk`)).toBe(
      true
    );
    expect(isPublicReleaseApk("SumanMovies-v1.2.0-release-unsigned.apk", `${base}a.apk`)).toBe(
      false
    );
    expect(isPublicReleaseApk("app-release.aab", `${base}app-release.aab`)).toBe(false);
    expect(isPublicReleaseApk("source-code.zip", `${base}source-code.zip`)).toBe(false);
  });

  it("rejects unsigned, debug, test, and non-APK assets from strict signed check", () => {
    const base =
      "https://github.com/SumanCH8514/SumanMovies-Android-App-Project/releases/download/v1.2.0/";
    expect(isProductionSignedApk("SumanMovies-v1.2.0-release-unsigned.apk", `${base}a.apk`)).toBe(
      false
    );
    expect(isProductionSignedApk("SumanMovies-v1.2.0-debug.apk", `${base}b.apk`)).toBe(false);
    expect(isProductionSignedApk("app-release.aab", `${base}app-release.aab`)).toBe(false);
    expect(isProductionSignedApk("source-code.zip", `${base}source-code.zip`)).toBe(false);
  });

  it("rejects untrusted hosts and non-HTTPS download URLs", () => {
    expect(isTrustedDownloadUrl("http://github.com/test.apk")).toBe(false);
    expect(isTrustedDownloadUrl("https://evil.example.com/app.apk")).toBe(false);
    expect(
      isProductionSignedApk(
        "SumanMovies-v1.2.0-mobile-release.apk",
        "https://untrusted.example.com/SumanMovies-v1.2.0-mobile-release.apk"
      )
    ).toBe(false);
  });

  it("detects mobile, tv, and universal variants accurately", () => {
    expect(detectPlatformVariant("SumanMovies-v1.2.0-mobile-release.apk")).toBe("mobile");
    expect(detectPlatformVariant("SumanMovies-v1.2.0-tv-release.apk")).toBe("tv");
    expect(detectPlatformVariant("SumanMovies-v1.2.0-universal-release.apk")).toBe("universal");
  });
});
