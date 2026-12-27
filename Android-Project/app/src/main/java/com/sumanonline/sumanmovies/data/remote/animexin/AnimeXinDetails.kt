package com.sumanonline.sumanmovies.data.remote.animexin

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import org.jsoup.nodes.Document
import java.net.URI
import java.net.URLEncoder

data class AnimeXinEpisodePreview(
    val url: String,
    val title: String? = null,
    val description: String? = null,
    val thumbnail: String? = null,
    val releaseDate: String? = null,
    val subStatus: String? = null
)

data class AnimeXinDetails(
    val item: MediaItem,
    val pageUrl: String,
    val episodes: List<Int>,
    val initialEpisode: Int?,
    val status: String?,
    val studio: String?,
    val duration: String?,
    val previews: Map<Int, AnimeXinEpisodePreview> = emptyMap()
)

internal object AnimeXinParser {
    private val episodePattern = Regex("""(?i)-episode-(\d+)(?=-|/|$)""")
    fun episodeNumber(url: String): Int? =
        episodePattern.find(url.substringBefore('?'))?.groupValues?.get(1)?.toIntOrNull()

    fun seriesLink(doc: Document): String? {
        val episodeSlug = doc.location().substringBefore("-episode-").substringAfterLast('/')
        val primary = doc.select(".all a[href], .ts-breadcrumb a[href], .breadcrumb a[href], .infox a[href]")
        val candidates = primary.toList() + doc.select("a[href*=/anime/]")
        return candidates.firstNotNullOfOrNull { link ->
            val url = link.absUrl("href")
            val path = runCatching { URI(url).path }.getOrNull().orEmpty()
            val slug = path.trimEnd('/').substringAfterLast('/')
            url.takeIf {
                path.matches(Regex("/anime/[^/]+/?")) && episodeNumber(url) == null &&
                    (link in primary || slug == episodeSlug)
            }
        }
    }

    fun episodeLinks(doc: Document): Map<Int, AnimeXinEpisodePreview> {
        val containers = doc.select(".eplister, #episodelist, .episodelist, .episode-list, .epl")
        val anchors = if (containers.isEmpty()) doc.select("a[href*=-episode-]") else containers.select("a[href]")
        val slug = doc.location().substringBefore('?').trimEnd('/').substringAfterLast('/')
        val links = sortedMapOf<Int, AnimeXinEpisodePreview>()
        for (a in anchors) {
            val url = a.absUrl("href")
            if (containers.isEmpty() && !url.contains("/$slug-episode-", ignoreCase = true)) continue
            if (!url.startsWith("https://") && !url.startsWith("http://")) continue
            val row = a.closest("li") ?: a
            val number = row.selectFirst(".epl-num")?.text()?.trim()
                ?.let { Regex("""\d+""").find(it)?.value?.toIntOrNull() }
                ?: episodeNumber(url)
                ?: continue
            if (number <= 0 || number in links) continue
            val image = row.selectFirst("img")
            val rawTitle = row.selectFirst(".epl-title, .episode-title, .title, h3")?.text()?.trim()?.ifBlank { null }
                ?: a.attr("title").trim().ifBlank { null }
                ?: a.ownText().trim().takeIf { it.isNotBlank() && it.toIntOrNull() == null }
            val releaseDate = row.selectFirst(".epl-date, .episode-date, .date")?.text()?.trim()?.ifBlank { null }
            val subStatus = row.selectFirst(".epl-sub .status, .epl-sub, .sub")?.text()?.trim()?.ifBlank { null }
            links[number] = AnimeXinEpisodePreview(
                url = url,
                title = rawTitle,
                description = row.selectFirst(".description, .desc, .synopsis, [itemprop=description]")?.text()?.ifBlank { null },
                thumbnail = image?.absUrl("data-src")?.ifBlank { null } ?: image?.absUrl("src")?.ifBlank { null },
                releaseDate = releaseDate,
                subStatus = subStatus
            )
        }
        return links
    }

    fun enrich(doc: Document, preview: AnimeXinEpisodePreview): AnimeXinEpisodePreview {
        fun content(css: String) = doc.selectFirst(css)?.attr("content")?.trim()?.ifBlank { null }
        return preview.copy(
            title = preview.title ?: doc.selectFirst("h1.entry-title, h1[itemprop=name]")?.text()?.ifBlank { null }
                ?: content("meta[property=og:title]"),
            description = preview.description ?: doc.selectFirst(".entry-content [itemprop=description], .entry-content p, .synopsis")?.text()?.ifBlank { null }
                ?: content("meta[property=og:description]") ?: content("meta[name=description]"),
            thumbnail = preview.thumbnail ?: doc.selectFirst("meta[property=og:image]")?.absUrl("content")?.ifBlank { null }
                ?: doc.selectFirst("video[poster]")?.absUrl("poster")?.ifBlank { null }
        )
    }

    fun parse(doc: Document, fallback: MediaItem?, requested: Int?): AnimeXinDetails {
        fun text(css: String) = doc.selectFirst(css)?.text()?.trim()?.takeIf { it.isNotBlank() }
        fun meta(key: String) = doc.selectFirst("meta[property=og:$key]")?.attr("content")?.trim()?.takeIf { it.isNotBlank() }
        val fields = doc.select(".spe span, .info-content .spe > div, .infox .info").map { it.text() }
        fun field(name: String) = fields.firstOrNull { it.substringBefore(':').trim().equals(name, true) }
            ?.substringAfter(':', "")?.trim()?.takeIf { it.isNotEmpty() }
        val url = doc.location()
        val direct = episodeNumber(url)
        val previews = if (direct == null) episodeLinks(doc) else mapOf(direct to enrich(doc, AnimeXinEpisodePreview(url)))
        val links = previews.keys.toList()
        val title = (text("h1.entry-title, h1[itemprop=name], .infox h1") ?: meta("title"))
            ?.replace(Regex("""(?i)\s+(episode\s*\d+|subtitle|indonesia, english sub|\| AnimeXin|[-–] AnimeXin).*$"""), "")
            ?.trim()?.takeIf { it.isNotBlank() } ?: fallback?.title
        require(!title.isNullOrBlank() && (links.isNotEmpty() || doc.selectFirst(".infox, .spe, .player-embed, #pembed, .entry-content, .bixbox, .sorattlx") != null))
        val image = doc.selectFirst(".thumbook img, .thumb[itemprop=image] img, .bigcontent .thumb img")
        val poster = listOfNotNull(image?.absUrl("data-src"), image?.absUrl("src"), meta("image"), fallback?.posterUrl)
            .firstOrNull { it.startsWith("https://") || it.startsWith("http://") }
        val genres = doc.select(".genxed a, .genre-info a, .infox a[href*=/genres/]").map { it.text() }.filter { it.isNotBlank() }.distinct()
        val year = Regex("""\b(?:19|20)\d{2}\b""").find(listOfNotNull(field("Released"), field("Released on"), field("Season"), title).joinToString(" "))?.value
        val movie = links.size <= 1 && (field("Type")?.contains("Movie", true) == true ||
            fallback?.mediaType == MediaType.MOVIE || url.contains("-movie-"))
        val item = MediaItem(
            id = "animexin:" + URLEncoder.encode(url, "UTF-8"),
            title = title,
            mediaType = if (movie) MediaType.MOVIE else MediaType.SERIES,
            year = year ?: fallback?.year,
            rating = (text(".rating strong, [itemprop=ratingValue]") ?: doc.selectFirst("[itemprop=ratingValue]")?.attr("content"))
                ?.let { Regex("""\d+(?:\.\d+)?""").find(it)?.value?.toFloatOrNull() }?.takeIf { it > 0 && it <= 10 },
            posterUrl = poster,
            backdropUrl = meta("image") ?: poster,
            overview = text(".entry-content[itemprop=description], .desc, .synp .entry-content, .entry-content p") ?: meta("description"),
            genres = genres.ifEmpty { fallback?.genres ?: emptyList() },
            provider = "animexin"
        )
        return AnimeXinDetails(item, url, links, requested?.takeIf { it in links } ?: links.firstOrNull(),
            field("Status"), field("Studio") ?: field("Studios"), field("Duration"), previews)
    }
}
