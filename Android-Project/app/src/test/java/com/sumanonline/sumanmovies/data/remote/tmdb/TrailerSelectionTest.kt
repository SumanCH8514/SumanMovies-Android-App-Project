package com.sumanonline.sumanmovies.data.remote.tmdb

import com.google.gson.Gson
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import org.junit.Assert.*
import org.junit.Test

class TrailerSelectionTest {
    @Test fun onlyOfficialYoutubeTrailersAndTeasers() {
        val video = TmdbVideoDto("1", "abc12345678", "Official Trailer", "YouTube", "Trailer", true)
        val teaser = video.copy(key = "abc_234567-", type = "Teaser")
        val results = TmdbVideosDto(listOf(
            teaser, video.copy(official = false), video.copy(type = "Clip"),
            video.copy(site = "Vimeo"), video.copy(key = "invalid")
        ))
        assertEquals(listOf(teaser.key), results.officialTrailers().map { it.key })
        assertEquals(listOf(video.key, teaser.key),
            TmdbVideosDto(listOf(teaser, video, video)).officialTrailers().map { it.key })
    }

    @Test fun missingOfficialFlagDoesNotQualify() {
        val json = """{"results":[{"id":"1","name":"Official Trailer","site":"YouTube","type":"Trailer","key":"abcdefghijk"}]}"""
        assertTrue(Gson().fromJson(json, TmdbVideosDto::class.java).officialTrailers().isEmpty())
    }

    @Test fun rejectUnrelatedTitlesAndAmbiguousRemakes() {
        val film = MediaItem("1", title = "Dune", year = "2021")
        val hits = listOf(film, film.copy(id = "2", year = "1984"))
        assertNull(hits.matchDetails("Dune", MediaType.MOVIE, null))
        assertNull(hits.matchDetails("Dune", MediaType.SERIES, "2021"))
        assertNull(hits.matchDetails("Dune Part Two", MediaType.MOVIE, "2021"))
        assertNull(hits.matchDetails("Dune", MediaType.MOVIE, "2024"))
        assertEquals(film, hits.matchDetails("dune", MediaType.MOVIE, "2021"))
    }
}
