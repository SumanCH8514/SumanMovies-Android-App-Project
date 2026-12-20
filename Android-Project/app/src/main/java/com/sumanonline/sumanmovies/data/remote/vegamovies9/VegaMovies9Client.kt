package com.sumanonline.sumanmovies.data.remote.vegamovies9

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.IOException
import java.util.concurrent.TimeUnit

internal object VegaMovies9Client {
    const val prefix = "vegamovies9:"
    private val http = OkHttpClient.Builder().callTimeout(12, TimeUnit.SECONDS).build()
    private val slug = Regex("""\d+-[\w.-]+\.html""")
    private val year = Regex("""\(((?:19|20)\d{2})\)""")
    private val series = Regex("""(?i)\b(?:season|series|s\d{1,2}(?:e\d+)?)\b""")
    private val suffix = Regex("""(?i)\s+(?:\((?:19|20)\d{2}\)|\(?season\s*\d+|s\d{1,2}\b|(?:480|720|1080|2160)p\b|(?:multi|dual) audio\b).*""")
    private val quality = Regex("""(?i)\b(?:480p|720p|1080p|2160p|4k)\b""")
    private val languages = "Hindi English Japanese Korean Tamil Telugu Malayalam Kannada Bengali Marathi Punjabi Gujarati Spanish French German Chinese Thai".split(" ")
    val platforms = linkedMapOf("nf" to "Netflix", "amzn" to "Prime Video", "jhs" to "JioHotstar", "crunchyroll" to "Crunchyroll")

    data class Entry(val item: MediaItem, val tags: Set<String>)
    data class Page(val entries: List<Entry>, val years: Set<String>, val more: Boolean)
    data class Link(val title: String, val label: String, val url: String)

    suspend fun base(): HttpUrl {
        val key = "VegaMovies9"
        ProviderDomainManager.syncIfNeeded(force = ProviderDomainManager.getBaseUrl(key).isBlank())
        return ProviderDomainManager.getBaseUrl(key, keepTrailingSlash = true).toHttpUrlOrNull()
            ?.takeIf { it.isHttps && it.username.isEmpty() && it.password.isEmpty() }
            ?: throw IOException("VegaMovies9 is not configured. Please refresh later.")
    }

    private fun read(url: HttpUrl): Document {
        val request = Request.Builder().url(url).build()
        return http.newCall(request).execute().use { response ->
            if (response.header("cf-mitigated") == "challenge" || response.code == 403)
                throw IOException("VegaMovies9 requires browser verification. Please try again later.")
            if (response.code == 429) throw IOException("VegaMovies9 is busy. Please try again later.")
            if (!response.isSuccessful) throw IOException("VegaMovies9 returned HTTP " + response.code)
            Jsoup.parse(response.body?.string().orEmpty(), response.request.url.toString())
        }
    }

    suspend fun page(base: HttpUrl, number: Int, year: String?): Page = withContext(Dispatchers.IO) {
        val url = base.newBuilder().apply {
            if (year != null) addPathSegment("movies-by-year").addPathSegment(year)
            if (number > 1) addPathSegment("page").addPathSegment(number.toString())
        }.build()
        val doc = read(url)
        currentCoroutineContext().ensureActive()
        parse(doc, number)
    }

    internal fun parse(doc: Document, number: Int): Page {
        val host = doc.location().toHttpUrlOrNull()?.host
        val entries = doc.select("a[data-post-id][title][href]").mapNotNull { a ->
            val url = a.absUrl("href").toHttpUrlOrNull() ?: return@mapNotNull null
            val path = url.encodedPath.trim('/')
            if (url.host != host || !slug.matches(path)) return@mapNotNull null
            val raw = a.attr("title").trim()
            val title = raw.replace(suffix, "").trim().ifEmpty { raw }
            val categories = a.closest("article")?.classNames().orEmpty()
            val isSeries = categories.any { it.endsWith("-series") } ||
                (!raw.contains("Full Movie", true) && series.containsMatchIn(raw.removePrefix(title)))
            val tags = buildSet {
                platforms.keys.filter { "category-$it" in categories }.forEach { add("provider:$it") }
                val metadata = raw.removePrefix(title)
                languages.filter { metadata.contains(it, true) || "category-" + it.lowercase() in categories }
                    .forEach { add("lang:$it") }
                if (metadata.contains("Dual Audio", true)) add("lang:Dual Audio")
                if (metadata.contains("Multi Audio", true)) add("lang:Multi Audio")
            }
            Entry(MediaItem(
                id = prefix + path, title = title, overview = raw, provider = "vegamovies9",
                year = year.find(raw)?.groupValues?.get(1),
                mediaType = if (isSeries) MediaType.SERIES else MediaType.MOVIE,
                posterUrl = a.selectFirst("img")?.absUrl("src")
            ), tags)
        }.distinctBy { it.item.id }
        val paths = doc.select("a[href]").mapNotNull { a ->
            a.absUrl("href").toHttpUrlOrNull()?.takeIf { it.host == host }?.encodedPath?.trim('/')
        }
        val years = paths.filter { it.matches(Regex("movies-by-year/(19|20)[0-9]{2}")) }
            .map { it.substringAfterLast('/') }.toSet()
        return Page(entries, years, paths.any { it.endsWith("page/" + (number + 1)) })
    }

    suspend fun links(item: MediaItem): Pair<String, List<Link>> = withContext(Dispatchers.IO) {
        val path = item.id.removePrefix(prefix)
        require(item.id.startsWith(prefix) && slug.matches(path))
        val url = base().newBuilder().addPathSegment(path).build()
        url.toString() to parseLinks(read(url))
    }

    internal fun parseLinks(doc: Document): List<Link> {
        var heading = ""
        return doc.select("h2,h3,h4,h5,h6,a[href]").mapNotNull { element ->
            if (element.tagName() != "a") {
                heading = element.text().takeIf { quality.containsMatchIn(it) }.orEmpty()
                return@mapNotNull null
            }
            val url = element.absUrl("href").toHttpUrlOrNull() ?: return@mapNotNull null
            if (!url.isHttps || url.host != "vegamoviesgoat.com" || heading.isBlank()) return@mapNotNull null
            Link(heading, element.text().trim(' ', '⚡', '\uFE0F'), url.toString())
        }.distinctBy { it.url }
    }
}
