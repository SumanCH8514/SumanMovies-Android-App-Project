const rawSiteUrl = process.env.NEXT_PUBLIC_SITE_URL || "https://sumanmoviesapp.sumanonline.com";
const normalizedSiteUrl = rawSiteUrl.endsWith("/") ? rawSiteUrl.slice(0, -1) : rawSiteUrl;

const githubOwner = process.env.GITHUB_OWNER || "SumanCH8514";
const githubRepo = process.env.GITHUB_REPO || "SumanMovies-Android-App-Project";

export const siteConfig = {
  name: "SumanMovies",
  brand: "SumanOnline.Com",
  brandTagline: "a SumanOnline Project",
  brandUrl: "https://sumanonline.com/",
  developer: "Suman Chakrabortty",
  githubUsername: githubOwner,
  githubRepoName: githubRepo,
  githubRepoUrl: `https://github.com/${githubOwner}/${githubRepo}`,
  githubReleasesUrl: `https://github.com/${githubOwner}/${githubRepo}/releases`,
  githubIssuesUrl: `https://github.com/${githubOwner}/${githubRepo}/issues`,
  siteUrl: normalizedSiteUrl,
  title: "SumanMovies — Free, Ad-Free Android Media App",
  description:
    "Discover SumanMovies, a modern Android media application featuring advanced playback, anime discovery, live TV support, and offline viewing. Explore official features and available Android downloads.",
  releaseCacheSeconds: Number(process.env.RELEASE_CACHE_SECONDS || "1800"),
};
