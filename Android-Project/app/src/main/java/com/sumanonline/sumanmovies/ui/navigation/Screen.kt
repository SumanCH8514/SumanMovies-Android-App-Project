package com.sumanonline.sumanmovies.ui.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Catalog : Screen("catalog")
    object Activity : Screen("activity")
    object Library : Screen("library")
    object Profile : Screen("profile")
    object LinkedDevices : Screen("linked_devices")
    object Settings : Screen("settings")
    object About : Screen("about")
    object Customization : Screen("customization")
    object Play4U : Screen("play4u")
    object MovieBox : Screen("moviebox")
    object LiveTv : Screen("livetv")
    object StreamingProviders : Screen("streaming_providers")
    object KMDL : Screen("kmdl")
    object AnimeXin : Screen("animexin")
    object ReAnime : Screen("reanime")
    object HDHub4u : Screen("hdhub4u")
    object FourKHdHub : Screen("fourkhdhub")
    object Dramachi : Screen("dramachi")
    object HiStream : Screen("histream")
    object XPrimeHub : Screen("xprimehub")
    object JapanJav : Screen("japanjav")
    object KissJav : Screen("kissjav")
    object VegaMovies9 : Screen("vegamovies9")
    object AllMoviesHub : Screen("allmovieshub")
    object VegaMoviez : Screen("vegamoviez")
    object MicroTv : Screen("microtv")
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
}
