package com.sumanonline.sumanmovies.data.remote.baetoon

import android.content.Context
import android.graphics.BitmapFactory
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import org.json.JSONObject

class BaeToonOffline(
    context: Context,
    folderName: String = "baetoon",
    private val providerDomainKey: String = "BaeToon"
) {
    private val root = File(context.noBackupFilesDir, folderName)
    private val http = OkHttpClient()
    private val valid = Regex("[A-Za-z0-9_-]{1,150}")
    private val slots = Semaphore(2)

    suspend fun ids() = withContext(Dispatchers.IO) {
        root.listFiles().orEmpty().filter { valid.matches(it.name) && File(it,"info.json").isFile }
            .map { it.name }.toSet()
    }

    suspend fun read(id: String): BaeToonChapterPages? = withContext(Dispatchers.IO) {
        if (!valid.matches(id)) return@withContext null
        val dir = File(root,id)
        runCatching {
            val meta = JSONObject(File(dir,"info.json").readText())
            val files = List(meta.getInt("count")) { File(dir, "$it.img") }
            if (files.isEmpty() || files.any { !it.isFile }) return@runCatching null
            BaeToonChapterPages(id, meta.getString("title"), meta.optString("series"),
                files.map { android.net.Uri.fromFile(it).toString() },
                meta.optString("prev").ifBlank { null }, meta.optString("next").ifBlank { null })
        }.getOrNull()
    }

    suspend fun localSeries(slug: String): BaeToonSeriesDetails? = withContext(Dispatchers.IO) {
        val entries = ids().mapNotNull { id ->
            runCatching {
                val meta = JSONObject(File(File(root, id), "info.json").readText())
                if (meta.optString("series") != slug) return@runCatching null
                meta to BaeToonChapter(id, id, meta.getDouble("number"), meta.getString("label"),
                    source = "Offline", thumbnail = android.net.Uri.fromFile(File(File(root, id), "0.img")).toString())
            }.getOrNull()
        }
        val info = entries.firstOrNull()?.first ?: return@withContext null
        BaeToonSeriesDetails(slug, slug, info.getString("book"), info.optString("cover").ifBlank { null },
            "", "Offline", emptyList(), entries.map { it.second }.sortedByDescending { it.number })
    }

    suspend fun save(data: BaeToonChapterPages, book: BaeToonSeriesDetails, chapter: BaeToonChapter) = slots.withPermit {
        withContext(Dispatchers.IO) {
            val id = data.chapterId
            require(valid.matches(id) && data.pages.isNotEmpty())
            val destination = File(root, id)
            val temp = File(root, ".$id.part")
            temp.deleteRecursively()
            check(temp.mkdirs())
            try {
                data.pages.forEachIndexed { index, url ->
                    ensureActive()
                    val file = File(temp, "$index.img")
                    val origin = ProviderDomainManager.getBaseUrl(providerDomainKey).trimEnd('/')
                    val request = Request.Builder()
                        .url(url)
                        .apply {
                            if (providerDomainKey.equals("BaeToon", ignoreCase = true) && origin.isNotBlank()) {
                                header("Referer", "$origin/")
                                header("Origin", origin)
                            }
                            header(
                                "User-Agent",
                                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                            )
                        }
                        .build()
                    http.newCall(request).execute().use { response ->
                        check(response.isSuccessful)
                        val input = checkNotNull(response.body).byteStream()
                        file.outputStream().use { out -> input.copyTo(out) }
                    }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.path, bounds)
                    check(bounds.outWidth > 0 && bounds.outHeight > 0)
                }
                File(temp,"info.json").writeText(JSONObject()
                    .put("count",data.pages.size).put("title",data.chapterTitle)
                    .put("book", book.title).put("cover", book.coverUrl)
                    .put("number", chapter.number).put("label", chapter.label)
                    .put("series", book.slugPath).put("prev",data.prevChapterUrl)
                    .put("next",data.nextChapterUrl).toString())
                ensureActive()
                check(temp.renameTo(destination))
            } finally {
                temp.deleteRecursively()
            }
        }
    }
}
