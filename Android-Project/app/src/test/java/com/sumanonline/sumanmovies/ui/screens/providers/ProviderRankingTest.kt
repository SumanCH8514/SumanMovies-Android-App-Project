package com.sumanonline.sumanmovies.ui.screens.providers

import org.junit.Assert.assertEquals
import org.junit.Test

class ProviderRankingTest {
    private val providers = listOf("play4u", "moviebox", "reanime", "iptv")

    @Test fun freshInstallKeepsOriginalOrder() {
        val ranking = ProviderRanking(emptyMap<String, Long>())
        assertEquals(providers, ranking.providers(providers) { it })
        assertEquals(listOf("All", "Movies", "Anime"), ranking.filters(listOf("Movies", "Anime")))
    }

    @Test fun highestFirstWithStableTiesAndUnusedLast() {
        val ranking = ProviderRanking(mapOf(
            "provider:moviebox" to 2L, "provider:iptv" to 2L,
            "provider:reanime" to 9L, "provider:hidden" to 100L
        ))
        assertEquals(listOf("reanime", "moviebox", "iptv", "play4u"), ranking.providers(providers) { it })
    }

    @Test fun filtersRankIndependentlyAndRespectHiddenCategories() {
        val ranking = ProviderRanking(mapOf(
            "filter:Anime" to 7L, "filter:18+" to 12L, "provider:Movies" to 20L
        ))
        assertEquals(listOf("All", "Anime", "Movies"), ranking.filters(listOf("Movies", "Anime")))
        assertEquals(listOf("All", "18+", "Anime", "Movies"), ranking.filters(listOf("Movies", "Anime", "18+")))
    }
}
