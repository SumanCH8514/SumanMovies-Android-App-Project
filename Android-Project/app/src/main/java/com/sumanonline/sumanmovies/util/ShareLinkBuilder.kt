package com.sumanonline.sumanmovies.util

import android.net.Uri
import com.sumanonline.sumanmovies.data.models.MediaType

object ShareLinkBuilder {
    const val SHARE_BASE_URL = "https://sumanmoviesapp.sumanonline.com/share"

    fun buildShareUrl(
        mediaId: String,
        mediaType: MediaType,
        title: String? = null,
        posterUrl: String? = null,
        year: Int? = null
    ): String {
        val typeSegment = when {
            mediaId.startsWith("reanime:", ignoreCase = true) -> "anime"
            mediaType == MediaType.ANIME -> "anime"
            mediaType == MediaType.MOVIE -> "movie"
            else -> "series"
        }
        val builder = Uri.parse(SHARE_BASE_URL).buildUpon()
            .appendQueryParameter("type", typeSegment)
            .appendQueryParameter("id", mediaId)
        if (!title.isNullOrBlank()) {
            builder.appendQueryParameter("title", title.trim())
        }
        if (!posterUrl.isNullOrBlank()) {
            builder.appendQueryParameter("poster", posterUrl.trim())
        }
        if (year != null && year > 1900) {
            builder.appendQueryParameter("year", year.toString())
        }
        return builder.build().toString()
    }

    fun buildShareMessage(
        mediaId: String,
        mediaType: MediaType,
        title: String,
        posterUrl: String? = null,
        year: Int? = null
    ): String {
        val url = buildShareUrl(
            mediaId = mediaId,
            mediaType = mediaType,
            title = title,
            posterUrl = posterUrl,
            year = year
        )
        return "Watch \"$title\" on SumanMovies!\n$url"
    }
}
