package com.sumanonline.sumanmovies.data.download

import com.sumanonline.sumanmovies.data.remote.downloader.ResolvedMusicMetadata
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.Charset

object Mp3MetadataTagger {
    private val UTF16_LE = Charset.forName("UTF-16LE")
    private val ISO_8859_1 = Charsets.ISO_8859_1
    private val LRC_LINE_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?\](.*)""")

    fun writeTags(mp3File: File, metadata: ResolvedMusicMetadata): Boolean {
        if (!mp3File.exists() || mp3File.length() < 128L) return false
        val audioOffset = detectMp3AudioOffset(mp3File) ?: return false
        val tagBytes = buildId3v23Tag(metadata)
        val tempFile = File(mp3File.parentFile, ".${mp3File.name}.tagtmp")
        return try {
            FileOutputStream(tempFile).use { out ->
                out.write(tagBytes)
                FileInputStream(mp3File).use { input ->
                    var toSkip = audioOffset
                    while (toSkip > 0L) {
                        val skipped = input.skip(toSkip)
                        if (skipped <= 0L) break
                        toSkip -= skipped
                    }
                    val buffer = ByteArray(64 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        out.write(buffer, 0, read)
                    }
                }
            }
            if (tempFile.exists() && tempFile.length() > tagBytes.size) {
                mp3File.delete()
                val renamed = tempFile.renameTo(mp3File)
                if (!renamed) {
                    tempFile.copyTo(mp3File, overwrite = true)
                    tempFile.delete()
                }
                if (!metadata.syncedLyrics.isNullOrBlank()) {
                    writeLrcSidecar(mp3File, metadata.syncedLyrics)
                }
                true
            } else {
                tempFile.delete()
                false
            }
        } catch (_: Exception) {
            try { tempFile.delete() } catch (_: Exception) {}
            false
        }
    }

    private fun writeLrcSidecar(mp3File: File, syncedLyrics: String) {
        try {
            val baseName = mp3File.name.removeSuffix(".mp3").removeSuffix(".MP3")
            val lrcFile = File(mp3File.parentFile, "$baseName.lrc")
            lrcFile.writeText(syncedLyrics, Charsets.UTF_8)
        } catch (_: Exception) {}
    }

    private fun detectMp3AudioOffset(file: File): Long? {
        return try {
            val header = ByteArray(10)
            FileInputStream(file).use { input ->
                val count = input.read(header)
                if (count < 10) return null
                if (header[0] == 'I'.code.toByte() &&
                    header[1] == 'D'.code.toByte() &&
                    header[2] == '3'.code.toByte()
                ) {
                    val flags = header[5].toInt() and 0xFF
                    val tagSize = readSyncSafeInt(header, 6)
                    val footerSize = if ((flags and 0x10) != 0) 10L else 0L
                    val offset = 10L + tagSize.toLong() + footerSize
                    if (offset in 10L until file.length()) offset else 0L
                } else {
                    val b0 = header[0].toInt() and 0xFF
                    val b1 = header[1].toInt() and 0xFF
                    if (b0 == 0xFF && (b1 and 0xE0) == 0xE0) 0L else null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private const val DEFAULT_TAG_VALUE = "SumanOnline.Com"
    private const val DEFAULT_COMMENT_VALUE = "this song is downloaded from Songs.SumanOnline.Com through SumanMovies App"
    private const val DEFAULT_URL_VALUE = "https://Songs.SumanOnline.Com"

    private fun buildId3v23Tag(meta: ResolvedMusicMetadata): ByteArray {
        val frames = ByteArrayOutputStream()

        addTextFrame(frames, "TIT2", meta.title)
        addTextFrame(frames, "TPE1", meta.artist)
        addTextFrame(frames, "TALB", meta.album)
        addTextFrame(frames, "TYER", meta.year)
        addTextFrame(frames, "TRCK", meta.trackNumber)
        addTextFrame(frames, "TPOS", meta.discNumber)

        addTextFrame(frames, "TPE2", DEFAULT_TAG_VALUE)
        addTextFrame(frames, "TCOM", DEFAULT_TAG_VALUE)
        addTextFrame(frames, "TEXT", DEFAULT_TAG_VALUE)
        addTextFrame(frames, "TCON", DEFAULT_TAG_VALUE)
        addTextFrame(frames, "TPUB", DEFAULT_TAG_VALUE)
        addTextFrame(frames, "TCOP", DEFAULT_TAG_VALUE)
        addTextFrame(frames, "TENC", DEFAULT_TAG_VALUE)
        addTextFrame(frames, "TOPE", DEFAULT_TAG_VALUE)
        addTextFrame(frames, "TOAL", DEFAULT_TAG_VALUE)
        addTextFrame(frames, "TOLY", DEFAULT_TAG_VALUE)
        addTextFrame(frames, "TIT1", DEFAULT_TAG_VALUE)
        addTextFrame(frames, "TIT3", DEFAULT_TAG_VALUE)
        addTextFrame(frames, "TSRC", DEFAULT_TAG_VALUE)
        addUrlFrame(frames, "WOAF", DEFAULT_URL_VALUE)
        addUrlFrame(frames, "WOAR", DEFAULT_URL_VALUE)
        addUrlFrame(frames, "WPUB", DEFAULT_URL_VALUE)
        addCommentFrame(frames, DEFAULT_COMMENT_VALUE)

        val plain = meta.plainLyrics
        if (!plain.isNullOrBlank()) {
            addUsltFrame(frames, plain)
        }

        val synced = meta.syncedLyrics
        if (!synced.isNullOrBlank()) {
            addSyltFrame(frames, synced)
        }

        val art = meta.artworkBytes
        if (art != null && art.isNotEmpty()) {
            addApicFrame(frames, art)
        }

        val body = frames.toByteArray()
        val header = ByteArray(10)
        header[0] = 'I'.code.toByte()
        header[1] = 'D'.code.toByte()
        header[2] = '3'.code.toByte()
        header[3] = 3
        header[4] = 0
        header[5] = 0
        writeSyncSafeInt(header, 6, body.size)

        val out = ByteArrayOutputStream(header.size + body.size)
        out.write(header)
        out.write(body)
        return out.toByteArray()
    }

    private fun addTextFrame(out: ByteArrayOutputStream, frameId: String, value: String) {
        if (value.isBlank()) return
        val payload = ByteArrayOutputStream()
        payload.write(0x01)
        payload.write(encodeUtf16WithBom(value))
        writeFrame(out, frameId, payload.toByteArray())
    }

    private fun addCommentFrame(out: ByteArrayOutputStream, comment: String) {
        if (comment.isBlank()) return
        val payload = ByteArrayOutputStream()
        payload.write(0x01)
        payload.write("eng".toByteArray(ISO_8859_1))
        payload.write(byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0x00, 0x00))
        payload.write(encodeUtf16WithBom(comment))
        writeFrame(out, "COMM", payload.toByteArray())
    }

    private fun addUrlFrame(out: ByteArrayOutputStream, frameId: String, url: String) {
        if (url.isBlank()) return
        writeFrame(out, frameId, url.toByteArray(ISO_8859_1))
    }

    private fun addUsltFrame(out: ByteArrayOutputStream, lyrics: String) {
        val payload = ByteArrayOutputStream()
        payload.write(0x01)
        payload.write("eng".toByteArray(ISO_8859_1))
        payload.write(byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0x00, 0x00))
        payload.write(encodeUtf16WithBom(lyrics))
        writeFrame(out, "USLT", payload.toByteArray())
    }

    private fun addSyltFrame(out: ByteArrayOutputStream, lrc: String) {
        val entries = parseLrcEntries(lrc)
        if (entries.isEmpty()) return
        val payload = ByteArrayOutputStream()
        payload.write(0x01)
        payload.write("eng".toByteArray(ISO_8859_1))
        payload.write(0x02)
        payload.write(0x01)
        payload.write(byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0x00, 0x00))
        for ((ms, text) in entries) {
            payload.write(encodeUtf16WithBom(text))
            payload.write(byteArrayOf(0x00, 0x00))
            payload.write(byteArrayOf(
                ((ms ushr 24) and 0xFF).toByte(),
                ((ms ushr 16) and 0xFF).toByte(),
                ((ms ushr 8) and 0xFF).toByte(),
                (ms and 0xFF).toByte()
            ))
        }
        writeFrame(out, "SYLT", payload.toByteArray())
    }

    private fun addApicFrame(out: ByteArrayOutputStream, jpegBytes: ByteArray) {
        val payload = ByteArrayOutputStream(jpegBytes.size + 32)
        payload.write(0x00)
        payload.write("image/jpeg".toByteArray(ISO_8859_1))
        payload.write(0x00)
        payload.write(0x03)
        payload.write(0x00)
        payload.write(jpegBytes)
        writeFrame(out, "APIC", payload.toByteArray())
    }

    private fun parseLrcEntries(lrc: String): List<Pair<Long, String>> {
        val list = mutableListOf<Pair<Long, String>>()
        for (rawLine in lrc.lines()) {
            val match = LRC_LINE_REGEX.find(rawLine.trim()) ?: continue
            val min = match.groupValues[1].toLongOrNull() ?: continue
            val sec = match.groupValues[2].toLongOrNull() ?: continue
            val fracRaw = match.groupValues[3]
            val msPart = when (fracRaw.length) {
                0 -> 0L
                1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                else -> fracRaw.take(3).toLongOrNull() ?: 0L
            }
            val totalMs = min * 60_000L + sec * 1_000L + msPart
            val lyricText = match.groupValues[4].trim()
            list.add(totalMs to lyricText)
        }
        return list.sortedBy { it.first }
    }

    private fun encodeUtf16WithBom(text: String): ByteArray {
        val raw = text.toByteArray(UTF16_LE)
        val out = ByteArray(2 + raw.size)
        out[0] = 0xFF.toByte()
        out[1] = 0xFE.toByte()
        System.arraycopy(raw, 0, out, 2, raw.size)
        return out
    }

    private fun writeFrame(out: ByteArrayOutputStream, frameId: String, payload: ByteArray) {
        val idBytes = frameId.toByteArray(ISO_8859_1)
        out.write(idBytes, 0, 4)
        out.write(byteArrayOf(
            ((payload.size ushr 24) and 0xFF).toByte(),
            ((payload.size ushr 16) and 0xFF).toByte(),
            ((payload.size ushr 8) and 0xFF).toByte(),
            (payload.size and 0xFF).toByte()
        ))
        out.write(byteArrayOf(0x00, 0x00))
        out.write(payload)
    }

    private fun readSyncSafeInt(data: ByteArray, offset: Int): Int {
        return ((data[offset].toInt() and 0x7F) shl 21) or
            ((data[offset + 1].toInt() and 0x7F) shl 14) or
            ((data[offset + 2].toInt() and 0x7F) shl 7) or
            (data[offset + 3].toInt() and 0x7F)
    }

    private fun writeSyncSafeInt(data: ByteArray, offset: Int, value: Int) {
        data[offset] = ((value ushr 21) and 0x7F).toByte()
        data[offset + 1] = ((value ushr 14) and 0x7F).toByte()
        data[offset + 2] = ((value ushr 7) and 0x7F).toByte()
        data[offset + 3] = (value and 0x7F).toByte()
    }
}
