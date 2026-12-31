package com.sumanonline.sumanmovies.ui.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Catalog : Screen("catalog")
    object Activity : Screen("activity")
    object Library : Screen("library")
    object Profile : Screen("profile")
    object LinkedDevices : Screen("linked_devices")
    object MediaDownloader : Screen("media_downloader")
    object AIVideoGenerator : Screen("ai_video_generator")
    object WhatsAppStatusDownloader : Screen("whatsapp_status_downloader")
    object LinkedInDownloader : Screen("linkedin_downloader?url={url}") {
        fun createRoute(url: String = ""): String {
            val encoded = if (url.isNotBlank()) java.net.URLEncoder.encode(url, "UTF-8") else ""
            return "linkedin_downloader?url=$encoded"
        }
    }
    object MusicPlayer : Screen("music_player")
    object YouTubeDownloader : Screen("youtube_downloader/{shorts}?url={url}&platform={platform}") {
        fun createRoute(
            isShorts: Boolean = false,
            prefillUrl: String = "",
            platformId: String = if (isShorts) "youtube_shorts" else "youtube"
        ): String {
            val encodedUrl = if (prefillUrl.isNotBlank()) {
                java.net.URLEncoder.encode(prefillUrl, "UTF-8")
            } else {
                ""
            }
            return "youtube_downloader/$isShorts?url=$encodedUrl&platform=$platformId"
        }
    }
    object MusicDownloader : Screen("music_downloader?query={query}") {
        fun createRoute(query: String = ""): String {
            val encoded = if (query.isNotBlank()) java.net.URLEncoder.encode(query, "UTF-8") else ""
            return "music_downloader?query=$encoded"
        }
    }
    object Settings : Screen("settings")
    object About : Screen("about")
    object UserGuide : Screen("user_guide")
    object Customization : Screen("customization")
    object Play4U : Screen("play4u")
    object MovieBox : Screen("moviebox")
    object LiveTv : Screen("livetv")
    object StreamingProviders : Screen("streaming_providers")
    object KMDL : Screen("kmdl")
    object AnimeXin : Screen("animexin")
    object Xanime : Screen("xanime")
    object GoojaM : Screen("goojam")
    object AnimeXinDetails : Screen("animexin_details/{mediaId}") {
        fun createRoute(id: String) = "animexin_details/" + android.net.Uri.encode(id)
    }
    object ReAnime : Screen("reanime")
    object HDHub4u : Screen("hdhub4u")
    object FourKHdHub : Screen("fourkhdhub")
    object Dramachi : Screen("dramachi")
    object HiStream : Screen("histream")
    object XPrimeHub : Screen("xprimehub")
    object JapanJav : Screen("japanjav")
    object KissJav : Screen("kissjav")
    object Xmela : Screen("xmela")
    object Kantotero : Screen("kantotero")
    object HentaiMama : Screen("hentaimama")
    object HentaiMamaDetails : Screen("hentaimama_details/{mediaId}") {
        fun createRoute(mediaId: String) =
            "hentaimama_details/${java.net.URLEncoder.encode(mediaId, "UTF-8")}"
    }
    object BaeToon : Screen("baetoon")
    object BaeToonDetails : Screen("baetoon_details/{slugPath}") {
        fun createRoute(slugPath: String) =
            "baetoon_details/${java.net.URLEncoder.encode(slugPath, "UTF-8")}"
    }
    object BaeToonReader : Screen("baetoon_reader/{chapterId}?series={series}&title={title}&cover={cover}&label={label}") {
        fun createRoute(
            chapterId: String,
            seriesSlugPath: String = "",
            seriesTitle: String = "",
            coverUrl: String? = null,
            label: String = ""
        ): String {
            val encCh = java.net.URLEncoder.encode(chapterId, "UTF-8")
            val encSeries = java.net.URLEncoder.encode(seriesSlugPath, "UTF-8")
            val encTitle = java.net.URLEncoder.encode(seriesTitle, "UTF-8")
            val encCover = java.net.URLEncoder.encode(coverUrl.orEmpty(), "UTF-8")
            val encLabel = java.net.URLEncoder.encode(label, "UTF-8")
            return "baetoon_reader/$encCh?series=$encSeries&title=$encTitle&cover=$encCover&label=$encLabel"
        }
    }
    object MangaDex : Screen("mangadex")
    object MangaDexDetails : Screen("mangadex_details/{slugPath}") {
        fun createRoute(slugPath: String) =
            "mangadex_details/${java.net.URLEncoder.encode(slugPath, "UTF-8")}"
    }
    object MangaDexReader : Screen("mangadex_reader/{chapterId}?series={series}&title={title}&cover={cover}&label={label}") {
        fun createRoute(
            chapterId: String,
            seriesSlugPath: String = "",
            seriesTitle: String = "",
            coverUrl: String? = null,
            label: String = ""
        ): String {
            val encCh = java.net.URLEncoder.encode(chapterId, "UTF-8")
            val encSeries = java.net.URLEncoder.encode(seriesSlugPath, "UTF-8")
            val encTitle = java.net.URLEncoder.encode(seriesTitle, "UTF-8")
            val encCover = java.net.URLEncoder.encode(coverUrl.orEmpty(), "UTF-8")
            val encLabel = java.net.URLEncoder.encode(label, "UTF-8")
            return "mangadex_reader/$encCh?series=$encSeries&title=$encTitle&cover=$encCover&label=$encLabel"
        }
    }
    object ComicLand : Screen("comicland")
    object ComicLandDetails : Screen("comicland_details/{slugPath}") {
        fun createRoute(slugPath: String) =
            "comicland_details/${java.net.URLEncoder.encode(slugPath, "UTF-8")}"
    }
    object ComicLandReader : Screen("comicland_reader/{chapterId}?series={series}&title={title}&cover={cover}&label={label}") {
        fun createRoute(
            chapterId: String,
            seriesSlugPath: String = "",
            seriesTitle: String = "",
            coverUrl: String? = null,
            label: String = ""
        ): String {
            val encCh = java.net.URLEncoder.encode(chapterId, "UTF-8")
            val encSeries = java.net.URLEncoder.encode(seriesSlugPath, "UTF-8")
            val encTitle = java.net.URLEncoder.encode(seriesTitle, "UTF-8")
            val encCover = java.net.URLEncoder.encode(coverUrl.orEmpty(), "UTF-8")
            val encLabel = java.net.URLEncoder.encode(label, "UTF-8")
            return "comicland_reader/$encCh?series=$encSeries&title=$encTitle&cover=$encCover&label=$encLabel"
        }
    }
    object MMSBunny : Screen("mmsbunny")
    object MMSBunnyDetails : Screen("mmsbunny_details/{mediaId}?thumb={thumb}&preview={preview}") {
        fun createRoute(mediaId: String, thumb: String? = null, preview: String? = null): String {
            val encId = java.net.URLEncoder.encode(mediaId, "UTF-8")
            val encThumb = java.net.URLEncoder.encode(thumb.orEmpty(), "UTF-8")
            val encPreview = java.net.URLEncoder.encode(preview.orEmpty(), "UTF-8")
            return "mmsbunny_details/$encId?thumb=$encThumb&preview=$encPreview"
        }
    }
    object VegaMovies9 : Screen("vegamovies9")
    object AllMoviesHub : Screen("allmovieshub")
    object VegaMoviez : Screen("vegamoviez")
    object MicroTv : Screen("microtv")
    object GoodShort : Screen("goodshort")
    object YoTurkish : Screen("yoturkish")
    object YoTurkishDetails : Screen("yoturkish_details/{slug}") {
        fun createRoute(slug: String) =
            "yoturkish_details/${java.net.URLEncoder.encode(slug, "UTF-8")}"
    }
    object ReAnimeDetails : Screen("reanime_details/{mediaId}") {
        fun createRoute(mediaId: String) =
            "reanime_details/${java.net.URLEncoder.encode(mediaId, "UTF-8")}"
    }
    object Details : Screen("details/{mediaId}/{mediaType}") {
        fun createRoute(mediaId: String, mediaType: String) =
            "details/${java.net.URLEncoder.encode(mediaId, "UTF-8")}/$mediaType"
    }
    object SeasonsEpisodes : Screen("seasons_episodes/{mediaId}/{title}") {
        fun createRoute(mediaId: String, title: String) = "seasons_episodes/$mediaId/${java.net.URLEncoder.encode(title, "UTF-8")}"
    }
    object CategoryMedia : Screen("category/{categoryKey}/{title}") {
        fun createRoute(categoryKey: String, title: String) = "category/$categoryKey/${java.net.URLEncoder.encode(title, "UTF-8")}"
    }
    object Tracker : Screen("tracker")
    object TrackerSearch : Screen("tracker_search?category={category}") {
        fun createRoute(category: String = "MOVIE") = "tracker_search?category=$category"
    }
    object TrackerDetails : Screen("tracker_details/{trackerId}") {
        fun createRoute(trackerId: String) = "tracker_details/${java.net.URLEncoder.encode(trackerId, "UTF-8")}"
    }
    object TrackerStatistics : Screen("tracker_statistics")
    object TrackerSettings : Screen("tracker_settings")
}
