package com.sumanonline.sumanmovies.data.remote.animexin

import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.ui.screens.animexin.orderedEpisodeRange
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.URLDecoder

class AnimeXinParserTest {
    private val base = "https://example.org/anime/cloud/"

    @Test
    fun seriesKeepsOnlyListedEpisodesAndPreservesRequestedNumber() {
        val doc = Jsoup.parse("""
            <h1 class="entry-title">Cloud</h1>
            <div class="spe"><span>Status: Ongoing</span><span>Released: 2024</span></div>
            <div class="genxed"><a>Adventure</a></div>
            <div class="eplister">
                <a href="/cloud-episode-12-sub/">12</a>
                <a href="/cloud-episode-003/">3</a>
                <a href="/cloud-episode-3/">3</a>
            </div>
            <a href="/another-show-episode-1/">Recommended</a>
        """, base)
        val details = AnimeXinParser.parse(doc, null, 12)
        assertEquals(listOf(3, 12), details.episodes)
        assertEquals(12, details.initialEpisode)
        assertEquals("Ongoing", details.status)
        assertEquals("2024", details.item.year)
        assertEquals(listOf("Adventure"), details.item.genres)
        assertEquals(base, URLDecoder.decode(details.item.id.removePrefix("animexin:"), "UTF-8"))
        assertEquals(3, AnimeXinParser.parse(doc, null, null).initialEpisode)
    }

    @Test
    fun directEpisodeDoesNotFollowUnrelatedRecommendations() {
        val doc = Jsoup.parse("""
            <h1 class="entry-title">Cloud Episode 8</h1>
            <a href="/anime/other/">Other show</a>
        """, "https://example.org/cloud-episode-8/")
        assertNull(AnimeXinParser.seriesLink(doc))
        assertEquals(listOf(8), AnimeXinParser.parse(doc, null, 8).episodes)
        doc.body().append("""<div class="all"><a href="/anime/cloud/">Series</a></div>""")
        assertEquals(base, AnimeXinParser.seriesLink(doc))
    }

    @Test
    fun movieDoesNotInventEpisodes() {
        val doc = Jsoup.parse("""
            <h1 class="entry-title">Cloud</h1>
            <div class="spe"><span>Type: Movie</span></div>
        """, base)
        val details = AnimeXinParser.parse(doc, null, null)
        assertEquals(MediaType.MOVIE, details.item.mediaType)
        assertNull(details.initialEpisode)
        assertEquals(emptyList<Int>(), details.episodes)
    }

    @Test
    fun previewKeepsListingTitleAndFillsMissingFieldsFromEpisode() {
        val doc = Jsoup.parse("""
            <h1 class="entry-title">Cloud</h1>
            <div class="eplister"><li><a href="/cloud-episode-4/">
                <span class="epl-title">The Summit</span>
                <img data-src="/images/4.jpg">
            </a></li></div>
        """, base)
        val preview = AnimeXinParser.parse(doc, null, null).previews.getValue(4)
        val page = Jsoup.parse("""
            <meta property="og:description" content="The climb begins.">
            <h1 class="entry-title">Cloud Episode 4</h1>
        """, preview.url)
        val result = AnimeXinParser.enrich(page, preview)
        assertEquals("The Summit", result.title)
        assertEquals("The climb begins.", result.description)
        assertEquals("https://example.org/images/4.jpg", result.thumbnail)
    }

    @Test
    fun sortingPreservesOtherRangesAndHandlesShortFinalRange() {
        val groups = (1..64).toList().chunked(30)
        assertEquals((30 downTo 1).toList(), orderedEpisodeRange(groups, 0, true))
        assertEquals((31..60).toList(), orderedEpisodeRange(groups, 1, false))
        assertEquals((64 downTo 61).toList(), orderedEpisodeRange(groups, 2, true))
        assertEquals((1..30).toList(), orderedEpisodeRange(groups, 0, false))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptyPages() {
        AnimeXinParser.parse(Jsoup.parse("<html></html>", base), null, null)
    }
}
