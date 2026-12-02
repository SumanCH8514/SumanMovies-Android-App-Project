# SumanMovies Official Website

Official promotional, documentation, and signed APK release distribution website for **SumanMovies** (*a SumanOnline Project*).

## Features

- **Authentic Product Showcase**: Features, release info, permissions, and compatibility derived directly from the `Android-Project/` codebase.
- **Light, Dark & System Themes**: Independently crafted light and dark palettes with `next-themes`, `localStorage` persistence, and reduced-motion support.
- **Dynamic GitHub Releases Integration**: Server-side fetching from `SumanCH8514/SumanMovies-Android-App-Project` with Zod validation, 30-minute revalidation caching, and automatic exclusion of drafts, prereleases, unsigned APKs, and debug builds.
- **Android Mobile & TV Download Center**: Dedicated platform cards with accurate manifest compatibility status (`LEANBACK_LAUNCHER` check) and `CHANGELOG.md` fallback when no GitHub binary releases are published.
- **Technical SEO & Security**: Canonical URLs, Open Graph metadata, Schema.org JSON-LD (`SoftwareApplication`, `Organization`, `WebSite`, `BreadcrumbList`, `FAQPage`), `sitemap.xml`, `robots.txt`, `manifest.webmanifest`, and strict HTTP security headers (CSP, HSTS, `X-Frame-Options`).

## Tech Stack

- Next.js App Router (`15.x`) + React (`19.x`) + TypeScript
- Tailwind CSS (`3.4.x`)
- `next-themes`, `lucide-react`, `framer-motion`, `zod`
- ESLint, Prettier, Vitest, Playwright

## Getting Started

```bash
cd Website-Project
cp .env.example .env.local
npm install
npm run dev
```

Open `http://localhost:3000`.

## Environment Variables

| Variable | Required | Default | Purpose |
| --- | --- | --- | --- |
| `NEXT_PUBLIC_SITE_URL` | Yes (prod) | `https://sumanmovies.sumanonline.com` | Canonical URL, sitemap, and Open Graph base |
| `GITHUB_OWNER` | No | `SumanCH8514` | GitHub repository owner |
| `GITHUB_REPO` | No | `SumanMovies-Android-App-Project` | GitHub repository name |
| `GITHUB_TOKEN` | No | `""` | Optional server-only token for higher GitHub API rate limits |
| `RELEASE_CACHE_SECONDS` | No | `1800` | Server-side ISR revalidation interval (300–3600s) |

## Scripts

```bash
npm run lint
npm run typecheck
npm run test
npm run build
npm run test:e2e
```

## Publishing Signed Releases

The website only displays **signed production APKs** published to GitHub Releases. Recommended asset names:

- `SumanMovies-v{version}-mobile-release.apk`
- `SumanMovies-v{version}-tv-release.apk`
- `SumanMovies-v{version}-universal-release.apk`

Assets containing `unsigned`, `debug`, `test`, `source`, or `.aab` are automatically excluded.

## Replacing Screenshot Placeholders

Place device-captured WebP/AVIF/PNG screenshots in `public/screenshots/mobile/` or `public/screenshots/tv/` and update `imageSrc` / `isPlaceholder: false` in `src/config/product.ts`.

## Deployment

Deploy as a standard Next.js server (Node.js, Vercel, or Cloudflare Workers via `@opennextjs/cloudflare`) so server-side GitHub Releases fetching and security headers remain active. Do not use `output: "export"` if live server-side release caching is desired.

## Developer

- **Developer:** Suman Chakrabortty
- **Brand:** SumanOnline.Com (`https://sumanonline.com/`)
- **Repository:** `https://github.com/SumanCH8514/SumanMovies-Android-App-Project`
