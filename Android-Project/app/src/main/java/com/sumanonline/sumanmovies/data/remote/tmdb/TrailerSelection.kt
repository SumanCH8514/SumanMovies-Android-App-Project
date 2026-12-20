package com.sumanonline.sumanmovies.data.remote.tmdb

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.TrailerItem

private val youtubeKey = Regex("[A-Za-z0-9_-]{11}")

internal fun TmdbVideosDto?.officialTrailers(): List<TrailerItem> =
    this?.results.orEmpty()
        .filter {
            it.official && it.site.equals("YouTube", ignoreCase = true) &&
                (it.type == "Trailer" || it.type == "Teaser") && youtubeKey.matches(it.key)
        }
        .sortedBy { it.type != "Trailer" }
        .distinctBy { it.key }
        .map {
            TrailerItem(
                id = it.id,
                title = it.name,
                key = it.key,
                site = it.site,
                thumbnailUrl = "https://img.youtube.com/vi/${it.key}/hqdefault.jpg"
            )
        }

// A same-year hit or an ambiguous remake is insufficient to identify a provider title.
internal fun List<MediaItem>.matchDetails(title: String, type: MediaType, year: String?): MediaItem? {
    val tmdbType = if (type == MediaType.MOVIE) MediaType.MOVIE else MediaType.SERIES
    return singleOrNull {
        it.mediaType == tmdbType && it.title.trim().equals(title.trim(), ignoreCase = true) &&
            (year.isNullOrBlank() || it.year == year.trim())
    }
}
