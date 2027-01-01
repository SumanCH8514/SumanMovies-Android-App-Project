import type { ChangelogEntry, FaqItem, ProductFeature, ScreenshotEntry } from "@/types";

export const androidAppSpecs = {
  packageName: "com.sumanonline.sumanmovies",
  repositoryVersionName: "1.3.4",
  repositoryVersionCode: 18,
  minSdk: 26,
  minAndroidVersion: "Android 8.0 (API 26)",
  targetSdk: 35,
  targetAndroidVersion: "Android 15 (API 35)",
  compileSdk: 35,
  architectures: ["arm64-v8a", "armeabi-v7a", "x86_64"],
  media3Version: "1.5.0",
  roomSchemaVersion: 7,
  kotlinVersion: "2.0.21",
  composeBom: "2024.11.00",
  tvSupport: {
    isAvailable: true,
    hasLeanbackLauncher: true,
    statusLabel: "Available",
    explanation:
      "Dedicated Android TV & Google TV build (com.sumanonline.sumanmovies.tv) with Leanback launcher, 10-foot overscan-safe UI, D-pad & voice search, and Media3 1.5.0 playback.",
  },
  permissions: [
    {
      name: "INTERNET",
      purpose: "Fetch catalog metadata, resolve streams, sync user preferences, and download media.",
    },
    {
      name: "ACCESS_NETWORK_STATE",
      purpose: "Detect connectivity changes, enforce Wi-Fi-only download rules, and trigger backoff retries.",
    },
    {
      name: "WAKE_LOCK",
      purpose: "Keep the device awake during active video playback and background downloads.",
    },
    {
      name: "POST_NOTIFICATIONS",
      purpose: "Display download progress, pause/resume/cancel controls, and completion notifications.",
    },
    {
      name: "FOREGROUND_SERVICE & FOREGROUND_SERVICE_DATA_SYNC",
      purpose: "Run DownloadForegroundService reliably while downloading HLS segments or direct files.",
    },
    {
      name: "WRITE_EXTERNAL_STORAGE (maxSdkVersion 28)",
      purpose: "Save downloaded media files on Android 8.0–9.0 devices.",
    },
  ],
  externalServices: [
    "Firebase Analytics, Firebase Auth (optional Google Sign-In via Credential Manager), and Cloud Firestore (for syncing watchlist, history, and preferences when signed in)",
    "TMDB metadata proxy & AniList GraphQL API for catalog, artwork, and episode details",
    "TheIntroDB for intro, recap, and credits skip segments",
    "Cloudflare Workers backend proxy & configured streaming providers",
  ],
};

export const trustAttributes = [
  "Free to use",
  "Ad-free interface",
  "Offline viewing",
  "Android 8.0+ compatible",
  "Media3 1.5.0 playback",
];

export const productFeatures: ProductFeature[] = [
  {
    id: "movie-series-discovery",
    title: "Movies & TV Series",
    description:
      "Browse trending titles, curated category rails, season breakdowns, and full episode lists enriched with TMDB metadata.",
    category: "discovery",
    iconName: "Film",
  },
  {
    id: "multi-provider-search",
    title: "Search & Multi-Server Discovery",
    description:
      "Search across supported providers with persistent local search history, server health checks, and automatic fallback.",
    category: "discovery",
    iconName: "Search",
  },
  {
    id: "live-tv-iptv",
    title: "Live TV & IPTV Streaming",
    description:
      "Browse categorized live channels across Entertainment, Movies, Sports, News, and Music with live-window error recovery.",
    category: "discovery",
    iconName: "Radio",
    qualification: "Channel availability depends on upstream IPTV playlists.",
  },
  {
    id: "watch-history-watchlist",
    title: "Tracker, Continue Watching & Playlists",
    description:
      "Room database v7 powers an independent Movie, Series & Anime Tracker (with two-way AniList and Firestore sync), playlists, Continue Watching, and Watchlist.",
    category: "discovery",
    iconName: "Bookmark",
  },
  {
    id: "title-logos-shimmer",
    title: "Title Artwork & Shimmer Loading",
    description:
      "Official movie and series title logos on the Home hero carousel with layout-matched shimmer skeleton loaders while shelves load.",
    category: "discovery",
    iconName: "Layers",
  },
  {
    id: "genre-catalog-browsing",
    title: "Provider Hubs, Continue Watching & Skeletons",
    description:
      "Dedicated browsable catalogs (including VegaMovies9, AllMoviesHub, YoTurkish, and MicroTV) with filters, landscape Continue Watching cards, shimmer skeletons, and deep-link sharing.",
    category: "discovery",
    iconName: "Sparkles",
  },
  {
    id: "media3-exoplayer",
    title: "AndroidX Media3 ExoPlayer",
    description:
      "Hardware-accelerated adaptive HLS and DASH playback powered by Media3 1.5.0 with Jellyfin FFmpeg audio decoder fallback.",
    category: "player",
    iconName: "Play",
  },
  {
    id: "audio-subtitles",
    title: "Multi-Audio, Dialogue Boost & OpenSubtitles",
    description:
      "Search and apply OpenSubtitles tracks mid-playback, boost spoken dialogue clarity with LoudnessEnhancer, and switch FFmpeg-backed multi-audio tracks with live language badges.",
    category: "player",
    iconName: "Subtitles",
  },
  {
    id: "gesture-pip-controls",
    title: "Gestures, Speed & Picture-in-Picture",
    description:
      "Swipe vertically for brightness and volume, double-tap to seek 10s with subtle edge-arc indicators, switch MX-style aspect ratios, adjust speed, or enter PiP.",
    category: "player",
    iconName: "Sliders",
  },
  {
    id: "smart-skip-preview",
    title: "Real-Data Skip & Buffered Seek Bar",
    description:
      "TheIntroDB intro/recap/credits skipping (strictly when real API timestamps exist), buffered-progress seek bars across all players, and scrub preview thumbnails.",
    category: "player",
    iconName: "FastForward",
  },
  {
    id: "chromecast-support",
    title: "Chromecast Pro & Screen-Off Survival",
    description:
      "Cast with a centered device picker, live artwork notification, TV audio/aspect/volume/seek sync, screen-off foreground service, and R2/1080p auto-next.",
    category: "player",
    iconName: "Cast",
  },
  {
    id: "backdrop-neon-loader",
    title: "Adaptive Fullscreen & Smart Loader",
    description:
      "Auto-rotates fullscreen to match portrait or landscape video ratios, keeps portrait controls slidable at the bottom, and shows a minimal spinner during seeks.",
    category: "player",
    iconName: "Maximize2",
  },
  {
    id: "hls-mp4-remux",
    title: "Segmented HLS to MP4 Remuxer",
    description:
      "Concurrently downloads M3U8 TS segments and remuxes them via MediaRemuxer into standard, seekable MP4 files.",
    category: "downloads",
    iconName: "Download",
  },
  {
    id: "foreground-download-controls",
    title: "Background Queue & Telemetry",
    description:
      "Runs in a foreground service with pause, resume, cancel actions, live MB/s throughput, and remaining time estimates.",
    category: "downloads",
    iconName: "Gauge",
  },
  {
    id: "offline-playback-share",
    title: "Media Downloader, Music Player & Offline Library",
    description:
      "Download from YouTube, Instagram, Facebook, X, LinkedIn, Spotify, and WhatsApp Status, auto-tag MP3s with HD art and synced lyrics, and play offline in the built-in Music Player.",
    category: "downloads",
    iconName: "HardDrive",
  },
  {
    id: "anilist-anime-hub",
    title: "SumanAnime, Xanime & AnimeXin Hub",
    description:
      "Dedicated SumanAnime, Xanime, and AnimeXin views with AniList metadata, Dailymotion multi-quality HLS, Seasons vs. Related tabs, and main-player UI parity.",
    category: "anime",
    iconName: "Sparkles",
  },
  {
    id: "inline-anime-player",
    title: "Inline, WebView & Auto-Recovery Player",
    description:
      "Seamless fullscreen rotation, transparent FlixCloud URL refresh with HTTP 429 cooldown, automatic WebView fallback with auto-fading controls, and prequel/sequel progression.",
    category: "anime",
    iconName: "Maximize2",
  },
  {
    id: "anikoto-outlined-subs",
    title: "Donghua Filter & Smart Server Fallback",
    description:
      "Browse Donghua (CN) with preserved filter & scroll state, and auto-recover across Anikoto Dub → Sub → ReAnime (FlixCloud) with crisp black-outlined subtitles.",
    category: "anime",
    iconName: "Subtitles",
  },
  {
    id: "theme-accents",
    title: "Dark, Light & 7 Accent Palettes",
    description:
      "Switch between Dark, Light, or System themes with 7 curated accent palettes and contrast-adaptive status and navigation bars.",
    category: "personalization",
    iconName: "Palette",
  },
  {
    id: "player-caption-presets",
    title: "Player Automation & Caption Presets",
    description:
      "Toggle Auto-Play Next Episode, Auto-Skip Intro/Credits, backdrop loading, and default audio, subtitle, and caption styles.",
    category: "personalization",
    iconName: "Sliders",
  },
  {
    id: "home-nav-search-controls",
    title: "Navigation Styles & Content Controls",
    description:
      "Choose between Segmented Controls or Top Glass Bar home navigation, manage local search history, and toggle provider visibility.",
    category: "personalization",
    iconName: "ShieldCheck",
  },
  {
    id: "native-compose-stack",
    title: "Native Kotlin & Material 3",
    description:
      "Built with Kotlin 2.0, Jetpack Compose, Material 3, Room DB, and Android 15 edge-to-edge display cutout support.",
    category: "platform",
    iconName: "Smartphone",
  },
  {
    id: "android-tv-leanback",
    title: "Android TV & Google TV App",
    description:
      "Dedicated Leanback TV app with 10-foot overscan-safe UI, D-pad & voice search navigation, and Prime-style hero carousels.",
    category: "platform",
    iconName: "Tv",
  },
  {
    id: "qr-linking-inapp-updates",
    title: "TV QR Linking & In-App Updates",
    description:
      "Scan TV QR codes to link devices, manage active sessions remotely, and download/install signed APK updates right inside the app.",
    category: "platform",
    iconName: "QrCode",
  },
];

export const screenshotEntries: ScreenshotEntry[] = [
  {
    id: "home-discover",
    title: "Home & Discover",
    category: "Home and Discover",
    platform: "mobile",
    description: "Trending hero showcase with official title logos, Continue Watching rail, and category carousels.",
    alt: "SumanMovies Home screen layout",
    imageSrc: "/screenshots/mobile/homepage.jpg",
    aspectRatio: "portrait",
    isPlaceholder: false,
  },
  {
    id: "home-categories",
    title: "Home Categories & Carousels",
    category: "Home and Discover",
    platform: "mobile",
    description: "Switch between Movies, Series, Anime, and Drama with curated trending and regional shelves.",
    alt: "SumanMovies Home categories view",
    imageSrc: "/screenshots/mobile/Homepage1.jpg",
    aspectRatio: "portrait",
    isPlaceholder: false,
  },
  {
    id: "details-overview",
    title: "Content Details",
    category: "Content details",
    platform: "mobile",
    description: "Rich TMDB metadata, cast overview, multi-server availability, and watchlist controls.",
    alt: "SumanMovies Content details screen",
    imageSrc: "/screenshots/mobile/Content Details.jpg",
    aspectRatio: "portrait",
    isPlaceholder: false,
  },
  {
    id: "details-episodes",
    title: "Content Details & Seasons",
    category: "Content details",
    platform: "mobile",
    description: "Season selector, episode list with stills, multi-server stream picker, and watchlist toggle.",
    alt: "SumanMovies Content details and seasons view",
    imageSrc: "/screenshots/mobile/Content Details & Seasons.jpg",
    aspectRatio: "portrait",
    isPlaceholder: false,
  },
  {
    id: "seasons-page",
    title: "Seasons & Episode Browser",
    category: "Content details",
    platform: "mobile",
    description: "Browse full season episode guides with episode thumbnails, runtimes, and direct playback.",
    alt: "SumanMovies Seasons browser screen",
    imageSrc: "/screenshots/mobile/Seasons Page.jpg",
    aspectRatio: "portrait",
    isPlaceholder: false,
  },
  {
    id: "modern-player",
    title: "Modern Video Player",
    category: "Modern media player",
    platform: "mobile",
    description: "Landscape Media3 ExoPlayer with gesture overlays, audio/subtitle selectors, and playback controls.",
    alt: "SumanMovies Modern Video Player screen",
    imageSrc: "/screenshots/mobile/Modern Video Player.jpg",
    aspectRatio: "landscape",
    isPlaceholder: false,
  },
  {
    id: "player-multi-audio",
    title: "Multi-Audio & Subtitles",
    category: "Modern media player",
    platform: "mobile",
    description: "Switch audio languages and styled subtitles mid-playback without interrupting the stream.",
    alt: "SumanMovies player multi-audio and subtitle controls",
    imageSrc: "/screenshots/mobile/Player.jpg",
    aspectRatio: "landscape",
    isPlaceholder: false,
  },
  {
    id: "player-backdrop-loader",
    title: "Neon Edge Loader & Backdrop",
    category: "Modern media player",
    platform: "mobile",
    description: "Backdrop poster loading overlay with clockwise 4-edge neon perimeter chase animation.",
    alt: "SumanMovies player backdrop and neon edge loader",
    imageSrc: "/screenshots/mobile/Screenshot_2026-12-08-21-16-19-10_4c45bc304e6c19944664a244d92e285e.jpg",
    aspectRatio: "landscape",
    isPlaceholder: false,
  },
  {
    id: "player-episode-selector",
    title: "In-Player Episode Selector",
    category: "Modern media player",
    platform: "mobile",
    description: "Quickly jump between seasons and episodes directly inside the landscape player overlay.",
    alt: "SumanMovies in-player episode selector modal",
    imageSrc: "/screenshots/mobile/Player Episode Selector Model.jpg",
    aspectRatio: "landscape",
    isPlaceholder: false,
  },
  {
    id: "player-audio-selector",
    title: "Multi-Audio Track Selector",
    category: "Playback settings",
    platform: "mobile",
    description: "Select between embedded and FFmpeg-decoded audio language tracks seamlessly during playback.",
    alt: "SumanMovies multi-audio track selector modal",
    imageSrc: "/screenshots/mobile/Multi-audio selector model .jpg",
    aspectRatio: "landscape",
    isPlaceholder: false,
  },
  {
    id: "player-subtitle-selector",
    title: "Subtitle Track Selector",
    category: "Playback settings",
    platform: "mobile",
    description: "Enable, disable, or switch between available subtitle tracks and language streams in-player.",
    alt: "SumanMovies subtitle track selector modal",
    imageSrc: "/screenshots/mobile/Subtitle selector model .jpg",
    aspectRatio: "landscape",
    isPlaceholder: false,
  },
  {
    id: "player-settings-modal",
    title: "Player Settings & Subtitle Style",
    category: "Playback settings",
    platform: "mobile",
    description: "Configure auto-play, auto-skip intro/credits, backdrop image, default tracks, and caption styling.",
    alt: "SumanMovies player settings modal",
    imageSrc: "/screenshots/mobile/Player Settings Model.jpg",
    aspectRatio: "landscape",
    isPlaceholder: false,
  },
  {
    id: "reanime-servers-modal",
    title: "ReAnime Streaming Servers",
    category: "Playback settings",
    platform: "mobile",
    description: "Grouped HD-1, HD-2, and Anikoto (Dub / Sub) server cards with Currently Playing status.",
    alt: "SumanMovies ReAnime grouped server selection modal",
    imageSrc: "/screenshots/mobile/player-servers-section.jpg",
    aspectRatio: "landscape",
    isPlaceholder: false,
  },
  {
    id: "quality-servers-drawer",
    title: "Quality & Servers Drawer",
    category: "Playback settings",
    platform: "mobile",
    description: "Switch streaming providers, resolutions, and direct mirror sources without leaving playback.",
    alt: "SumanMovies Quality and Servers drawer",
    imageSrc: "/screenshots/mobile/Quality & Servers Drawer.jpg",
    aspectRatio: "portrait",
    isPlaceholder: false,
  },
  {
    id: "offline-downloads",
    title: "Download Manager",
    category: "Downloads",
    platform: "mobile",
    description: "Foreground HLS segment downloader with MB/s speed telemetry, pause/resume, and MP4 remuxing.",
    alt: "SumanMovies Offline Download Manager screen",
    imageSrc: "/screenshots/mobile/Download Manager.jpg",
    aspectRatio: "portrait",
    isPlaceholder: false,
  },
  {
    id: "live-tv",
    title: "Live TV & IPTV",
    category: "Live TV",
    platform: "mobile",
    description: "Categorized channel directory with adaptive M3U8 playback and live-window recovery.",
    alt: "SumanMovies Live TV screen",
    imageSrc: "/screenshots/mobile/Live TV & IPTV.jpg",
    aspectRatio: "portrait",
    isPlaceholder: false,
  },
  {
    id: "anime-hub",
    title: "Anime Hub (ReAnime)",
    category: "Anime",
    platform: "mobile",
    description: "AniList-powered anime browsing with inline player, episode grid, and SUB/DUB indicators.",
    alt: "SumanMovies Anime Hub screen",
    imageSrc: "/screenshots/mobile/Anime Hub (ReAnime).jpg",
    aspectRatio: "portrait",
    isPlaceholder: false,
  },
  {
    id: "theme-customization",
    title: "Theme & Accent Customization",
    category: "Theme customization",
    platform: "mobile",
    description: "Dark, Light, and System appearance modes with 7 accent palettes and navigation layout options.",
    alt: "SumanMovies Theme Customization screen",
    imageSrc: "/screenshots/mobile/Theme & Accent Customization.jpg",
    aspectRatio: "portrait",
    isPlaceholder: false,
  },
];

export const repositoryChangelog: ChangelogEntry[] = [
  {
    version: "1.3.4",
    date: "2027-01-01",
    summary:
      "Introduces BaeToon, MangaDex, and ComicLand manga readers with offline chapter downloads, adds the GoodShort short-drama provider and AI Video Generator, introduces a 30-minute timed Explicit Content gate with AMOLED-aware age verification, and upgrades the player Episodes drawer with a List/Grid toggle.",
    added: [
      "BaeToon, MangaDex, and ComicLand manga/manhwa readers with shared genre filters, offline chapter downloads, and Library Manga bookmarks.",
      "GoodShort short-drama provider with 9 home sections, 29 categories, fresh signed HLS playback, full episode loading, and Continue Watching.",
      "AI Video Generator (Text-to-Video & Image-to-Video) inside MediaDownloader with live SSE queue progress and local MP4 saving.",
      "Timed 30-minute Explicit Content session with Settings countdown, AMOLED-aware age-verification modal, and List/Grid toggle in the player Episodes drawer.",
    ],
    changed: [
      "Replaced the hard top-header blur seam with a smooth offscreen alpha mask and gradient scrim.",
      "Kept SumanAnime, Xanime, and AnimeXin selectable in Streaming Servers, widened the Quality & Servers source column, and auto-scrolled vertical player controls.",
    ],
    fixed: [
      "Fixed GoodShort placeholder episode fallback and Poster/Cover title noise, BaeToonViewModel startup crash and chapter numbering, Dramachi category filters, SumanAnime fullscreen toggle, and manga reader brightness leaks.",
    ],
  },
  {
    version: "1.3.3",
    date: "2026-12-28",
    summary:
      "Adds GoojaM and opt-in 18+ providers with full Watch History & Tracker privacy isolation, hardens MovieBox 1080p streams & subtitles, speeds up two-stage Content Details loading, and introduces in-app Issue/Feature feedback, an in-app User Guide, and startup notification checks.",
    added: [
      "GoojaM provider with genre/year filters, skeleton loading, A-Z index search, series episode switching, and on-device CDN resolution.",
      "Opt-in 18+ providers (MMSBunny, Xmela, Kantotero, HentaiMama) gated behind Settings → Explicit Content and isolated from Watch History, Continue Watching, and the Tracker.",
      "In-app Report an Issue / Request a Feature modals, User Guide WebView, and startup notification status checks.",
      "AnimeXin 50-episode chunk tabs, newest-first sorting, SUB/DUB badges, and jump-to-episode search.",
    ],
    changed: [
      "Hardened MovieBox 1080p playback, subtitles, 16-connection pooling, and ExoPlayer startup/lookahead buffers while prioritizing full-length servers.",
      "Accelerated Content Details with two-stage TMDB loading, caching, single auto-retry, and live file size probing across direct-file providers.",
      "Redesigned About Project screen and added original MP4 vs. 100%-quality JPEG export for WhatsApp video statuses.",
    ],
    fixed: [
      "Fixed premature 'No streams found' player errors during background server pre-fetching and added Xanime WebVTT subtitle support.",
    ],
  },
  {
    version: "1.3.2",
    date: "2026-12-26",
    summary:
      "Adds the Xanime direct-play anime provider and SumanAnime server, upgrades AnimeXin with Dailymotion multi-quality HLS playback, recovers saved downloads automatically after reinstall or data clear, adds system Audio Player intent launching, and refines adaptive light/dark/AMOLED palette contrast.",
    added: [
      "Xanime direct-play anime provider with search, sort, status, genre/year bottom-sheet filters, and live Xanime server integration inside SumanAnime.",
      "Dedicated AnimeXin details/download screens with Dailymotion multi-quality HLS master-playlist resolution for muxed TS and separate-audio fMP4 streams.",
      "Automatic startup download recovery scanning public/app download folders and MediaStore on Android 10+ after reinstall or data clear.",
      "System Audio Player intent (Audio Player by SumanMovies) to open audio files directly from file managers into the built-in Music Player.",
    ],
    changed: [
      "Adaptive theme contrast across all seven accent palettes in Light, Dark, and AMOLED modes, plus LocalPlayerAccent for always-dark player overlays.",
      "Preserved Streaming Providers filter/search state across navigation, added marquee text for long server names, and added 100% JPEG or MP4 export for WhatsApp video statuses.",
    ],
    fixed: [
      "Fixed Xanime catalog poster/m3u8 extraction and real-time English Dub vs. Japanese Sub detection, plus Download folder path display in Settings.",
    ],
  },
  {
    version: "1.3.1",
    date: "2026-12-25",
    summary:
      "Introduces an independent Movie, Series & Anime Tracker with two-way AniList and Firestore sync, Playlists & Library file manager integration, revamped Settings & Appearance screens, edge-to-edge FullScreenOverlay handling, faster Coil/OkHttp image loading, and SumanAnime stability fixes.",
    added: [
      "Independent Movie, Series & Anime Tracker with swipeable tabs, My List, Discover, Airing Calendar, Statistics, and isolated Room database (MIGRATION_6_7).",
      "Two-way AniList OAuth sync with Android Keystore AES-256-GCM token encryption, automatic playback tracking, and Cloud Firestore backup.",
      "Library Playlists (PlaylistPage/PlaylistSheet), Open inside file manager shortcuts, and rich poster/backdrop Tracker release notifications.",
    ],
    changed: [
      "Revamped Settings and Customization screens with grouped AMOLED/light cards, animated pill switches, live inline Settings search, and bottom-sheet pickers.",
      "Unified edge-to-edge FullScreenOverlay presentation for Stream Links and player modals, and upgraded Top 10 Trending cards to 2:3 portrait posters.",
      "Boosted poster and backdrop loading speed via 64/24 OkHttp concurrency, 250 MB Coil disk cache, and w780 TMDB backdrops.",
    ],
    fixed: [
      "Fixed ReAnimeDetailsViewModel startup NullPointerException and EmbeddedAnimePlayer Compose/D8 VerifyError.",
    ],
  },
  {
    version: "1.3.0",
    date: "2026-12-23",
    summary:
      "Introduces the Media Downloader suite (YouTube, Shorts, Instagram, Facebook, X/Twitter, LinkedIn) with Android Share Sheet integration, a Spotify & YouTube Music downloader with automatic ID3v2.3 metadata, HD cover art & synced lyrics, a Poweramp-style offline Music Player, WhatsApp Status Downloader, and SumanAnime player parity.",
    added: [
      "Media Downloader hub supporting YouTube, YouTube Shorts, Instagram, Facebook, X/Twitter, and LinkedIn with live previews, Best quality default, and Android Share Sheet routing.",
      "Spotify & YouTube Music downloader with 30-second song previews, Best-quality MP3 conversion, automatic studio-album ID3v2.3 tagging, HD artwork, and synced/romanized lyrics (.lrc + SYLT/USLT).",
      "Dedicated offline Music Player with artwork-tinted ambient backgrounds, waveform seeking, speed/sleep/repeat/shuffle controls, and full-screen tap-to-seek synced lyrics.",
      "WhatsApp & WhatsApp Business Status Downloader with animated brand toggle, 3-column Recent/Saved grid, and full-screen preview.",
    ],
    changed: [
      "Upgraded Library and Downloads with audio-aware cards, Open inside file manager shortcuts, a live storage summary card, and real filenames in download notifications.",
      "Renamed ReAnime to SumanAnime (with full main-player UI parity, 4-mode resize HUD, curved seek arcs, and Seasons/Related tabs) and KissJAV to KoreaJAV.",
      "Pinned Streaming Providers filters, excluded 18+ providers from the All tab, and improved YoTurkish search with Turkish-character ASCII normalization.",
    ],
    fixed: [
      "Fixed SumanAnime fullscreen auto-advance to the next episode and KoreaJAV tubegifs/get_file stream playback.",
      "Fixed 30-second music preview mini-player cleanup on completion and UTF-8 filename truncation for long social media captions.",
    ],
  },
  {
    version: "1.2.9",
    date: "2026-12-20",
    summary:
      "Adds YoTurkish, VegaMovies9, AllMoviesHub, and Short MicroTV Stories providers, redesigns Content Details with real-time IMDb ratings and TMDB Network cards, upgrades Continue Watching landscape cards, polishes seek/resize player overlays, and improves near-EOF auto-next episode reliability.",
    added: [
      "YoTurkish provider for Turkish drama series with English subtitles, actor profiles, and genre/year filters.",
      "VegaMovies9 and AllMoviesHub providers with shared genre/year filters and direct Google Direct, PixelDrain, R2, and transfer.it mirror resolution.",
      "Short MicroTV Stories provider for vertical short dramas with live search, 20-item pagination, and portrait-locked playback.",
      "Real-time IMDb ratings (GraphQL + Cinemeta fallback) and TMDB Network logo cards on the redesigned Content Details screen, plus an in-app Changelog viewer.",
    ],
    changed: [
      "Replaced the heavy semicircle seek overlay and boxed resize HUD with subtle edge-arc seek indicators and MX-style aspect-ratio mode labels.",
      "Redesigned provider Continue Watching cards with landscape thumbnails, time-left pills, progress overlays, and one-tap removal synced to cloud storage.",
      "Stripped embedded release/domain watermarks from Stream Links titles, added sticky genre headers with sorting, and ranked providers by usage.",
    ],
    fixed: [
      "Fixed auto-play next episode failing on near-EOF errors by snapshotting playback position and advancing cleanly to prefetched episodes.",
      "Fixed MovieBox short drama series (subjectType 7) always playing Episode 1 by preserving season and episode parameters.",
    ],
  },
  {
    version: "1.2.8",
    date: "2026-12-19",
    summary:
      "Introduces in-player OpenSubtitles search and instant download, Dialogue Boost for clearer speech, rich deep-link sharing with verified Android App Links and OpenGraph previews, provider-scoped Continue Watching rows, shimmer skeleton loaders across catalogs and Live TV, and instant in-place HLS quality switching.",
    added: [
      "In-player OpenSubtitles search with language filtering and one-tap subtitle download & application mid-playback.",
      "Dialogue Boost toggle in the Audio drawer powered by LoudnessEnhancer for clearer vocal audio at lower volumes.",
      "Rich deep-link share URLs (sumanmovies.sumanonline.com/share) with OpenGraph social previews, verified Android App Links, and an interactive web fallback page.",
      "Provider-scoped Continue Watching sections at the top of streaming provider hubs and layout-matched shimmer skeleton loaders across catalogs and Live TV.",
      "Live audio language and active subtitle badges directly on the player bottom bar.",
    ],
    changed: [
      "Enabled instant in-place HLS quality switching without restarting playback or showing a full-screen reload.",
      "Added language filtering, H5 caption/download fallback, and HLS master variant expansion on MovieBox, plus improved R2/Google/PixelDrain extraction on HiStream and Play4U.",
      "Refined CinematicSplashScreen timing with smooth fade/scale transitions and tap-to-skip support.",
      "Streamlined the provider directory (retiring MoviesLeech, MoviesMod, and UHDMovies) and enforced live backend environment domain configuration.",
    ],
    fixed: [
      "Kept active OpenSubtitles tracks and audio language badges synchronized across track switches and fullscreen transitions.",
      "Improved catalog grid responsiveness, search triggers, and share link metadata handling across mobile viewports.",
    ],
  },
  {
    version: "1.2.7",
    date: "2026-12-19",
    summary:
      "Delivers aspect-ratio-aware fullscreen orientation, buffered-progress seek bars across all players, FlixCloud ResolvingDataSource mid-play refresh with HTTP 429 rate-limit protection, automatic WebView fallback with auto-fading controls and landscape rotation, Anikoto Dub → Sub → ReAnime recovery, slidable portrait player controls, minimal seek buffering spinner, ReAnime Donghua filter with state persistence, real-data-only Skip Intro/Credits, and opt-in Japan JAV & KissJAV providers.",
    added: [
      "Buffered progress track in Modern, Classic, ReAnime, and main player seek bars showing distinct played, buffered, and unbuffered segments (hidden during Chromecast).",
      "Automatic aspect-ratio-based fullscreen orientation (VideoOrientationHelper) accounting for video dimensions, rotation metadata, and pixel aspect ratio while respecting manual overrides.",
      "ReAnime FlixCloud transparent mid-play signed-URL refresh (ReAnimeFlixResolvingDataSourceFactory) layered underneath PlayerCacheManager for uninterrupted long episodes.",
      "ReAnime Donghua filter tab (country=CN) and WebChromeClient fullscreen support for WebView embed playback.",
      "Opt-in Japan JAV and KissJAV providers strictly gated behind Settings → Explicit Content with modern grid filter sheets.",
    ],
    changed: [
      "Promoted ReAnime to the #2 position (right after Play4U) on the Streaming Providers screen.",
      "Replaced fixed portrait bottom player controls with horizontally slidable controls anchored cleanly at the bottom edge with non-wrapping labels.",
      "Updated ModernPlayerLoader to display a minimal centered spinner over the live video during seeks and mid-play rebuffering instead of covering playback with the backdrop card.",
      "Removed estimated demo Skip Intro/Credits windows so skip buttons appear only when real TheIntroDB API data is returned.",
    ],
    fixed: [
      "Fixed FlixCloud HTTP 429 rate-limit amplification with metadata/direct-URL TTL caches, Retry-After cooldown tracking, sequential download probing, and proper Retry-After header reading in AppDownloadManager.",
      "Fixed FlixCloud fallback order (HLS ↔ Direct → FlixCloud WebView) and Anikoto 404 fallback order (Dub → Sub → ReAnime/FlixCloud) across both native ExoPlayer and WebView modes.",
      "Fixed WebView embed fullscreen not rotating to landscape and top-right WebView control bar not auto-fading after inactivity.",
      "Fixed ReAnime losing selected filters, loaded pages, and scroll position when navigating back from anime details.",
    ],
  },
  {
    version: "1.2.6",
    date: "2026-12-16",
    summary:
      "Adds UHDMovies and VegaMovies providers with R2 priority, Dynamic Provider Domain Sync, live Chromecast artwork notifications with TV audio/aspect/volume/seek sync, AniList-powered Anime discovery, Play4U scrub previews, and full AMOLED Black OLED support.",
    added: [
      "UHDMovies and VegaMovies providers with dedicated catalogs, filters, and R2 / Google Direct / PixelDrain resolution.",
      "Dynamic Provider Domain Sync (ProviderDomainManager) fetching live provider URLs from the backend API with 6-hour local caching.",
      "Live Chromecast notification with artwork, real-time timer, Pause/Stop actions, tap-to-open player controls, and TV audio track, aspect ratio, volume, and seek sync.",
      "AniList-powered Anime Discovery (Top 10 Trending, Studio Spotlight, Seasonal, Latest Released, infinite catalog), Play4U seekbar thumbnail previews, automatic startup update notifications, and Settings Direct Player / Direct Download dropdowns.",
    ],
    changed: [
      "Prioritized R2 Cloud sources on VegaMovies and HiStream across initial playback, episode transitions, and fallback.",
      "Enforced pure #000000 AMOLED Black backgrounds across all screens, cards, and modals.",
      "Added animated Suman Online Web Services splash screen and automatic provider pre-selection from provider pages.",
    ],
    fixed: [
      "Fixed Chromecast auto-next episode quality/mirror consistency, Episode 2 timestamp reset, phone-unlock sync, and clean TV switching when starting a new video.",
      "Fixed UHDMovies link unwrapping (3-argument sc() and multi-hop chain), Play4U server availability, and ReAnime server visibility.",
      "Fixed Chromecast disconnect resume position and centered the Cast device picker dialog on open.",
    ],
  },
  {
    version: "1.2.5",
    date: "2026-12-10",
    summary:
      "Brings Chromecast streaming with screen-off survival to both players, in-app APK update downloading and installation inside the Download Manager, fast TMDB artwork enrichment for HiStream, direct R2 playback on XPrimeHub, and Linked Devices deduplication.",
    added: [
      "Chromecast support in both the main player and ReAnime player with a centered device picker, TV volume slider, screen-off foreground service, and automatic Cast-compatible stream fallback.",
      "In-app APK update downloader and installer integrated with AppDownloadManager, live progress controls, and Library → Downloads.",
    ],
    changed: [
      "Set Segmented control as the default Home Category Tabs style for fresh installs.",
      "Enriched HiStream Details with fast TMDB backdrops, episode stills, trailers, and cast, and prioritized R2 servers on HiStream and XPrimeHub direct play.",
      "Hid the domain badge on MovieBox streams in Quality & Servers.",
    ],
    fixed: [
      "Fixed ReAnime auto-next episode loading and empty-server drawer reload in the main player.",
      "Fixed XPrimeHub and HiStream losing selected filters and scroll position when navigating back from Details.",
      "Fixed duplicate Linked Devices entries after TV QR/code login and aligned Cloud Sync Firestore security rules.",
    ],
  },
  {
    version: "1.2.4",
    date: "2026-12-08",
    summary:
      "Adds a shimmering Home screen skeleton loader, redesigned gradient Play Now buttons tailored for Hero and Details views, XPrimeHub provider support with an Explicit Content toggle in Settings, slideable fullscreen screenshots, and R2 server priority.",
    added: [
      "Layout-matched shimmer skeleton loader on the Home screen while hero banners and poster shelves load.",
      "Position-styled gradient Play Now buttons with spring press animation on the Home hero banner and Details screen.",
      "XPrimeHub streaming provider with category filters, pagination, and an Explicit Content on/off toggle in Settings.",
      "Slideable screenshot carousel with tap-to-open fullscreen preview on supported Details pages.",
    ],
    changed: [
      "Prioritizes Cloudflare R2 direct servers first when resolving and playing XPrimeHub streams.",
      "Cleans release metadata tags from provider titles and excludes explicit-provider playback from Home Continue Watching.",
    ],
    fixed: [
      "Fixed missing provider artwork and duplicate tag noise on XPrimeHub Details pages.",
    ],
  },
  {
    version: "1.2.3",
    date: "2026-12-08",
    summary:
      "Adds Anikoto (MegaPlay) streaming with automatic Dub-to-Sub and FlixCloud fallback on ReAnime, upgrades the Home hero with official title logos, remembers your exact server in Continue Watching, and introduces a neon-edged backdrop loading card in the video player.",
    added: [
      "Anikoto (MegaPlay) playback server in the ReAnime player with English Dub as the default and automatic fallback to Sub and FlixCloud.",
      "Official movie and series title logos on the Home hero carousel with automatic text fallback when a logo is unavailable.",
      "Backdrop Image toggle in Player Settings to show the title's backdrop poster while loading instead of a black screen.",
      "Clockwise 4-edge neon perimeter chase loader and movie/series logo inside the player buffering card.",
      "Continue Watching now remembers and resumes playback from the exact streaming server and audio type you were previously watching.",
      "Quick Episodes selector icon in the player's top-right bar next to External Player for series, anime, and dramas.",
    ],
    changed: [
      "Redesigned the ReAnime Streaming Servers panel with a Currently Playing banner at the top and clean grouped HD-1, HD-2, and Anikoto (Dub / Sub) sections.",
      "Styled ReAnime subtitles with crisp white bold text and a black outline without dark background boxes.",
    ],
    fixed: [
      "Fixed FlixCloud playback showing a 404 screen by framing embed requests properly.",
      "Fixed ReAnime episode lists showing the same banner image instead of each episode's actual thumbnail.",
    ],
  },
  {
    version: "1.2.2 + TV 1.0.0",
    date: "2026-12-05",
    summary:
      "Launches the dedicated SumanMovies Android TV & Google TV experience, adds Linked Devices management on mobile, upgrades the TV video player with Prime Video-style controls, and resolves buffering and catalog issues.",
    added: [
      "Dedicated Android TV & Google TV app with D-pad remote navigation, Prime Video-style hero carousel, and title artwork logos.",
      "Prime Video-inspired TV player controls with episode strip, skip intro/recap/outro, active server badge, screen stretch/fit/zoom toggle, and sleek Audio, Subtitles, Quality, and Server side panel.",
      "Linked Devices page on the Android mobile app to view your active session and connected TVs, or remove access from any device remotely.",
      "Direct TV QR sign-in link support so scanning the TV QR code with external camera apps can open SumanMovies directly.",
      "Movies, Series, and Ongoing filters for the KMDL catalog along with automatic poster artwork loading.",
      "Exit confirmation prompt on Android TV when pressing Back from the home screen.",
    ],
    changed: [
      "Unified Search and Voice Search in the TV sidebar and routed TV voice search directly to Google Assistant for reliable remote microphone capture.",
      "Live server availability checking (Online, Checking, Unavailable, Offline) on the TV details page with one-click switching to online servers.",
      "Optimized TV playback buffering and hardware-first decoding for smooth Play4U and ReAnime streaming.",
    ],
    fixed: [
      "Fixed top headers and hero banners getting stuck half-scrolled when navigating back up with the TV remote.",
      "Fixed KMDL content details showing raw IDs instead of movie or series titles and artwork.",
      "Fixed Play4U and ReAnime periodic buffering on Android TV devices.",
      "Fixed player controls opening episode or server drawers immediately when hidden—pressing any D-pad key now reveals the controls first.",
    ],
  },
  {
    version: "1.2.2",
    date: "2026-12-04",
    summary:
      "Introduces live browsable catalogs with genre filters for HDHub4u, 4KHDHub, and Dramachi, adds vertical swipe brightness/volume gesture controls, a YouTube-style ambient home navbar, and fixes ReAnime inline tap controls.",
    added: [
      "Dedicated live catalog screens with genre/category filters, search, and pagination for HDHub4u, 4KHDHub, and Dramachi.",
      "Vertical swipe gesture controls for left-side screen brightness and right-side native media volume with auto-fading HUD indicators.",
      "YouTube-style ambient mode home top navbar adapting dynamically to featured backdrop colors.",
    ],
    changed: [
      "Improved stream health validation, HDHub4u & Nxsha resolution, playback fallback handling, and TopMinimalBar alignment.",
    ],
    fixed: [
      "Fixed ReAnime inline portrait player tap-to-show-controls when controls are hidden.",
      "Fixed gesture feedback overlays not automatically fading out after vertical swipe gestures.",
    ],
  },
  {
    version: "1.2.1",
    date: "2026-12-03",
    summary:
      "Major ReAnime UI & player upgrade matching the Main Player, expands ReAnime discovery with Dub and Genre filters plus pagination, and fixes a startup crash on anime details screens.",
    added: [
      "ReAnime Dub & anime-specific Genre filters alongside full catalog pagination.",
      "Unified ReAnimePlayerOverlays with slide-out Episodes, Audio, Subtitles, Quality, Speed, and Downloads drawers.",
      "Track qualifier disambiguation for same-language audio and subtitle streams.",
    ],
    changed: [],
    fixed: [
      "Fixed critical VerifyError crash on anime details screens by extracting player overlays.",
      "Replaced ICU4C-unsafe regexes and guarded SubtitleView layout invalidations.",
    ],
  },
  {
    version: "1.2.0",
    date: "2026-12-02",
    summary:
      "Upgrades Main Player and ReAnime Inline Player with smart intro/recap/outro skipping, automatic next-episode playback, and resilient anime stream resolution.",
    added: [
      "Auto-Skip Intro, Recap & Outro integrated with TheIntroDB and configurable toggles.",
      "Auto-Play Next Episode and sequel season transitions across Main Player and ReAnime Inline Player.",
      "Updated AboutProjectScreen with official launcher brand icon.",
    ],
    changed: [
      "Decoupled skip-segment resolution from video startup and extracted tmdbId directly from ReAnime metadata.",
      "Added concurrent anime details + episode resolution, staggered mirror racing, and parallel backup probing.",
      "Upgraded ReAnime ExoPlayer to use PlaybackNetworkConfig, PlayerCacheManager disk caching, FFmpeg fallback, and fast-start LoadControl.",
    ],
    fixed: [
      "Fixed silent 00:00 / 00:00 freeze in ReAnimeDetailsScreen with automatic server fallback and Retry controls.",
      "Fixed auto-skip intro/recap/outro detection edge cases.",
    ],
  },
  {
    version: "1.1.0",
    date: "2026-11-24",
    summary:
      "Introduces Live TV & IPTV streaming, dedicated anime providers, in-player Quality & Servers drawer, segmented HLS-to-MP4 downloader, and Room DB v5.",
    added: [
      "Live TV & IPTV categorized channel directory with M3U8 live window recovery.",
      "Dedicated AnimeXin and ReAnime provider hubs.",
      "In-player Quality & Servers drawer with live server switching and direct download trigger.",
      "Segmented HLS TS downloader with MediaRemuxer TS-to-MP4 conversion and foreground service notifications.",
      "Dedicated AboutProjectScreen and automated Gradle APK copy tasks.",
    ],
    changed: [
      "Promoted dynamic version metadata via BuildConfig across screens.",
      "Improved MovieBox full-length stream filtering, multilingual dub/subtitle matching, and 30s timeout resilience.",
      "Migrated Room database to v5 with backdropUrl and stillUrl columns.",
      "Added jittered exponential backoff and URI-independent cache keys in PlayerCacheManager.",
    ],
    fixed: [
      "Fixed MovieBox series episode/season parsing and NumberFormatException on rating parsing.",
      "Added automatic 1080p fallback for non-HEVC devices on 4K streams.",
      "Fixed subtitle contrast across light and dark themes.",
    ],
  },
  {
    version: "1.0.0",
    date: "2026-11-19",
    summary: "Initial stable release of the SumanMovies Android application.",
    added: [
      "Multi-provider streaming engine with server health checks and fallback.",
      "Media3 ExoPlayer with gesture controls, dynamic aspect ratios, and PiP.",
      "Room database local watch history and favorites.",
    ],
    changed: [],
    fixed: [],
  },
];

export const faqItems: FaqItem[] = [
  {
    id: "what-is-sumanmovies",
    category: "General",
    question: "What is SumanMovies?",
    answer:
      "SumanMovies is a native Android application built with Kotlin, Jetpack Compose, Material 3, and AndroidX Media3 ExoPlayer. It unifies catalog discovery, multi-server playback, AniList-enriched anime browsing, live IPTV streaming, and offline downloading in an ad-free interface.",
  },
  {
    id: "is-it-free",
    category: "General",
    question: "Is SumanMovies free?",
    answer:
      "Yes. SumanMovies is free to use with no subscription fees or in-app paywalls.",
  },
  {
    id: "contains-ads",
    category: "General",
    question: "Does SumanMovies contain advertisements?",
    answer:
      "No. Both the SumanMovies Android application and this official promotional website are completely ad-free, with no ad SDKs, pop-ups, or monetized download links.",
  },
  {
    id: "supported-android",
    category: "General",
    question: "Which Android versions are supported?",
    answer:
      "SumanMovies requires Android 8.0 (Oreo, API 26) or higher and targets Android 15 (API 35) across arm64-v8a, armeabi-v7a, and x86_64 architectures.",
  },
  {
    id: "android-tv-support",
    category: "General",
    question: "Is Android TV supported?",
    answer:
      "Yes. SumanMovies TV is a dedicated Android TV & Google TV application (com.sumanonline.sumanmovies.tv) featuring a Leanback launcher, 10-foot overscan-safe Prime-style UI, D-pad and voice search navigation, and Media3 1.5.0 playback.",
  },
  {
    id: "offline-viewing",
    category: "Downloads & Offline",
    question: "Can I watch authorized downloaded content offline?",
    answer:
      "Yes. SumanMovies includes a foreground download manager with pause, resume, cancel, and speed telemetry. Segmented HLS streams are remuxed into standard seekable MP4 files for offline playback inside the app or external players via FileProvider. Users are responsible for only downloading content they are authorized to access.",
  },
  {
    id: "subtitles-support",
    category: "Playback & Features",
    question: "Does SumanMovies support subtitles?",
    answer:
      "Yes. You can switch embedded subtitle tracks, search and download subtitles directly from OpenSubtitles inside the player by language, and customize subtitle preferences across themes.",
  },
  {
    id: "multi-audio",
    category: "Playback & Features",
    question: "Does it support multiple audio tracks?",
    answer:
      "Yes. You can switch between available audio tracks directly inside the player (with live language badges and Dialogue Boost), backed by Media3 and the Jellyfin FFmpeg decoder extension for formats like AC3, EAC3, TrueHD, and DTS.",
  },
  {
    id: "4k-playback",
    category: "Playback & Features",
    question: "Is 4K playback supported?",
    answer:
      "Resolutions up to 4K UHD are supported depending on the selected media source and device hardware codec capabilities. On devices without HEVC 4K support, the player automatically falls back to 1080p.",
  },
  {
    id: "how-to-install",
    category: "Installation & Updates",
    question: "How do I install the APK?",
    answer:
      "Download an official signed release APK from the Downloads page or GitHub Releases, open the file on your Android device, allow installation from that source when prompted by Android, and follow the installer steps. Keep Google Play Protect enabled.",
  },
  {
    id: "how-to-update",
    category: "Installation & Updates",
    question: "How do I update the application?",
    answer:
      "Check the Downloads or Changelog page (or the in-app update checker in Profile/Settings) for newer signed releases. Installing a newer APK signed with the same release key updates the app while preserving your local Room database.",
  },
  {
    id: "install-warning",
    category: "Installation & Updates",
    question: "Why might Android display an installation warning?",
    answer:
      "Android displays a standard prompt whenever you install an APK outside of Google Play. Granting permission for your browser or file manager to install apps lets you proceed safely while keeping Play Protect active.",
  },
  {
    id: "previous-versions",
    category: "Installation & Updates",
    question: "Where can I find previous versions?",
    answer:
      "Published release history and assets are fetched dynamically from GitHub Releases and displayed on the Changelog page, alongside the full commit-backed CHANGELOG.md history.",
  },
  {
    id: "report-issue",
    category: "Installation & Updates",
    question: "Where can I report an issue?",
    answer:
      "You can report bugs, playback issues, or feature requests directly on the official GitHub repository Issues tracker via the Support page.",
  },
  {
    id: "source-code",
    category: "General",
    question: "Can I view the application source code?",
    answer:
      "Yes. The project source code, Android application, Cloudflare Workers backend, and release history are hosted on GitHub at github.com/SumanCH8514/SumanMovies-Android-App-Project.",
  },
];
