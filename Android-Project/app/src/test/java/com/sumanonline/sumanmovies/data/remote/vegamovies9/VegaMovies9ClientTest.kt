package com.sumanonline.sumanmovies.data.remote.vegamovies9

import com.sumanonline.sumanmovies.data.models.MediaType
import org.jsoup.Jsoup
import org.junit.Assert.*
import org.junit.Test

class VegaMovies9ClientTest {
    @Test fun readsTagsAndPaginationAndIgnoresOffsiteCards() {
        val doc = Jsoup.parse("""
            <article class="category-nf category-anime-series">
              <a data-post-id="1" href="/42-night.html" title="Night (2026) Season 1 Multi Audio {Hindi-Japanese}"><img src="/cover.jpg"></a>
            </article>
            <a data-post-id="2" href="https://other.example/43-ad.html" title="Ad"></a>
            <a href="/movies-by-year/2025/">2025</a><a href="/page/2/">Next</a>
        """, "https://catalog.example/")
        val page = VegaMovies9Client.parse(doc, 1)
        val entry = page.entries.single()
        assertEquals("Night", entry.item.title)
        assertEquals("vegamovies9:42-night.html", entry.item.id)
        assertEquals(MediaType.SERIES, entry.item.mediaType)
        assertEquals("https://catalog.example/cover.jpg", entry.item.posterUrl)
        assertTrue(entry.tags.containsAll(listOf("lang:Hindi", "lang:Japanese", "provider:nf")))
        assertEquals(setOf("2025"), page.years)
        assertTrue(page.more)
        assertFalse(VegaMovies9Client.parse(doc, 2).more)
    }

    @Test fun groupsQualityLinksAndRejectsDuplicateOrUnrelatedDestinations() {
        val doc = Jsoup.parse("""
            <h3>Season 1 720p</h3>
            <a href="https://vegamoviesgoat.com/a">G-Direct</a>
            <a href="https://vegamoviesgoat.com/a">Mirror</a>
            <a href="https://vegamoviesgoat.com.example/ad">Ad</a>
            <h5>1080p</h5><a href="https://vegamoviesgoat.com/b">Download</a>
            <h3>More titles</h3><a href="https://vegamoviesgoat.com/c">Related</a>
        """)
        assertEquals(listOf("Season 1 720p", "1080p"), VegaMovies9Client.parseLinks(doc).map { it.title })
    }
}
