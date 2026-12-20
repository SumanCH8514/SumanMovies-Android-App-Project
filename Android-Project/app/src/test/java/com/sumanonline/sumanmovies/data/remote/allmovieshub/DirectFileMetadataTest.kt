package com.sumanonline.sumanmovies.data.remote.allmovieshub

import org.junit.Assert.*
import org.junit.Test

class DirectFileMetadataTest {
    @Test fun rangeReportsWholeFileEvenAboveFourGiB() {
        val size = DirectFileProbe.byteCount(206, "bytes 0-0/6415215967", "1")
        assertEquals(6415215967L, size)
        assertEquals("5.97 GiB", DirectFileMetadata(null, size).size)
        assertNull(DirectFileProbe.byteCount(206, "bytes 0-0/*", "1"))
        assertNull(DirectFileProbe.byteCount(403, null, "1024"))
        assertEquals(4343817756L, DirectFileProbe.byteCount(200, null, "4343817756"))
    }

    @Test fun filenamesPreserveReleaseDetailsAndPreferUtf8() {
        val filename = "Sample.2026.V2.1080p.CAMRip.HIN.DUB.AllMoviesHub.mp4"
        assertEquals(filename, DirectFileProbe.filename("attachment; filename=\"$filename\""))
        assertEquals("A+B film.mkv", DirectFileProbe.filename(
            "attachment; filename=old.mkv; filename*=UTF-8''A+B%20film.mkv"))
        assertEquals("A;B.mp4", DirectFileProbe.filename("attachment; filename=\"A;B.mp4\""))
        assertNull(DirectFileProbe.hint("https://example.org/123/video.mp4"))
    }
}
