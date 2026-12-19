import type { NextConfig } from "next";

const isDev = process.env.NODE_ENV !== "production";
const isGitHubPages = process.env.GITHUB_PAGES === "true";
const pagesBasePath = isGitHubPages
  ? (process.env.NEXT_PUBLIC_BASE_PATH ?? "").replace(/\/$/, "")
  : "";

const securityHeaders = [
  {
    key: "X-Content-Type-Options",
    value: "nosniff",
  },
  {
    key: "X-Frame-Options",
    value: "DENY",
  },
  {
    key: "Referrer-Policy",
    value: "strict-origin-when-cross-origin",
  },
  {
    key: "Permissions-Policy",
    value: "camera=(), microphone=(), geolocation=(), interest-cohort=()",
  },
  {
    key: "Strict-Transport-Security",
    value: "max-age=63072000; includeSubDomains; preload",
  },
  {
    key: "Content-Security-Policy",
    value: [
      "default-src 'self'",
      isDev ? "script-src 'self' 'unsafe-inline' 'unsafe-eval'" : "script-src 'self' 'unsafe-inline'",
      "style-src 'self' 'unsafe-inline'",
      "img-src 'self' data: https://cdn.photos.sumanonline.com https://avatars.githubusercontent.com https://image.tmdb.org https://s4.anilist.co https:",
      "font-src 'self' data:",
      "connect-src 'self' https://api.github.com https://proxy.tmdb.sumanonline.com https://graphql.anilist.co",
      "frame-ancestors 'none'",
      "base-uri 'self'",
      "form-action 'self'",
    ].join("; "),
  },
];

const nextConfig: NextConfig = {
  ...(isGitHubPages
    ? {
        output: "export",
        ...(pagesBasePath
          ? {
              basePath: pagesBasePath,
              assetPrefix: `${pagesBasePath}/`,
            }
          : {}),
        trailingSlash: true,
      }
    : {}),
  images: {
    ...(isGitHubPages ? { unoptimized: true } : {}),
    formats: ["image/avif", "image/webp"],
    remotePatterns: [
      {
        protocol: "https",
        hostname: "cdn.photos.sumanonline.com",
      },
      {
        protocol: "https",
        hostname: "image.tmdb.org",
      },
      {
        protocol: "https",
        hostname: "s4.anilist.co",
      },
    ],
  },
  ...(!isGitHubPages
    ? {
        async headers() {
          return [
            {
              source: "/(.*)",
              headers: securityHeaders,
            },
          ];
        },
      }
    : {}),
};

export default nextConfig;
