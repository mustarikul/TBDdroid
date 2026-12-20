package com.torrentbd.app

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode
import java.io.File
import java.io.IOException
import java.text.Normalizer

/** Endpoints and constants verified against the live site. */
object Tbd {
    const val BASE = "https://www.torrentbd.net"
    const val LOGIN_PAGE = "$BASE/account-login.php"
    const val ACCOUNT_PAGE = "$BASE/account-details.php"
    const val ACTIVITY_PAGE = "$BASE/activities.php"
    const val HOME_PAGE = "$BASE/index.php"
    const val FORUMS_PAGE = "$BASE/forums.php"
    const val AJAX_SEARCH = "/ajsearch.php"
    const val AJAX_TORRENTS = "/ajgettorrents.php"
    const val AJAX_DESCRIPTION = "/ajloaddescr.php"

    /** Required by ajsearch.php; without it the endpoint answers 200 with an empty body. */
    const val SPECIAL_FILTER = "all_torrent"

    /** Values of searchParams[torrentcats][] as the site's own checkboxes use them. */
    val CATEGORIES = listOf(
        "" to "All",
        "Movies" to "Movies",
        "TV" to "TV",
        "Games" to "Games",
        "Music" to "Music",
        "Anime" to "Anime",
        "E-books" to "E-books",
        "Tutorials" to "Tutorials",
    )

    /** Categories on the home page Torrents block (the site's own names). */
    val HOME_CATEGORIES = listOf("Movies", "TV", "Games", "Music", "Anime", "E-books", "Tutorials")

    /** Values of the home page's All / Staff Picks / Trending switch. */
    enum class HomeFilter(val value: String, val label: String) {
        ALL("All", "All"),
        STAFF_PICKS("Staff Picks", "Staff Picks"),
        TRENDING("Trending Weekly", "Trending"),
    }

    /** Values of searchParams[sortBy] from select[name=kuddus_sort_filter]. */
    val SORTS = listOf(
        "time" to "Newest",
        "seeders" to "Seeders",
        "leechers" to "Leechers",
        "completed" to "Completed",
        "size_d" to "Largest",
        "size_a" to "Smallest",
        "last_activity" to "Last active",
    )

    /** The catalogue pages: movies.php and tv.php render the same layout. */
    enum class MediaKind(val path: String, val label: String) {
        MOVIE("movies.php", "Movies"),
        TV("tv.php", "TV"),
    }

    enum class MediaModule(val label: String) {
        RECENT("Recent"),
        TRENDING("Trending"),
        ALL("All"),
    }

    fun mediaUrl(kind: MediaKind, module: MediaModule, page: Int): String = when (module) {
        MediaModule.RECENT ->
            if (page <= 1) "$BASE/${kind.path}" else "$BASE/${kind.path}?page=$page"
        MediaModule.TRENDING -> "$BASE/${kind.path}?module=trending"
        MediaModule.ALL -> "$BASE/${kind.path}?module=top&page=$page"
    }

    fun mediaDetailUrl(kind: MediaKind, id: String): String =
        "$BASE/${kind.path}?module=torrents&id=$id"

    fun torrentDetailUrl(id: String): String = "$BASE/torrents-details.php?id=$id"

    fun downloadUrl(id: String): String = "$BASE/download.php?id=$id"

    fun forumUrl(forumId: String): String =
        "$FORUMS_PAGE?action=viewforum&forumid=$forumId"

    fun forumTopicUrl(topicId: String, page: Int = 1): String =
        "$FORUMS_PAGE?action=viewtopic&topicid=$topicId" + if (page > 1) "&page=$page" else ""

    fun hasSessionCookie(): Boolean = sessionCookie().isNotEmpty()

    /** The raw session-cookie header, also usable to detect a fresh sign-in. */
    fun sessionCookie(): String {
        val raw = runCatching { android.webkit.CookieManager.getInstance().getCookie(BASE) }
            .getOrNull()
            .orEmpty()
        val parts = raw.split(';').map { it.trim() }
        return parts.filter { it.startsWith("x_auth=") || it.startsWith("user=") }
            .joinToString("; ")
    }

    /** Turns a site-relative asset path into an absolute URL. */
    fun absoluteUrl(path: String): String = when {
        path.isBlank() -> ""
        path.startsWith("http://") || path.startsWith("https://") -> path
        path.startsWith("//") -> "https:$path"
        path.startsWith("/") -> BASE + path
        else -> "$BASE/$path"
    }

    fun downloadDir(context: Context): File =
        File(context.getExternalFilesDir(null), "torrents").apply { mkdirs() }

    /**
     * Writes a .torrent into the phone's public Downloads folder, so it is visible to
     * torrent clients and file managers. Android 10+ uses MediaStore; older versions use
     * the public Downloads directory (the activity requests WRITE_EXTERNAL_STORAGE there).
     */
    fun saveTorrent(context: Context, name: String, bytes: ByteArray): SavedTorrent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/x-bittorrent")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Could not create the file in Downloads")
            try {
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: throw IOException("Could not write to Downloads")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (failure: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw failure
            }
            return SavedTorrent(name, uri, "Downloads/$name")
        }

        @Suppress("DEPRECATION")
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!dir.exists() && !dir.mkdirs()) throw IOException("Could not create the Downloads folder")
        var file = File(dir, name)
        var index = 1
        while (file.exists()) {
            val suffix = name.substringAfterLast('.', "")
            val base = name.removeSuffix(if (suffix.isEmpty()) "" else ".$suffix")
            file = File(dir, if (suffix.isEmpty()) "$base ($index)" else "$base ($index).$suffix")
            index++
        }
        file.writeBytes(bytes)
        return SavedTorrent(file.name, Uri.fromFile(file), "Downloads/${file.name}")
    }

    fun looksLikeTorrent(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        var i = 0
        while (i < bytes.size && bytes[i].toInt().toChar().isWhitespace()) i++
        return i < bytes.size && bytes[i] == 'd'.code.toByte()
    }

    /** Turns a Content-Disposition name (or a title) into something safe on FAT/exFAT. */
    fun fileName(title: String, id: String): String {
        val clean = title
            .replace(Regex("[\\\\/:*?\"<>|]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(120)
            .ifBlank { "torrent-$id" }
        return if (clean.endsWith(".torrent", ignoreCase = true)) clean else "$clean.torrent"
    }
}

// ---------------------------------------------------------------- search models

data class Torrent(
    val id: String,
    val title: String,
    val category: String,
    val size: String,
    val seeders: Int,
    val leechers: Int,
    val completed: Int,
    val uploader: String,
    val added: String,
    val freeleech: Boolean,
)

data class SearchPage(
    val total: Int?,
    val items: List<Torrent>,
    val page: Int,
    val hasNext: Boolean,
)

data class SavedTorrent(
    val name: String,
    val uri: Uri,
    val location: String,
)

// ---------------------------------------------------------------- media models

/** A card from the Movies / TV catalogue: the cover art plus a few facts. */
data class MediaItem(
    val id: String,
    val kind: Tbd.MediaKind,
    val title: String,
    val year: String,
    val posterUrl: String,
    val genres: String,
    val language: String,
    val rating: String,
    val stars: String,
    val plot: String,
)

data class MediaPage(
    val items: List<MediaItem>,
    val page: Int,
    val hasNext: Boolean,
)

/** One release of a movie or episode of a series. */
data class MediaTorrent(
    val id: String,
    val title: String,
    val type: String,
    val size: String,
    val seeders: Int,
    val leechers: Int,
    val completed: Int,
    val uploader: String,
    val added: String,
    val freeleech: Boolean,
    val internal: Boolean,
    val languages: List<String>,
)

data class MediaDetail(
    val id: String,
    val kind: Tbd.MediaKind,
    val title: String,
    val year: String,
    val posterUrl: String,
    val genres: String,
    val language: String,
    val plot: String,
    val stars: String,
    val released: String,
    val director: String,
    val writer: String,
    val imdbUrl: String,
    val ratings: List<Pair<String, String>>,
    val torrents: List<MediaTorrent>,
)

/** One titled group of torrent facts shown on the detail page. */
data class DetailSection(
    val title: String,
    val rows: List<Pair<String, String>>,
)

/** The torrent's own page: its facts, description, screenshots and files. */
data class TorrentDetail(
    val id: String,
    val title: String,
    val posterUrl: String,
    val info: List<Pair<String, String>>,
    val files: List<Pair<String, String>>,
    val downloadId: String,
    val description: String = "",
    val imdbRating: String = "",
    val imdbUrl: String = "",
    val screenshots: List<String> = emptyList(),
    val sections: List<DetailSection> = emptyList(),
    /** Site rating row: IMDb, Rotten Tomatoes, Metacritic, TMDb, TBD users. */
    val ratings: List<Pair<String, String>> = emptyList(),
    /** Facts from the matched movie / series record (Premiered, Seasons, Director, ...). */
    val facts: List<Pair<String, String>> = emptyList(),
    /** The record's plot summary. */
    val plot: String = "",
    /** MediaInfo groups (General, Video, Audio, Subtitle) from the description. */
    val mediaInfo: List<DetailSection> = emptyList(),
)

/** A card from the site home page's "Exclusives" carousel. */
data class Exclusive(
    val id: String,
    val title: String,
    val size: String,
    val posterUrl: String,
    val seeders: Int,
    val leechers: Int,
    val completed: Int,
)

/** One row from the seeding / leeching tables on activities.php. */
data class ActivityTorrent(
    val id: String,
    val title: String,
    val size: String,
    val seedtime: String,
    val downloaded: String,
    val uploaded: String,
    val ratio: String,
)

/** The site's live Activity counters and the torrents behind them. */
data class ActivityInfo(
    val seeding: Int,
    val leeching: Int,
    val seedingItems: List<ActivityTorrent> = emptyList(),
    val leechingItems: List<ActivityTorrent> = emptyList(),
)

// ---------------------------------------------------------------- forums

/** One row in the forum index's "Latest Forum Topics" table. */
data class ForumTopicSummary(
    val id: String,
    val title: String,
    val views: String,
    val replies: String,
    val lastPost: String,
    val pinned: Boolean,
)

/** One section inside a forum group (e.g. "Announcements" under "Forum: TBD"). */
data class ForumSection(
    val id: String,
    val group: String,
    val title: String,
    val description: String,
    val topics: String,
    val posts: String,
    val lastActivity: String,
)

data class ForumGroup(
    val title: String,
    val sections: List<ForumSection>,
)

/** The forums index: latest topics plus every section grouped like the website. */
data class ForumsPage(
    val latest: List<ForumTopicSummary>,
    val groups: List<ForumGroup>,
)

/** A topic list for one forum section. */
data class ForumBoard(
    val id: String,
    val title: String,
    val topics: List<ForumTopicSummary>,
    val page: Int,
    val hasNext: Boolean,
)

/** One post inside a forum topic. */
data class ForumPost(
    val id: String,
    val author: String,
    val rank: String,
    val posted: String,
    val body: String,
    val likes: String,
    /** Text of the quoted post when this reply quotes one (div.quote-block / blockquote). */
    val quote: String = "",
    /** Author named in the quote's title line, when the site provides it. */
    val quoteAuthor: String = "",
)

data class ForumTopicPage(
    val id: String,
    val title: String,
    val posts: List<ForumPost>,
    val page: Int,
    val hasNext: Boolean,
)

/** The signed-in user's card from account-details.php. */
data class UserProfile(
    val username: String,
    val rank: String,
    val avatarUrl: String,
    val rows: List<Pair<String, String>>,
    val extra: List<Pair<String, String>>,
    val activity: ActivityInfo? = null,
)

// ---------------------------------------------------------------- parsing

/**
 * Parsers for the pages the site actually serves. Selectors were checked against live
 * markup on 2026-12-15:
 *
 *  catalogue grid   a[href*='module=torrents'] > .clrr > img.pposter + .chlts
 *  catalogue page   .tposter img.pposter, .timdb, table.movie-torrents-table
 *  search results   table.kuddus-torrents-table, a.ttorr-title, .aj-paginator
 *  torrent page     table.torrent-info, table.striped
 */
object TbdParser {

    // ---- search ----

    fun parseSearch(html: String, page: Int): SearchPage {
        val doc = Jsoup.parse(html)
        val total = doc.selectFirst(".kuddus-results-counter")
            ?.text()
            ?.let { Regex("\\d[\\d,]*").find(it)?.value?.replace(",", "")?.toIntOrNull() }

        val rows = doc.select("table.kuddus-torrents-table tr")
        val items = rows.mapNotNull { parseSearchRow(it) }.filter { it.id.isNotEmpty() }

        val hasNext = doc.select(".aj-paginator[data-paginate-to]")
            .mapNotNull { it.attr("data-paginate-to").toIntOrNull() }
            .any { it > page }

        return SearchPage(total = total, items = items, page = page, hasNext = hasNext)
    }

    private fun parseSearchRow(row: Element): Torrent? {
        val link = row.selectFirst("a.ttorr-title") ?: return null
        val title = link.text().trim()
        if (title.isEmpty()) return null

        val downloadHref = row.selectFirst("a[href^='download.php']")?.attr("href").orEmpty()
        val id = Regex("id=(\\d+)").find(downloadHref)?.groupValues?.get(1).orEmpty()

        val size = clean(
            row.selectFirst("div[title='File Size']")
                ?.text()
        )

        val uploaderBlock = row.selectFirst("div.uploaded-by")
        val uploader = uploaderBlock?.selectFirst("a")?.text().orEmpty()
        val added = uploaderBlock?.selectFirst("span[title]")?.attr("title").orEmpty()

        val freeleech = row.select("img").any {
            it.attr("title").startsWith("FreeLeech") || it.attr("src").contains("free.gif")
        }

        return Torrent(
            id = id,
            title = title,
            category = row.selectFirst("img.cat-pic-img")?.attr("title").orEmpty(),
            size = size,
            seeders = digits(row.selectFirst("div[title='Seeders online']")?.text()),
            leechers = digits(row.selectFirst("div[title='Leechers']")?.text()),
            completed = digits(row.selectFirst("div[title='Total completed']")?.text()),
            uploader = uploader,
            added = added,
            freeleech = freeleech,
        )
    }

    // ---- home page torrents ----

    /**
     * The home page's Torrents block is loaded from ajgettorrents.php. Its fragment is
     * rendered with the same torrent-card/table markup as the catalogue, so the search
     * parser is tried first and a tolerant row parser is used as a fallback. The fallback
     * looks for any row that links to torrents-details.php and reads the known labels
     * (File Size, Seeders online, Leechers, Total completed) before guessing by column.
     */
    fun parseHomeTorrents(html: String, page: Int): SearchPage {
        val doc = Jsoup.parse(html)
        val search = parseSearch(html, page)
        if (search.items.isNotEmpty()) return search

        val candidates = LinkedHashSet<Element>()
        doc.select("tr").forEach { row ->
            if (row.selectFirst("a[href*='torrents-details.php'], a[href*='download.php']") != null) {
                candidates += row
            }
        }
        if (candidates.isEmpty()) {
            doc.select(".clrr, .torrent-item, .torrent-row, li").forEach { row ->
                if (row.selectFirst("a[href*='torrents-details.php']") != null) candidates += row
            }
        }

        val items = candidates.mapNotNull { parseHomeTorrentRow(it) }.distinctBy { it.id }

        val pages = doc.select("[data-paginate-to]").mapNotNull {
            it.attr("data-paginate-to").toIntOrNull()
        } + doc.select("a[href*='page=']").mapNotNull {
            Regex("page=(\\d+)").find(it.attr("href"))?.groupValues?.get(1)?.toIntOrNull()
        }
        val total = doc.selectFirst(".kuddus-results-counter")?.text()
            ?.let { Regex("([\\d,]+)\\s*$").find(it)?.groupValues?.get(1)?.replace(",", "")?.toIntOrNull() }
            ?: Regex("(?i)(?:of|total)\\s+([\\d,]+)").find(doc.text())
                ?.groupValues?.get(1)?.replace(",", "")?.toIntOrNull()

        return SearchPage(
            total = total,
            items = items,
            page = page,
            hasNext = pages.any { it > page },
        )
    }

    private fun parseHomeTorrentRow(row: Element): Torrent? {
        val links = row.select("a[href*='torrents-details.php']")
        val titleLink = links.maxByOrNull { it.text().trim().length }
        val downloadHref = row.selectFirst("a[href*='download.php']")?.attr("href").orEmpty()
        val id = Regex("id=(\\d+)").find(titleLink?.attr("href").orEmpty())?.groupValues?.get(1)
            ?: Regex("id=(\\d+)").find(downloadHref)?.groupValues?.get(1)
            ?: return null

        val title = titleLink?.text()?.trim().orEmpty()
            .ifEmpty { row.selectFirst(".torrent-name, .ttorr-title, .imtt")?.text()?.trim().orEmpty() }
            .ifEmpty { row.selectFirst("img[alt]")?.attr("alt")?.trim().orEmpty() }
        if (title.isEmpty()) return null

        val cells = row.children().toList().filter { it.tagName() == "td" }
        val sizeNode = row.selectFirst("div[title='File Size']")
            ?: row.selectFirst(".torrent-size, .size")
        val size = clean(sizeNode?.text())
            .ifBlank { SIZE.find(row.text())?.value.orEmpty() }

        val uploader = row.selectFirst("div.uploaded-by a")?.text()?.trim().orEmpty()
            .ifEmpty { row.selectFirst("a[href*='account-details.php']")?.text()?.trim().orEmpty() }
        val added = row.selectFirst("span.torrent-added-on")?.text()?.trim().orEmpty()
            .ifEmpty { row.selectFirst("span[title]")?.attr("title").orEmpty() }

        val category = row.selectFirst("img.cat-pic-img")?.attr("title").orEmpty()
            .ifEmpty {
                row.select("img").firstOrNull {
                    val label = it.attr("title").ifBlank { it.attr("alt") }
                    label.isNotBlank() && !label.contains("free", true) && !label.contains("internal", true)
                }?.attr("title").orEmpty()
            }
        val freeleech = row.select("img").any {
            it.attr("title").contains("FreeLeech", true) ||
                it.attr("alt").contains("FL", true) ||
                it.attr("src").contains("free.gif")
        }

        val sizeIndex = cells.indexOfFirst { SIZE.containsMatchIn(it.text()) }
        val numbers = if (sizeIndex >= 0) {
            cells.drop(sizeIndex + 1).mapNotNull { cell ->
                clean(cell.text()).filter { it.isDigit() }.takeIf { it.isNotEmpty() }?.toIntOrNull()
            }
        } else {
            cells.takeLast(3).mapNotNull { cell ->
                clean(cell.text()).filter { it.isDigit() }.takeIf { it.isNotEmpty() }?.toIntOrNull()
            }
        }

        val seedNode = row.selectFirst("[title*='Seeders online'], [title*='Seeding'], [title*='Seeders']")
        val leechNode = row.selectFirst("[title*='Leechers'], [title*='Leeching']")
        val completedNode = row.selectFirst("[title*='Total completed'], [title*='Completed']")

        return Torrent(
            id = id,
            title = title,
            category = category,
            size = size,
            seeders = if (seedNode != null) digits(seedNode.text()) else numbers.getOrNull(0) ?: 0,
            leechers = if (leechNode != null) digits(leechNode.text()) else numbers.getOrNull(1) ?: 0,
            completed = if (completedNode != null) digits(completedNode.text()) else numbers.getOrNull(2) ?: 0,
            uploader = uploader,
            added = added,
            freeleech = freeleech,
        )
    }

    // ---- catalogue ----

    fun parseMediaList(html: String, kind: Tbd.MediaKind, page: Int): MediaPage {
        val doc = Jsoup.parse(html)
        val items = doc.select("a[href*='module=torrents']")
            .toList()
            .filter { it.selectFirst("img.pposter") != null }
            .mapNotNull { parseMediaCard(it, kind) }

        val pages = doc.select("a[href*='page=']")
            .mapNotNull { Regex("page=(\\d+)").find(it.attr("href"))?.groupValues?.get(1)?.toIntOrNull() }

        return MediaPage(
            items = items.distinctBy { it.id },
            page = page,
            hasNext = pages.any { it > page },
        )
    }

    private fun parseMediaCard(anchor: Element, kind: Tbd.MediaKind): MediaItem? {
        val href = anchor.attr("href")
        val id = Regex("id=(\\d+)").find(href)?.groupValues?.get(1) ?: return null
        val poster = anchor.selectFirst("img.pposter")?.attr("src").orEmpty()
        val box = anchor.selectFirst(".chlts") ?: anchor

        val titles = box.select(".imtt")
        val title = titles.firstOrNull()?.text()?.trim().orEmpty()
        if (title.isEmpty()) return null
        val year = Regex("(\\d{4})")
            .find(titles.getOrNull(1)?.text().orEmpty())
            ?.value
            .orEmpty()

        val flat = box.children().toList().filter {
            val cls = it.className().trim()
            cls == "mb-5" || cls == "mb-10"
        }
        val genres = flat.firstOrNull()?.text()?.trim().orEmpty()
        val language = flat.getOrNull(1)?.text()?.trim().orEmpty()

        val rating = box.selectFirst(".inl-rating[title='IMDb Rating'] .rating-val")
            ?.text()
            ?.let { Regex("\\d+(\\.\\d+)?").find(it)?.value }
            .orEmpty()

        val plot = box.selectFirst(".hplot[title]")?.attr("title").orEmpty()
        val stars = box.select(".hplot")
            .firstOrNull { !it.hasAttr("title") }
            ?.text()
            ?.removePrefix("Stars:")
            ?.trim()
            .orEmpty()

        return MediaItem(
            id = id,
            kind = kind,
            title = title,
            year = year,
            posterUrl = poster,
            genres = genres,
            language = language,
            rating = rating,
            stars = stars,
            plot = plot,
        )
    }

    fun parseMediaDetail(html: String, kind: Tbd.MediaKind, id: String): MediaDetail {
        val doc = Jsoup.parse(html)

        val poster = (doc.selectFirst(".tposter img.pposter") ?: doc.selectFirst("img.pposter"))
            ?.attr("src")
            .orEmpty()

        val info = doc.selectFirst(".timdb") ?: doc.body()
        val rawTitle = (info.selectFirst(".movie-title-block h5") ?: info.selectFirst("h5"))
            ?.text()
            ?.trim()
            .orEmpty()
            .ifEmpty { doc.title().substringBefore(" - ").trim() }

        val yearMatch = Regex("^(.*?)\\s*\\((\\d{4})\\)\\s*$").find(rawTitle)
        val title = yearMatch?.groupValues?.get(1)?.trim() ?: rawTitle
        val year = yearMatch?.groupValues?.get(2).orEmpty()

        val headings = info.select("h6")
        val genres = headings.getOrNull(0)?.text()?.trim().orEmpty()
        val language = headings.getOrNull(1)?.text()?.trim().orEmpty()

        val flat = info.text()
        val released = section(flat, "Released:", "Director:")
        val director = section(flat, "Director:", "Writer:")
        val writer = section(flat, "Writer:", "Stars:")
        val stars = section(flat, "Stars:", "Plot:")
        val plot = Regex("Plot:\\s*(.+)$").find(flat)?.groupValues?.get(1)?.trim().orEmpty()

        val imdbUrl = doc.selectFirst("a[href*='imdb.com']")?.attr("href").orEmpty()

        val ratings = doc.select(".inl-rating")
            .mapNotNull { block ->
                val label = block.attr("title").ifBlank { block.attr("data-tippy-content") }
                val value = block.selectFirst(".rating-val")?.text()?.replace('\u00A0', ' ')?.trim().orEmpty()
                if (label.isBlank() || value.isBlank()) null else label to value
            }
            .distinctBy { it.first }

        val torrents = (
            doc.select("table.movie-torrents-table tbody tr").mapNotNull { parseMediaTorrent(it) } +
                doc.select("table.tv-table tbody tr").mapNotNull { parseMediaTorrent(it) }
            ).distinctBy { it.id }

        return MediaDetail(
            id = id,
            kind = kind,
            title = title,
            year = year,
            posterUrl = poster,
            genres = genres,
            language = language,
            plot = plot,
            stars = stars,
            released = released,
            director = director,
            writer = writer,
            imdbUrl = imdbUrl,
            ratings = ratings,
            torrents = torrents,
        )
    }

    /**
     * Movies and TV lay their release tables out differently: movie rows start with a type
     * icon cell, TV rows do not. Both end with size, seeders, leechers, completed, so the
     * cells are located by content instead of by index.
     */
    private fun parseMediaTorrent(row: Element): MediaTorrent? {
        val cells = row.children().toList().filter { it.tagName() == "td" }
        if (cells.size < 6) return null

        val nameLink = row.selectFirst("a[href*='torrents-details']") ?: return null
        val id = Regex("id=(\\d+)").find(nameLink.attr("href"))?.groupValues?.get(1) ?: return null
        val title = nameLink.text().trim()
        if (title.isEmpty()) return null

        val sizeIndex = cells.indexOfFirst { SIZE.containsMatchIn(it.text()) }
        if (sizeIndex < 0) return null

        val numbers = cells.drop(sizeIndex + 1).mapNotNull { cell ->
            cell.text().filter { it.isDigit() }.toIntOrNull()
        }

        val images = row.select("img")
        val freeleech = images.any { it.attr("alt") == "FL" || it.attr("src").contains("free.gif") }
        val internal = images.any {
            it.attr("alt") == "INTERNAL" || it.attr("src").contains("internal")
        }

        return MediaTorrent(
            id = id,
            title = title,
            type = row.selectFirst("img.cat-pic-img")?.attr("title").orEmpty(),
            size = clean(cells[sizeIndex].text()),
            seeders = numbers.getOrNull(0) ?: 0,
            leechers = numbers.getOrNull(1) ?: 0,
            completed = numbers.getOrNull(2) ?: 0,
            uploader = cells.getOrNull(sizeIndex - 1)?.text()?.trim().orEmpty(),
            added = row.selectFirst("span.torrent-added-on")?.text()?.trim().orEmpty(),
            freeleech = freeleech,
            internal = internal,
            languages = row.select("img[data-tippy-content]")
                .map { it.attr("data-tippy-content").trim() }
                .filter { it.isNotEmpty() }
                .distinct(),
        )
    }

    // ---- one torrent ----

    fun parseTorrentDetail(html: String, id: String, descriptionHtml: String = ""): TorrentDetail {
        val doc = Jsoup.parse(html)

        val info = parseTorrentInfo(doc)

        val files = doc.select("table.striped tr").drop(1).mapNotNull { row ->
            val cells = row.children().toList().filter { it.tagName() == "td" }
            if (cells.size < 2) {
                null
            } else {
                val name = cells.first().text().trim()
                val size = cells.last().text().trim()
                if (name.isEmpty()) null else name to size
            }
        }

        val downloadId = doc.selectFirst("a[href*='download.php']")
            ?.attr("href")
            ?.let { Regex("id=(\\d+)").find(it)?.groupValues?.get(1) }
            .orEmpty()
            .ifEmpty { id }

        val poster = doc.selectFirst("img.pposter")?.attr("src").orEmpty()

        // The description (MediaInfo, screenshots, notes) is not in the page HTML: the site
        // injects it from ajloaddescr.php. Fall back to an inline container if one exists.
        val descRoot: Element? = if (descriptionHtml.isNotBlank()) {
            Jsoup.parse(descriptionHtml).body()
        } else {
            doc.selectFirst(
                "#torrent-description, .torrent-description, div.torrent-desc, #torrent-desc, " +
                    ".torrent-details-description, .description",
            ) ?: doc.selectFirst("#description")?.takeIf { it.selectFirst("img, .bbcc-mictr") != null }
        }

        val description = descRoot?.let(::describeBlock).orEmpty()
        val mediaInfo = descRoot?.let(::parseMediaInfo).orEmpty()
        val screenshots = descRoot?.let { collectScreenshots(it, poster) }.orEmpty()

        // Ratings block beside the poster: IMDb, Rotten Tomatoes, Metacritic, TMDb, TBD users.
        val db = doc.selectFirst(".timdb")
        val ratings = db?.select(".inl-rating").orEmpty().mapNotNull { chip ->
            val label = ratingLabel(chip.attr("data-tippy-content"))
            val value = cleanText(chip.selectFirst(".rating-val")?.text().orEmpty())
            if (label.isEmpty() || value.isEmpty() || value.all { !it.isLetterOrDigit() }) {
                null
            } else {
                label to value
            }
        }

        val imdbChip = db?.select(".inl-rating").orEmpty().firstOrNull {
            it.attr("data-tippy-content").contains("imdb", ignoreCase = true)
        }

        val imdbUrl = imdbChip?.selectFirst("a[href*='imdb.com/title']")
            ?.attr("href")
            ?.takeIf { it.isNotBlank() }
            ?.let { Tbd.absoluteUrl(it) }
            ?: doc.selectFirst("a[href*='imdb.com/title']")
                ?.attr("href")
                ?.takeIf { it.isNotBlank() }
                ?.let { Tbd.absoluteUrl(it) }
                ?: info.firstNotNullOfOrNull { (_, value) ->
                    Regex("https?://(?:www\\.)?imdb\\.com/title/[^\\s]+")
                        .find(value)
                        ?.value
                }.orEmpty()

        val imdbRating = imdbChip?.selectFirst(".rating-val")?.text()?.let(::ratingNumber).orEmpty()
            .ifEmpty {
                info.firstOrNull { it.first.contains("imdb", ignoreCase = true) }
                    ?.second
                    ?.takeUnless { it.contains("imdb.com", ignoreCase = true) }
                    ?.let(::ratingNumber)
                    .orEmpty()
            }
            .ifEmpty {
                doc.selectFirst("[itemprop=ratingValue]")
                    ?.let { it.attr("content").ifBlank { it.text() } }
                    ?.let(::ratingNumber)
                    .orEmpty()
            }
            .ifEmpty {
                Regex("IMDb(?:\\s*Rating)?\\s*[:\\-]?\\s*(\\d{1,2}(?:\\.\\d{1,2})?)", RegexOption.IGNORE_CASE)
                    .find(doc.text())
                    ?.groupValues
                    ?.getOrNull(1)
                    .orEmpty()
            }

        // Facts from the matched movie / series record (TV and movie pages share .imdb-data).
        val allFacts = mutableListOf<Pair<String, String>>()
        db?.let { block ->
            val headings = block.children().toList().filter { it.tagName() == "h6" }
                .map { cleanText(it.text()) }
                .filter { it.isNotEmpty() }
            if (headings.isNotEmpty()) allFacts += "Genre" to headings[0]
            if (headings.size > 1) allFacts += "Language" to headings[1]
            block.select(".imdb-data").forEach { row ->
                val label = cleanText(row.selectFirst(".imdb-data-label")?.text().orEmpty())
                    .trimEnd(':')
                    .trim()
                val copy = row.clone()
                copy.select(".imdb-data-label, i.material-icons").remove()
                val value = cleanText(copy.text())
                if (label.isNotEmpty() && value.isNotEmpty()) allFacts += label to value
            }
        }
        val plot = allFacts.firstOrNull { it.first.equals("Plot", ignoreCase = true) }?.second.orEmpty()
        val facts = allFacts.filterNot { it.first.equals("Plot", ignoreCase = true) }
        val sections = sectionizeDetail(info)

        return TorrentDetail(
            id = id,
            title = doc.title().removeSuffix(" - TorrentBD").trim(),
            posterUrl = poster,
            info = info,
            files = files,
            downloadId = downloadId,
            description = description,
            imdbRating = imdbRating,
            imdbUrl = imdbUrl,
            screenshots = screenshots,
            sections = sections,
            ratings = ratings,
            facts = facts,
            plot = plot,
            mediaInfo = mediaInfo,
        )
    }

    /**
     * Reads table.torrent-info without losing what only lives in attributes: language names
     * sit in data-tippy-content, badges such as Freeleech in img[alt], and the stats row in
     * div.stats[data-tooltip]. Rows that only hold a script-driven placeholder are dropped.
     */
    private fun parseTorrentInfo(doc: Document): List<Pair<String, String>> {
        val iconJunk = setOf(
            "more_horiz", "arrow_drop_up", "arrow_drop_down", "arrow_drop",
            "visibility", "card_giftcard", "file_download", "info_outline",
            "open_in_new", "check", "close",
        )
        return doc.select("table.torrent-info tr").mapNotNull { row ->
            val cells = row.children().toList().filter { it.tagName() == "td" }
            if (cells.size < 2) return@mapNotNull null
            val key = cleanText(cells[0].text()).trimEnd(':').trim()
            if (key.isEmpty()) return@mapNotNull null
            val cell = cells[1]

            val stats = cell.select(".stats").mapNotNull { stat ->
                val label = stat.attr("data-tooltip").trim()
                val number = cleanText(stat.text()).filter { it.isDigit() || it == '.' || it == ',' }
                if (label.isEmpty() || number.isEmpty()) null else "$label $number"
            }
            val tips = cell.select("[data-tippy-content]").map { it.attr("data-tippy-content").trim() }
                .filter { it.isNotEmpty() && it !in iconJunk }

            val value: String = when {
                stats.isNotEmpty() -> stats.joinToString(" · ")
                tips.isNotEmpty() -> tips.distinct().joinToString(", ")
                else -> {
                    val copy = cell.clone()
                    copy.select("i.material-icons, script, style").remove()
                    val badges = copy.select("img[alt]").map { it.attr("alt").trim() }
                        .filter { it.isNotEmpty() && it.length <= 28 }
                        .distinct()
                    copy.select("img, .tooltipped").remove()
                    val text = cleanText(copy.text())
                    listOf(text, badges.joinToString(" · ").takeIf { badges.isNotEmpty() }.orEmpty())
                        .filter { it.isNotEmpty() }
                        .joinToString(" · ")
                }
            }
            val placeholder = value.isEmpty() || value == "..." || value.all { !it.isLetterOrDigit() }
            if (placeholder) null else key to value
        }
    }

    private fun ratingLabel(raw: String): String {
        val lower = raw.lowercase()
        return when {
            lower.contains("imdb") -> "IMDb"
            lower.contains("rotten") || lower.contains("tomatometer") -> "Rotten Tomatoes"
            lower.contains("metascore") || lower.contains("metacritic") -> "Metacritic"
            lower.contains("tmdb") -> "TMDb"
            lower.contains("tvmaze") -> "TVmaze"
            lower.contains("tbd") || lower.contains("site") -> "TBD Users"
            else -> raw.trim()
        }
    }

    /**
     * MediaInfo block inside the site description:
     *   div.bbcc-mictr > h6.sh6 (GENERAL) + div.dvv (File name) + text + br ...
     * Each h6 starts a group; each div.dvv labels the text that follows it.
     */
    private fun parseMediaInfo(root: Element): List<DetailSection> {
        val result = mutableListOf<DetailSection>()
        root.select(".bbcc-mictr").forEach { block ->
            var title = "Media info"
            val rows = mutableListOf<Pair<String, String>>()
            var label: String? = null
            val buffer = StringBuilder()

            fun flushValue() {
                val current = label
                if (current != null) {
                    val value = cleanText(buffer.toString())
                    if (value.isNotEmpty()) rows += current to value
                }
                label = null
                buffer.setLength(0)
            }

            fun flushGroup() {
                flushValue()
                if (rows.isNotEmpty()) {
                    result += DetailSection(title, rows.toList())
                    rows.clear()
                }
            }

            block.childNodes().forEach { node ->
                when {
                    node is Element && node.tagName() == "h6" -> {
                        flushGroup()
                        title = cleanText(node.text()).lowercase()
                            .split(" ")
                            .filter { it.isNotEmpty() }
                            .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
                            .ifEmpty { "Media info" }
                    }
                    node is Element && node.hasClass("dvv") -> {
                        flushValue()
                        label = cleanText(node.text())
                    }
                    node is TextNode -> buffer.append(node.text())
                    node is Element -> buffer.append(' ')
                }
            }
            flushGroup()
        }
        return result
    }

    private fun htmlBlockText(node: Element): String {
        val copy = node.clone()
        copy.select("br").forEach { it.replaceWith(TextNode("\n")) }
        // Block elements do not carry line breaks in their text, so give each one a break.
        copy.select("p, div, li, h1, h2, h3, h4, h5, h6, blockquote, center, tr").forEach { block ->
            block.appendChild(TextNode("\n"))
        }
        return copy.wholeText()
            .replace('\u00A0', ' ')
            .lines()
            .joinToString("\n") { it.trim() }
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    /**
     * The description usually is a banner, MediaInfo and screenshots wrapped in decorative
     * ASCII art. Strip the blocks parsed elsewhere and keep only lines that read as prose.
     */
    private fun describeBlock(root: Element): String {
        val copy = root.clone()
        copy.select(
            ".bbcc-mictr, .bbcc-cspoilerblock, .bbcc-cspoilertrg, .miraw, marquee, hr, img, " +
                "script, style, noscript, iframe, .exclusives",
        ).remove()
        val raw = Normalizer.normalize(htmlBlockText(copy), Normalizer.Form.NFKC)
        val kept = raw.lines().mapNotNull { line ->
            val text = line.replace(Regex("\\s{2,}"), " ").trim()
            if (text.length < 3) return@mapNotNull null
            if (looksLikeMediainfo(text)) return@mapNotNull null
            // Decorative headings set in exotic Unicode letter styles are not prose.
            if (text.count { it.code < 128 }.toFloat() / text.length < 0.5f) return@mapNotNull null
            val readable = text.count { it.isLetterOrDigit() }.toFloat() / text.length
            if (readable < 0.55f) return@mapNotNull null
            if (text.equals("screenshot", true) || text.equals("screenshots", true)) return@mapNotNull null
            val words = text.split(Regex("\\s+")).size
            val sentence = text.endsWith(".") || text.endsWith("!") || text.endsWith("?")
            if (words < 3 && !sentence) return@mapNotNull null
            text
        }
        return kept.joinToString("\n").take(1500).trim()
    }

    private fun cleanText(text: String): String =
        text.replace(Regex("\\s+"), " ").trim()

    /** A number between 0 and 10 found in an IMDb-rating snippet, if any. */
    private fun ratingNumber(text: String): String? {
        val value = Regex("(\\d{1,2}(?:\\.\\d{1,2})?)").find(text)?.value ?: return null
        val number = value.toDoubleOrNull() ?: return null
        return value.takeIf { number in 0.0..10.0 }
    }

    /**
     * Screenshots live in the description, usually right below a decorative "screenshots"
     * heading (often fancy Unicode letters) inside one <center> gallery. Only that gallery
     * is taken so the uploader's banner before it and any greeting image after it stay out.
     * Descriptions without the heading fall back to every description image except the
     * leading banner.
     */
    private fun collectScreenshots(root: Element, poster: String): List<String> {
        val found = LinkedHashSet<String>()
        val posterPath = poster.substringAfter("://", poster).substringAfter('/', "")
        fun add(raw: String) {
            val value = raw.trim()
            if (value.isEmpty()) return
            val lower = value.lowercase()
            if (lower.startsWith("data:") || lower.startsWith("javascript:")) return
            if (!(lower.startsWith("http://") || lower.startsWith("https://") ||
                    lower.startsWith("/") || lower.startsWith("//"))
            ) return
            if (lower.contains("logo") || lower.contains("icon") || lower.contains("flag") ||
                lower.contains("smiley") || lower.contains("avatar") || lower.contains("free.gif") ||
                lower.contains("internal") || lower.contains("banner") || lower.contains("button") ||
                lower.contains("sprite") || lower.endsWith(".svg")
            ) return
            if (posterPath.isNotBlank() && value.contains(posterPath)) return
            found += Tbd.absoluteUrl(value)
        }
        fun addImage(img: Element) {
            add(img.attr("data-src").ifBlank { img.attr("data-original") }.ifBlank { img.attr("src") })
            val link = img.closest("a")?.attr("href").orEmpty()
            if (link.isNotBlank() && !link.startsWith("#")) add(link)
        }
        fun usable(img: Element): Boolean = img.parents().none {
            it.hasClass("bbcc-mictr") || it.hasClass("bbcc-cspoilerblock") || it.hasClass("bbcc-cspoilertrg")
        }

        val all = root.allElements
        val headingIndex = all.indexOfFirst { el ->
            el.children().isEmpty() && el.tagName() != "img" && run {
                val letters = Normalizer.normalize(el.text(), Normalizer.Form.NFKC)
                    .lowercase()
                    .filter(Char::isLetter)
                letters == "screenshots" || letters == "screenshot"
            }
        }

        if (headingIndex >= 0) {
            val gallery = all.drop(headingIndex + 1).firstOrNull { el ->
                el.tagName() == "center" && el.select("img").isNotEmpty()
            }
            if (gallery != null) {
                gallery.select("img").forEach { if (usable(it)) addImage(it) }
                gallery.select("a[href]").forEach { anchor ->
                    val href = anchor.attr("href")
                    if (href.isNotBlank() && !href.startsWith("#") && anchor.select("img").isEmpty()) add(href)
                }
            } else {
                all.drop(headingIndex + 1)
                    .filter { it.tagName() == "img" && usable(it) }
                    .forEach(::addImage)
            }
            return found.take(12)
        }

        val imgs = all.toList().filter { it.tagName() == "img" && usable(it) }
        // Without a gallery heading the first image is only dropped when it is an uploader
        // banner (a bare asset on the site's static host), never a real screenshot.
        val first = imgs.firstOrNull()?.attr("src").orEmpty()
        val banner = imgs.size > 1 &&
            first.contains("static.torrentbd.net/") &&
            !first.substringAfter("static.torrentbd.net/").contains('/')
        imgs.drop(if (banner) 1 else 0).forEach(::addImage)
        return found.take(12)
    }

    private val MEDIAINFO_MARKER = Regex(
        "(?i)\\b(complete name|format profile|codec id|file size|overall bit rate|encoded date|" +
            "writing library|stream size|frame rate|bit rate|duration|encoding settings|" +
            "matrix coefficients|color primaries|transfer characteristics|bits/\\(pixel)\\s*:",
    )
    private val MEDIAINFO_FIELD = Regex(
        "(?i)^(general|video|audio|text|menu|complete name|format(?:/info| profile| settings[^:]*)?|" +
            "codec id(?:/info)?|codec configuration box|file size|duration|overall bit rate(?: mode)?|" +
            "frame rate(?: mode| mode original)?|bit rate(?: mode| max)?|maximum bit rate|" +
            "minimum bit rate|nominal bit rate|width|height|display aspect ratio|pixel aspect ratio|" +
            "color space|color range|color primaries|transfer characteristics|matrix coefficients|" +
            "chroma subsampling|bit depth|bits/\\(pixel\\*frame\\)|scan type|scan order|interlacement|" +
            "stream size|track size|writing library|encoded application|writing application|encoder|" +
            "encoding settings|encoded date|tagged date|language|default|forced|disabled|" +
            "channel\\(s\\)|channel layout|channel positions|channels|sampling rate|sample rate|compression mode|" +
            "replaygain[^:]*|title|movie name|track name|handler name)\\s*:",
    )
    private val MEDIAINFO_HEADING = Regex("(?i)^(general|video|audio|text|menu|chapters)$")

    /** Raw MediaInfo dumps are reference data, not prose; they must not fill the description. */
    private fun looksLikeMediainfo(line: String): Boolean {
        if (MEDIAINFO_HEADING.matches(line)) return true
        if (MEDIAINFO_MARKER.findAll(line).count() >= 2) return true
        return MEDIAINFO_FIELD.containsMatchIn(line)
    }

    /** Groups the page's info rows into readable cards such as IMDb, torrent and media. */
    private fun sectionizeDetail(info: List<Pair<String, String>>): List<DetailSection> {
        if (info.isEmpty()) return emptyList()
        val remaining = info.toMutableList()
        val rules = listOf(
            "IMDb & ratings" to listOf(
                "imdb", "rating", "vote", "metascore", "tmdb",
            ),
            "Torrent details" to listOf(
                "type", "size", "category", "upload", "added", "approved", "seed", "leech",
                "complet", "ratio", "last active", "last activity", "last checked", "info hash",
                "file count", "scene", "freeleech", "internal", "nuked", "pieces", "announce",
                "stats", "views", "connectable",
            ),
            "Languages & subtitles" to listOf(
                "audio", "language", "subtitle",
            ),
            "Media info" to listOf(
                "genre", "year", "release", "runtime", "country", "language", "director",
                "cast", "star", "resolution", "video", "audio", "codec", "source",
                "subtitle", "encoder", "container", "duration", "quality", "bitrate",
                "screen",
            ),
        )
        val sections = mutableListOf<DetailSection>()
        rules.forEach { (title, keywords) ->
            val matched = remaining.filter { (label, _) ->
                keywords.any { keyword -> label.contains(keyword, ignoreCase = true) }
            }
            if (matched.isNotEmpty()) {
                sections += DetailSection(title, matched)
                remaining.removeAll(matched.toSet())
            }
        }
        if (remaining.isNotEmpty()) {
            sections += DetailSection("More details", remaining)
        }
        return sections
    }

    // ---- home page exclusives ----

    /**
     * The home page's Exclusives block is a carousel of:
     *   a.carousel-item[href*=torrents-details] > img[data-src] + p.carousel-text > span.carousel-text-items
     * The tooltip carries "Title | Size"; the three spans are seeders, leechers, completed.
     */
    fun parseExclusives(html: String): List<Exclusive> {
        val doc = Jsoup.parse(html)
        val cards = doc.select(".exclusives .carousel a.carousel-item, .exclusives a.carousel-item")
            .ifEmpty { doc.select("a.carousel-item") }
            .toList()

        return cards.mapNotNull { anchor ->
            val href = anchor.attr("href")
            val id = Regex("id=(\\d+)").find(href)?.groupValues?.get(1) ?: return@mapNotNull null
            val tooltip = anchor.attr("data-tooltip").ifBlank { anchor.attr("title") }.trim()
            val cut = tooltip.lastIndexOf(" | ")
            val title = (if (cut > 0) tooltip.substring(0, cut) else tooltip).trim()
            val size = if (cut > 0) tooltip.substring(cut + 3).trim() else ""
            val img = anchor.selectFirst("img")
            val poster = img?.attr("data-src").orEmpty().ifBlank { img?.attr("src").orEmpty() }
                .let { Tbd.absoluteUrl(it) }
            val counts = anchor.select("span.carousel-text-items")
                .mapNotNull { it.text().filter(Char::isDigit).toIntOrNull() }
            if (title.isEmpty() && poster.isEmpty()) return@mapNotNull null

            Exclusive(
                id = id,
                title = title,
                size = size,
                posterUrl = poster,
                seeders = counts.getOrNull(0) ?: 0,
                leechers = counts.getOrNull(1) ?: 0,
                completed = counts.getOrNull(2) ?: 0,
            )
        }.distinctBy { it.id }
    }

    // ---- account details ----

    /**
     * account-details.php shows the user card with:
     *   img.avatar, .card-title .tbdrank (username), the next .tbdrank (rank),
     *   table.profile-info-table tr > td(label) + td(value),
     *   and the profile panel's .cr-label / .cr-value pairs (Joined, Country, ...).
     */
    fun parseAccount(html: String): UserProfile {
        val doc = Jsoup.parse(html)

        val table = doc.selectFirst("table.profile-info-table")
        val card = table?.closest(".card") ?: doc.selectFirst("#left-block") ?: doc.body()

        val nameNode = card.selectFirst(".card-title .tbdrank")
            ?: doc.selectFirst(".profile-tib-container h5 .tbdrank")
            ?: doc.selectFirst(".tbdrank")
        val username = nameNode?.text()?.trim().orEmpty()

        val rank = card.select(".tbdrank").firstOrNull { !it.text().trim().equals(username, ignoreCase = true) }
            ?.text()?.trim().orEmpty()
            .ifEmpty {
                doc.selectFirst(".u-rank-text")?.text()?.trim().orEmpty()
            }

        val avatarNode = doc.selectFirst("img.up-avatar") ?: doc.selectFirst("img.avatar")
        val avatar = avatarNode?.let {
            val og = it.attr("data-src-og").trim()
            if (og.isNotEmpty()) og else it.attr("src").trim()
        }.orEmpty().let { if (it.contains("transparent-sq")) "" else Tbd.absoluteUrl(it) }

        val rows = table?.select("tr")?.mapNotNull { row ->
            val cells = row.select("td")
            if (cells.size < 2) return@mapNotNull null
            val label = clean(cells[0].text())
            var value = clean(cells[1].text())
            if (label.isEmpty() || value.isEmpty()) return@mapNotNull null
            // The Activity row carries "↑ ... ↓ ..." placeholders filled in by AJAX.
            if (value.contains("...")) value = value.replace("...", "–")
            label to value
        }.orEmpty().distinctBy { it.first }

        val extra = doc.select(".cr-wrapper").mapNotNull { block ->
            val label = clean(block.selectFirst(".cr-label")?.text())
            val raw = clean(block.selectFirst(".cr-value")?.text())
            val value = raw.removePrefix(":").trim()
            if (label.isEmpty() || value.isEmpty() || value == "-") null else label to value
        }.distinctBy { it.first }

        return UserProfile(
            username = username,
            rank = rank,
            avatarUrl = avatar,
            rows = rows,
            extra = extra,
        )
    }

    // ---- activity page ----

    /**
     * activities.php renders the live counters in its section titles:
     *   "Currently Seeding (13)" / "Currently Leeching (0)"
     * followed by a simple-data-table with one row per torrent. The account page only
     * carries "↑ ... ↓ ..." placeholders, so the profile combines both pages.
     */
    fun parseActivity(html: String): ActivityInfo {
        val doc = Jsoup.parse(html)

        fun section(id: String): List<ActivityTorrent> {
            val heading = doc.selectFirst("#$id") ?: return emptyList()
            val panel = heading.closest(".card-panel") ?: heading.parent() ?: return emptyList()
            val table = panel.selectFirst("table") ?: return emptyList()
            return table.select("tr").drop(1).mapNotNull { row ->
                val link = row.selectFirst("a.torrent-name") ?: row.selectFirst("a[href*='torrents-details.php']")
                    ?: return@mapNotNull null
                val idValue = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                    ?: return@mapNotNull null
                val cells = row.children().toList().filter { it.tagName() == "td" }
                val titleCell = cells.firstOrNull()?.text().orEmpty()
                ActivityTorrent(
                    id = idValue,
                    title = clean(link.text()),
                    size = SIZE.find(titleCell)?.value.orEmpty(),
                    seedtime = clean(cells.getOrNull(1)?.text()),
                    downloaded = clean(cells.getOrNull(2)?.text()),
                    uploaded = clean(cells.getOrNull(3)?.text()),
                    ratio = clean(cells.getOrNull(4)?.text()),
                )
            }
        }

        val seedingHeading = doc.selectFirst("#seeding")?.text().orEmpty()
        val leechingHeading = doc.selectFirst("#leeching")?.text().orEmpty()
        val seedingItems = section("seeding")
        val leechingItems = section("leeching")

        return ActivityInfo(
            seeding = Regex("\\((\\d+)\\)").find(seedingHeading)?.groupValues?.get(1)?.toIntOrNull()
                ?: seedingItems.size,
            leeching = Regex("\\((\\d+)\\)").find(leechingHeading)?.groupValues?.get(1)?.toIntOrNull()
                ?: leechingItems.size,
            seedingItems = seedingItems,
            leechingItems = leechingItems,
        )
    }

    // ---- forums ----

    /**
     * forums.php is a stack of cards: the first one is "Latest Forum Topics", then one
     * card per group ("Forum: TBD", "Forum: General discussion", ...). Section links use
     * forums.php?action=viewforum&forumid=N.
     */
    fun parseForums(html: String): ForumsPage {
        val doc = Jsoup.parse(html)
        val latestTable = doc.select("table.simple-data-table").firstOrNull { table ->
            table.selectFirst("a[href*='action=viewtopic']") != null
        }
        val latest = latestTable?.select("tr")?.drop(1)?.mapNotNull { parseForumTopicRow(it) }.orEmpty()

        val groups = doc.select(".card-panel").mapNotNull { panel ->
            val heading = panel.selectFirst(".content-title h6")?.text()?.trim().orEmpty()
            if (!heading.startsWith("Forum:", ignoreCase = true)) return@mapNotNull null
            val group = heading.substringAfter(':').trim()
            val sections = panel.select("table.table-main tbody tr, table.striped tbody tr")
                .mapNotNull { parseForumSectionRow(it, group) }
                .distinctBy { it.id }
            if (sections.isEmpty()) null else ForumGroup(group, sections)
        }

        return ForumsPage(latest = latest, groups = groups)
    }

    private fun parseForumTopicRow(row: Element): ForumTopicSummary? {
        val link = row.selectFirst("a[href*='action=viewtopic']") ?: return null
        val id = Regex("topicid=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
            ?: return null
        val title = clean(link.text())
        if (title.isEmpty()) return null
        val cells = row.children().toList().filter { it.tagName() == "td" }
        val pinned = row.select("img[src*='sticky'], img[alt*='Pinned'], img[title*='Pinned']").isNotEmpty()
        return ForumTopicSummary(
            id = id,
            title = title,
            views = clean(cells.getOrNull(1)?.text()),
            replies = clean(cells.getOrNull(2)?.text()),
            lastPost = clean(cells.getOrNull(3)?.text()),
            pinned = pinned,
        )
    }

    private fun parseForumSectionRow(row: Element, group: String): ForumSection? {
        val link = row.selectFirst("a[href*='action=viewforum']") ?: return null
        val id = Regex("forumid=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
            ?: return null
        val title = clean(link.text())
        if (title.isEmpty()) return null
        val cells = row.children().toList().filter { it.tagName() == "td" }
        return ForumSection(
            id = id,
            group = group,
            title = title,
            description = clean(row.selectFirst(".section-description")?.text()),
            topics = clean(cells.getOrNull(1)?.text()),
            posts = clean(cells.getOrNull(2)?.text()),
            lastActivity = clean(cells.getOrNull(3)?.text()),
        )
    }

    /**
     * A forum section page lists its topics in a table (or striped rows). The parser keys
     * on viewtopic links and fills the surrounding table cells, so it tolerates both the
     * current markup and the simpler striped variant.
     */
    fun parseForumBoard(html: String, forumId: String, page: Int): ForumBoard {
        val doc = Jsoup.parse(html)
        val title = clean(
            doc.selectFirst(".forum-page-title h6")?.text()
                ?: doc.selectFirst(".content-title h6")?.text()
                ?: doc.title().substringBefore(" - "),
        )

        val topics = LinkedHashSet<Element>()
        doc.select("tr, .forum-topic-row, .topic-row").forEach { row ->
            if (row.selectFirst("a[href*='action=viewtopic']") != null) topics += row
        }
        val items = topics.mapNotNull { parseForumTopicRow(it) }.distinctBy { it.id }

        val pages = doc.select("a[href*='page=']").mapNotNull {
            Regex("page=(\\d+)").find(it.attr("href"))?.groupValues?.get(1)?.toIntOrNull()
        }

        return ForumBoard(
            id = forumId,
            title = title,
            topics = items,
            page = page,
            hasNext = pages.any { it > page },
        )
    }

    /**
     * A topic page renders one .post-container per post. The first .posted-by block is the
     * desktop author column; the mobile duplicate follows it, so only the first link is
     * used. The post body is the inner .post-body inside .post-body.container.
     */
    fun parseForumTopic(html: String, topicId: String, page: Int): ForumTopicPage {
        val doc = Jsoup.parse(html)
        val title = clean(
            doc.selectFirst(".forum-page-title h6")?.text()
                ?: doc.selectFirst(".content-title h6")?.text()
                ?: doc.title().substringBefore(" - "),
        )

        val posts = doc.select(".post-container").mapIndexedNotNull { index, container ->
            val postId = container.parent()?.id()?.removePrefix("post").orEmpty()
                .ifBlank { (index + 1).toString() }
            val authorLink = container.selectFirst(
                ".posted-by a[href*='account-details'], .posted-by .tbdrank",
            )
            val author = clean(authorLink?.selectFirst(".tbdrank")?.text() ?: authorLink?.text())
            val rank = clean(
                container.selectFirst(".poster-rank")?.text()
                    ?: container.selectFirst(".userinfo")?.text(),
            )
            val posted = container.selectFirst(".posted-on [data-tooltip]")?.attr("data-tooltip")
                ?.takeIf { it.isNotBlank() }
                ?: clean(container.selectFirst(".posted-on")?.text())
            val bodyNode = container.selectFirst(".post-body .post-body")
                ?: container.selectFirst(".post-body")
            // Real quotes on the site are div.quote-block > .title ("X wrote:") + a > .body;
            // plain blockquote is kept as a fallback for other themes.
            val quoteNode = bodyNode?.selectFirst("blockquote, .quote-block, .quote, .quoted, .quote-message")
            var quote = ""
            var quoteAuthor = ""
            if (quoteNode != null) {
                val titleNode = quoteNode.selectFirst(".title")
                quoteAuthor = cleanText(titleNode?.selectFirst("b")?.text().orEmpty())
                    .ifEmpty { cleanText(titleNode?.text().orEmpty()) }
                    .let { it.replace(Regex("\\s*wrote\\s*:?\\s*$", RegexOption.IGNORE_CASE), "").trim() }
                val quotedBody = quoteNode.selectFirst(".body") ?: quoteNode
                quote = htmlBlockText(quotedBody)
                quoteNode.remove()
            }
            val body = bodyNode?.let(::htmlBlockText).orEmpty()
            val likes = clean(container.selectFirst(".likebtn span")?.text())
            if (author.isEmpty() && body.isEmpty()) return@mapIndexedNotNull null
            ForumPost(
                id = postId,
                author = author,
                rank = rank,
                posted = posted,
                body = body,
                likes = likes,
                quote = quote,
                quoteAuthor = quoteAuthor,
            )
        }

        val pages = doc.select("a[href*='page=']").mapNotNull {
            Regex("page=(\\d+)").find(it.attr("href"))?.groupValues?.get(1)?.toIntOrNull()
        }

        return ForumTopicPage(
            id = topicId,
            title = title,
            posts = posts,
            page = page,
            hasNext = pages.any { it > page },
        )
    }

    /** True when body looks like the site's sign-in/verification page rather than an app page. */
    fun looksLikeLogin(html: String): Boolean {
        if (html.isBlank()) return true
        val lower = html.lowercase()
        if (lower.contains("just a moment") || lower.contains("performing security verification")) return true
        if (doc(html).selectFirst("form[action*=account-login], #account-login-form, input[name=password]") != null) return true
        return !lower.contains("account-logout.php") && !lower.contains("profile-info-table") &&
            !lower.contains("x_auth")
    }

    private fun doc(html: String): Element = Jsoup.parse(html)

    // ---- helpers ----

    private val SIZE = Regex("""\d+(\.\d+)?\s*(B|KiB|MiB|GiB|TiB|KB|MB|GB|TB)\b""")

    private fun section(text: String, label: String, next: String): String {
        val end = Regex.escape(next)
        return Regex("""${Regex.escape(label)}\s*(.+?)\s*$end""")
            .find(text)
            ?.groupValues
            ?.get(1)
            ?.trim()
            .orEmpty()
    }

    private fun digits(text: String?): Int =
        text?.filter { it.isDigit() }?.toIntOrNull() ?: 0

    /** Strips the Material icon ligatures the site renders inside text cells. */
    private fun clean(text: String?): String = text.orEmpty()
        .replace(
            Regex(
                "\\b(insert_drive_file|file_upload|file_download|done_all|visibility|" +
                    "card_giftcard|more_horiz|arrow_drop_up|arrow_drop_down)\\b"
            ),
            " ",
        )
        .replace(Regex("\\s+"), " ")
        .trim()
}
