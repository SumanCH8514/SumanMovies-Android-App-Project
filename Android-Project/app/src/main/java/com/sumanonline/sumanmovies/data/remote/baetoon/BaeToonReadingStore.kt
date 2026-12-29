package com.sumanonline.sumanmovies.data.remote.baetoon

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class BaeToonBookmark(
    val seriesSlugPath: String,
    val title: String,
    val coverUrl: String? = null,
    val status: String? = null,
    val savedAt: Long = 0L,
    val provider: String = "baetoon"
)

data class BaeToonReadingProgress(
    val seriesSlugPath: String,
    val title: String,
    val coverUrl: String?,
    val lastChapterId: String,
    val lastChapterLabel: String,
    val lastPageIndex: Int,
    val totalPages: Int,
    val updatedAt: Long
) {
    val percent: Int
        get() = if (totalPages > 0) (((lastPageIndex + 1).toFloat() / totalPages) * 100f).toInt().coerceIn(0, 100) else 0
}

class BaeToonReadingStore(
    context: Context,
    prefsName: String = "baetoon_reader_prefs",
    private val providerId: String = "baetoon"
) {
    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    fun getContinueReading(): List<BaeToonReadingProgress> {
        val raw = prefs.getString("continue_reading", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        BaeToonReadingProgress(
                            seriesSlugPath = o.optString("seriesSlugPath"),
                            title = o.optString("title"),
                            coverUrl = o.optString("coverUrl").takeIf { it.isNotBlank() },
                            lastChapterId = o.optString("lastChapterId"),
                            lastChapterLabel = o.optString("lastChapterLabel"),
                            lastPageIndex = o.optInt("lastPageIndex", 0),
                            totalPages = o.optInt("totalPages", 0),
                            updatedAt = o.optLong("updatedAt", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.updatedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveProgress(entry: BaeToonReadingProgress) {
        val existing = getContinueReading().filterNot { it.seriesSlugPath == entry.seriesSlugPath }.toMutableList()
        existing.add(0, entry)
        val trimmed = existing.take(20)
        val arr = JSONArray()
        trimmed.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("seriesSlugPath", item.seriesSlugPath)
                    put("title", item.title)
                    put("coverUrl", item.coverUrl.orEmpty())
                    put("lastChapterId", item.lastChapterId)
                    put("lastChapterLabel", item.lastChapterLabel)
                    put("lastPageIndex", item.lastPageIndex)
                    put("totalPages", item.totalPages)
                    put("updatedAt", item.updatedAt)
                }
            )
        }
        val readSet = getReadChapterIds().toMutableSet()
        if (entry.lastPageIndex + 1 >= entry.totalPages) readSet.add(entry.lastChapterId)
        prefs.edit()
            .putInt("page:" + entry.lastChapterId, entry.lastPageIndex)
            .putString("continue_reading", arr.toString())
            .putStringSet("read_chapters", readSet)
            .apply()
    }

    fun pageFor(id: String): Int = prefs.getInt("page:" + id, -1).takeIf { it >= 0 }
        ?: getContinueReading().firstOrNull { it.lastChapterId == id }?.lastPageIndex ?: 0

    fun getReadChapterIds(): Set<String> {
        return prefs.getStringSet("read_chapters", emptySet())?.toSet() ?: emptySet()
    }

    fun getBookmarks(): Set<String> {
        return prefs.getStringSet("bookmarks", emptySet())?.toSet() ?: emptySet()
    }

    fun getBookmarkItems(): List<BaeToonBookmark> {
        val slugs = getBookmarks()
        val raw = prefs.getString("bookmark_items", "[]") ?: "[]"
        val stored = mutableMapOf<String, BaeToonBookmark>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val path = o.optString("seriesSlugPath").trim()
                if (path.isNotBlank()) {
                    stored[path] = BaeToonBookmark(
                        seriesSlugPath = path,
                        title = o.optString("title").ifBlank { titleFromSlug(path) },
                        coverUrl = o.optString("coverUrl").takeIf { it.isNotBlank() },
                        status = o.optString("status").takeIf { it.isNotBlank() },
                        savedAt = o.optLong("savedAt", 0L),
                        provider = providerId
                    )
                }
            }
        }
        val progressBySlug = getContinueReading().associateBy { it.seriesSlugPath }
        return slugs.map { path ->
            stored[path] ?: progressBySlug[path]?.let { p ->
                BaeToonBookmark(
                    seriesSlugPath = path,
                    title = p.title.ifBlank { titleFromSlug(path) },
                    coverUrl = p.coverUrl,
                    savedAt = p.updatedAt,
                    provider = providerId
                )
            } ?: BaeToonBookmark(
                seriesSlugPath = path,
                title = titleFromSlug(path),
                provider = providerId
            )
        }.sortedByDescending { it.savedAt }
    }

    private fun saveBookmarkItems(items: List<BaeToonBookmark>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("seriesSlugPath", item.seriesSlugPath)
                    put("title", item.title)
                    put("coverUrl", item.coverUrl.orEmpty())
                    put("status", item.status.orEmpty())
                    put("savedAt", item.savedAt)
                }
            )
        }
        prefs.edit().putString("bookmark_items", arr.toString()).apply()
    }

    fun upsertBookmarkMeta(seriesSlugPath: String, title: String, coverUrl: String?, status: String? = null) {
        if (!getBookmarks().contains(seriesSlugPath)) return
        val current = getBookmarkItems().filterNot { it.seriesSlugPath == seriesSlugPath }.toMutableList()
        current.add(
            0,
            BaeToonBookmark(
                seriesSlugPath = seriesSlugPath,
                title = title.ifBlank { titleFromSlug(seriesSlugPath) },
                coverUrl = coverUrl,
                status = status,
                savedAt = System.currentTimeMillis()
            )
        )
        saveBookmarkItems(current)
    }

    fun toggleBookmark(
        seriesSlugPath: String,
        title: String? = null,
        coverUrl: String? = null,
        status: String? = null
    ): Boolean {
        val set = getBookmarks().toMutableSet()
        val added = if (set.contains(seriesSlugPath)) {
            set.remove(seriesSlugPath)
            false
        } else {
            set.add(seriesSlugPath)
            true
        }
        prefs.edit().putStringSet("bookmarks", set).apply()
        val items = getBookmarkItems().filterNot { it.seriesSlugPath == seriesSlugPath }.toMutableList()
        if (added) {
            items.add(
                0,
                BaeToonBookmark(
                    seriesSlugPath = seriesSlugPath,
                    title = title?.takeIf { it.isNotBlank() } ?: titleFromSlug(seriesSlugPath),
                    coverUrl = coverUrl,
                    status = status,
                    savedAt = System.currentTimeMillis()
                )
            )
        }
        saveBookmarkItems(items)
        return added
    }

    private fun titleFromSlug(slugPath: String): String {
        val slug = slugPath.trimEnd('/').substringAfterLast('/')
            .replace(Regex("-[a-f0-9]{16,32}$"), "")
        return slug.split("-")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
            .ifBlank { slug }
    }
}
