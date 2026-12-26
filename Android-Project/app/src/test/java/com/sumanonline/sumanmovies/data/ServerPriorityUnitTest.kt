package com.sumanonline.sumanmovies.data

import com.sumanonline.sumanmovies.data.models.ContentCategory
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ServerAvailability
import com.sumanonline.sumanmovies.data.models.ServerState
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.data.models.preferredAvailableServer
import com.sumanonline.sumanmovies.data.models.resolveContentCategory
import com.sumanonline.sumanmovies.data.models.sortedByAvailability
import org.junit.Assert.assertEquals
import org.junit.Test

class ServerPriorityUnitTest {
    @Test fun allMoviesHubAppearsOnceInEveryCatalog() {
        for (category in ContentCategory.entries) {
            for (hasReAnime in listOf(false, true)) {
                val servers = StreamingServer.getAvailableServers(category, hasReAnime)
                assertEquals(1, servers.count { it == StreamingServer.ALLMOVIESHUB })
            }
        }
    }


    @Test
    fun resolveContentCategoryIdentifiesStandardAnimeAndKDrama() {
        assertEquals(
            ContentCategory.STANDARD,
            resolveContentCategory("Inception", MediaType.MOVIE, listOf("Action", "Sci-Fi"), "27205", "en", listOf("US"))
        )
        assertEquals(
            ContentCategory.ANIME,
            resolveContentCategory("Solo Leveling", MediaType.SERIES, listOf("Animation", "Action"), "127532", "ja", listOf("JP"))
        )
        assertEquals(
            ContentCategory.K_DRAMA,
            resolveContentCategory("Study Group", MediaType.SERIES, listOf("Drama", "Action"), "250000", "ko", listOf("KR"))
        )
        assertEquals(
            ContentCategory.STANDARD,
            resolveContentCategory("The Untamed", MediaType.DRAMA, listOf("Drama"), "90000", "zh", listOf("CN"))
        )
    }

    @Test
    fun standardContentPrioritizesPlay4UThenMovieBox() {
        val servers = StreamingServer.getAvailableServers(ContentCategory.STANDARD)
        assertEquals(StreamingServer.PLAY4U, servers[0])
        assertEquals(StreamingServer.MOVIEBOX, servers[1])
    }

    @Test
    fun animeContentPrioritizesReAnimeThenXanimeThenMovieBox() {
        val servers = StreamingServer.getAvailableServers(ContentCategory.ANIME)
        assertEquals(StreamingServer.REANIME, servers[0])
        assertEquals(StreamingServer.XANIME, servers[1])
        assertEquals(StreamingServer.MOVIEBOX, servers[2])

        val states = mapOf(
            StreamingServer.PLAY4U to ServerState(StreamingServer.PLAY4U, ServerAvailability.AVAILABLE),
            StreamingServer.MOVIEBOX to ServerState(StreamingServer.MOVIEBOX, ServerAvailability.AVAILABLE),
            StreamingServer.XANIME to ServerState(StreamingServer.XANIME, ServerAvailability.AVAILABLE),
            StreamingServer.REANIME to ServerState(StreamingServer.REANIME, ServerAvailability.AVAILABLE)
        )
        assertEquals(StreamingServer.REANIME, servers.preferredAvailableServer(states))
        val sorted = servers.sortedByAvailability(states)
        assertEquals(StreamingServer.REANIME, sorted[0])
        assertEquals(StreamingServer.XANIME, sorted[1])
        assertEquals(StreamingServer.MOVIEBOX, sorted[2])
        assertEquals(StreamingServer.PLAY4U, sorted[3])
    }

    @Test
    fun kDramaGivesPlay4UTopPriorityWhenAvailableElseKmdlMovieBoxDramachi() {
        val servers = StreamingServer.getAvailableServers(ContentCategory.K_DRAMA)

        val play4UOnlineStates = mapOf(
            StreamingServer.PLAY4U to ServerState(StreamingServer.PLAY4U, ServerAvailability.AVAILABLE),
            StreamingServer.KMDL to ServerState(StreamingServer.KMDL, ServerAvailability.AVAILABLE),
            StreamingServer.MOVIEBOX to ServerState(StreamingServer.MOVIEBOX, ServerAvailability.AVAILABLE),
            StreamingServer.DRAMACHI to ServerState(StreamingServer.DRAMACHI, ServerAvailability.AVAILABLE)
        )
        assertEquals(StreamingServer.PLAY4U, servers.preferredAvailableServer(play4UOnlineStates))
        val withPlay4U = servers.sortedByAvailability(play4UOnlineStates)
        assertEquals(StreamingServer.PLAY4U, withPlay4U[0])
        assertEquals(StreamingServer.KMDL, withPlay4U[1])
        assertEquals(StreamingServer.MOVIEBOX, withPlay4U[2])
        assertEquals(StreamingServer.DRAMACHI, withPlay4U[3])

        val play4UOfflineStates = mapOf(
            StreamingServer.PLAY4U to ServerState(StreamingServer.PLAY4U, ServerAvailability.NOT_FOUND),
            StreamingServer.KMDL to ServerState(StreamingServer.KMDL, ServerAvailability.AVAILABLE),
            StreamingServer.MOVIEBOX to ServerState(StreamingServer.MOVIEBOX, ServerAvailability.AVAILABLE),
            StreamingServer.DRAMACHI to ServerState(StreamingServer.DRAMACHI, ServerAvailability.AVAILABLE)
        )
        assertEquals(StreamingServer.KMDL, servers.preferredAvailableServer(play4UOfflineStates))
        val withoutPlay4U = servers.sortedByAvailability(play4UOfflineStates)
        assertEquals(StreamingServer.KMDL, withoutPlay4U[0])
        assertEquals(StreamingServer.MOVIEBOX, withoutPlay4U[1])
        assertEquals(StreamingServer.DRAMACHI, withoutPlay4U[2])
    }
}
