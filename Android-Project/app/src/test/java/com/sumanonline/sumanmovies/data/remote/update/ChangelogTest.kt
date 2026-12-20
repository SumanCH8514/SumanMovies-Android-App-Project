package com.sumanonline.sumanmovies.data.remote.update

import android.content.SharedPreferences
import com.sumanonline.sumanmovies.ui.components.ReleaseNoteBlock
import com.sumanonline.sumanmovies.ui.components.parseReleaseNotesBlocks
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import org.mockito.Mockito.*

class ChangelogTest {
    private val prefs = mock(SharedPreferences::class.java)
    private fun manager(json: String, code: Int = 200): AppUpdateManager {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            assertTrue(chain.request().url.encodedPath.endsWith("/releases/tags/v1.2.8"))
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .message("test").code(code).body(json.toResponseBody()).build()
        }.build()
        return AppUpdateManager(client)
    }

    @Test fun installedReleaseIsFormattedAndSaved() = runBlocking {
        val editor = mock(SharedPreferences.Editor::class.java, RETURNS_SELF)
        `when`(prefs.edit()).thenReturn(editor)
        val result = manager("""{"tag_name":"v1.2.8","body":"### Added\n- **New** feature"}""")
            .changelog("1.2.8", prefs)
        assertEquals(listOf(ReleaseNoteBlock.Heading("Added", 3),
            ReleaseNoteBlock.Bullet("**New** feature", 0)), parseReleaseNotesBlocks(result.notes!!))
        verify(editor).putString("tag", "v1.2.8")
        verify(editor).apply()
    }

    @Test fun ignoresOtherVersionsAndHandlesMissingNotes() = runBlocking {
        `when`(prefs.getString("notes", null)).thenReturn("Older release")
        `when`(prefs.getString("tag", null)).thenReturn("v1.2.7")
        val wrong = manager("""{"tag_name":"v1.2.9","body":"Newer release"}""").changelog("1.2.8", prefs)
        assertNull(wrong.notes)
        assertTrue(wrong.canRetry)
        assertNotNull(manager("", 404).changelog("1.2.8", prefs).message)
        assertNull(manager("""{"tag_name":"v1.2.8","body":null}""").changelog("1.2.8", prefs).notes)
    }

    @Test fun staleNotesSurviveErrorsAndFreshNotesSkipNetwork() = runBlocking {
        `when`(prefs.getString("notes", null)).thenReturn("Saved")
        `when`(prefs.getString("tag", null)).thenReturn("v1.2.8")
        val failed = manager("", 503).changelog("1.2.8", prefs)
        assertEquals("Saved", failed.notes)
        assertTrue(failed.canRetry)
        `when`(prefs.getLong("updated", 0L)).thenReturn(System.currentTimeMillis())
        assertEquals(Changelog("Saved"), manager("", 503).changelog("1.2.8", prefs))
    }
}
