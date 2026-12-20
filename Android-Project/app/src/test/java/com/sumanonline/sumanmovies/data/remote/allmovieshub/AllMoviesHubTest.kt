package com.sumanonline.sumanmovies.data.remote.allmovieshub

import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.withoutAllMoviesHubTag
import org.jsoup.Jsoup
import com.sumanonline.sumanmovies.ui.screens.allmovieshub.AllMoviesFilters
import org.junit.Assert.*
import org.junit.Test

class AllMoviesHubTest {
    @Test fun displayNamesOnlyRemoveTheProviderToken() {
        assertEquals("Avengers.Doomsday.2026.V2.1080p.CAMRip.HIN.DUB.mp4",
            withoutAllMoviesHubTag("Avengers.Doomsday.2026.V2.1080p.CAMRip.HIN.DUB.AllMoviesHub.mp4"))
        assertEquals("Title.1080p.mkv", withoutAllMoviesHubTag("(AllMoviesHub).Title.1080p.mkv"))
        assertEquals("Title.x265.mkv", withoutAllMoviesHubTag("Title.x265-ALLMOVIESHUB.mkv"))
        assertEquals("MyAllMoviesHubFilm.mp4", withoutAllMoviesHubTag("MyAllMoviesHubFilm.mp4"))
    }

    @Test fun externalSearchChecksYearTypeAndSeason() {
        val film = MediaItem("allmovieshub:1-test.html", title = "Dune", year = "2021")
        val show = film.copy(id = "allmovieshub:2-test.html", mediaType = MediaType.SERIES, overview = "Dune Season 2")
        val results = listOf(film, show, film.copy(id = "allmovieshub:3-test.html", year = "1984"))
        assertEquals(film, AllMoviesHubClient.matchListing(results, "Dune", "2021", 0))
        assertEquals(show, AllMoviesHubClient.matchListing(results, "Dune - S02E03", "2021", 2))
        assertNull(AllMoviesHubClient.matchListing(results, "Dune", "2021", 1))
        assertNull(AllMoviesHubClient.matchListing(results, "Dune", null, 0))
        assertNull(AllMoviesHubClient.matchListing(results, "Dune Part Two", "2021", 0))
    }

    @Test fun scriptAloneDoesNotIdentifyAPlayerOrEpisode() {
        val doc = Jsoup.parse("""<script src="/embed/bd-photos-player.js?v=56"></script>""")
        assertFalse(AllMoviesHls.hasPlayer(doc))
        doc.body().append("""<script>window.DLE_IMDB_ID="tt21357150";</script>""")
        assertEquals("tt21357150", AllMoviesHls.embeddedId(doc))
        assertNull(AllMoviesHls.playerScope(doc, 2, 3))
        doc.body().append("""<div data-season="2" data-episode="3"></div>""")
        assertNotNull(AllMoviesHls.playerScope(doc, 2, 3))
        assertNull(AllMoviesHls.playerScope(doc, 2, 4))
    }

    @Test fun masterPreservesAlternateAudioAndHeaders() {
        val url = "https://example.org/master.m3u8"
        val headers = mapOf("Referer" to "https://example.org/play/")
        val body = """
            #EXTM3U
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="dub",NAME="Hindi",URI="hi.m3u8"
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="dub",NAME="English",URI="en.m3u8"
            #EXT-X-STREAM-INF:BANDWIDTH=1000000,RESOLUTION=1280x720,AUDIO="dub"
            stream.m3u8
        """.trimIndent()
        val source = requireNotNull(AllMoviesHls.manifest(url, body, headers))
        assertEquals("Hindi, English", source.audioLangs)
        assertEquals(url, source.url)
        assertEquals(headers, source.headers)
        assertEquals("HLS", source.format)
        assertFalse(source.directFile)
    }

    @Test fun rejectsErrorPagesAndIncompletePlaylists() {
        listOf("11", "<html>Not found</html>", "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=42").forEach {
            assertNull(AllMoviesHls.manifest("https://example.org/index.m3u8", it, emptyMap()))
        }
    }

    @Test fun playerAndMenuFollowTheConfiguredCatalogHost() {
        val html = """
            <a href="https://catalog.example/english/">English</a>
            <video src="https://catalog.example/master.m3u8"></video>
        """
        val original = Jsoup.parse(html, "https://catalog.example/")
        val changed = Jsoup.parse(html, "https://new.example/")
        assertEquals(setOf("english"), AllMoviesHubClient.menuPaths(original))
        assertTrue(AllMoviesHls.hasPlayer(original))
        assertTrue(AllMoviesHubClient.menuPaths(changed).isEmpty())
        assertFalse(AllMoviesHls.hasPlayer(changed))
    }

    @Test fun filterMenusUseOnlySiteCategoriesAndSortYearsNewestFirst() {
        val doc = Jsoup.parse("""
            <a href="/2019/">2019</a><a href="/2025/">2025</a><a href="/2019/">Duplicate</a>
            <a href="/netflix-series/">Shows</a><a href="/netflix-movies/">Film</a>
            <a href="/english/">English</a><a href="/page/2/">Next</a>
            <a href="https://example.org/zee5/">Offsite</a>
        """, "https://catalog.example/")
        val groups = AllMoviesFilters.groups(AllMoviesHubClient.menuPaths(doc))
        assertEquals(listOf("2025", "2019"), groups.getValue("Years").map { it.name })
        assertEquals("English", groups.getValue("Language").single().name)
        assertEquals(listOf("netflix-movies", "netflix-series"),
            groups.getValue("Providers").map { it.filterValue })
        assertEquals("netflix", AllMoviesFilters.logoKey("netflix-series"))
    }

    @Test fun catalogKeepsProviderIdsPostersAndPagination() {
        val card = """<a data-post-id="42" href="/42-sample.html" title="Download Sample (2026) Season 2 720p">
            <img src="/poster.jpg"></a>"""
        val doc = Jsoup.parse(card + card + """<a href="/page/2/">Next</a>""", "https://catalog.example/")
        val (items, more) = AllMoviesHubClient.parseCatalog(doc, 1)
        assertTrue(more)
        val item = items.single()
        assertEquals("allmovieshub:42-sample.html", item.id)
        assertEquals("Sample", item.title)
        assertEquals(MediaType.SERIES, item.mediaType)
        assertEquals("https://catalog.example/poster.jpg", item.posterUrl)
    }

    @Test fun gapsInEpisodesDoNotRenumberFiles() {
        val doc = Jsoup.parse("""
            <a class="ep-row" href="/file/91"><div class="ep-file">Sample.S02E03.x265.mkv</div></a>
            <a class="ep-row" href="/file/92"><div class="ep-name">Episode 5</div></a>
            <a class="ep-row" href="/file/93">Unknown</a>
        """)
        val files = AllMoviesHubClient.episodes(doc, "720p", 2, false)
        assertEquals(listOf(3, 5), files.map { it.episode })
        assertTrue(files.all { it.season == 2 })
        assertTrue(files.first().hevc)
    }

    @Test fun onlyPixelDrainFilesBecomeDownloadUrls() {
        assertEquals("https://pixeldrain.dev/api/file/Ab123?download",
            AllMoviesHubClient.pixelUrl("https://pixeldrain.dev/u/Ab123?embed"))
        assertNull(AllMoviesHubClient.pixelUrl("https://example.org/u/Ab123"))
        assertNull(AllMoviesHubClient.pixelUrl("https://pixeldrain.dev/l/Ab123"))
    }
}
