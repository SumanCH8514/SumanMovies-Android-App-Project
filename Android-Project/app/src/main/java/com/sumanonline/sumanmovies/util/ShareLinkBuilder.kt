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
        return Uri.parse(SHARE_BASE_URL).buildUpon()
            .appendQueryParameter("type", typeSegment)
            .appendQueryParameter("id", mediaId)
            .build()
            .toString()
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
