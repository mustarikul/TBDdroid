package app.tbd.explorer

import android.content.Context
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.io.File

/** Endpoints and constants verified against the live site. */
object Tbd {
    const val BASE = "https://www.torrentbd.net"
    const val LOGIN_PAGE = "$BASE/account-login.php"
    const val ACCOUNT_PAGE = "$BASE/account-details.php"
    const val HOME_PAGE = "$BASE/index.php"
    const val AJAX_SEARCH = "/ajsearch.php"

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

data class DownloadItem(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val modified: Long,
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

/** The torrent's own page: its info table and the files inside the torrent. */
data class TorrentDetail(
    val id: String,
    val title: String,
    val posterUrl: String,
    val info: List<Pair<String, String>>,
    val files: List<Pair<String, String>>,
    val downloadId: String,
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

/** The signed-in user's card from account-details.php. */
data class UserProfile(
    val username: String,
    val rank: String,
    val avatarUrl: String,
    val rows: List<Pair<String, String>>,
    val extra: List<Pair<String, String>>,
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

    fun parseTorrentDetail(html: String, id: String): TorrentDetail {
        val doc = Jsoup.parse(html)

        val info = doc.select("table.torrent-info tr").mapNotNull { row ->
            val text = row.text().trim()
            val colon = text.indexOf(':')
            if (colon <= 0) {
                null
            } else {
                val key = text.substring(0, colon).trim()
                val value = text.substring(colon + 1).trim()
                // Some rows are only Material icon ligatures (Subtitle, Swarm Speed, Stats).
                val iconJunk = listOf(
                    "more_horiz", "arrow_drop_up", "arrow_drop_down", "arrow_drop",
                    "visibility", "card_giftcard", "file_download", "info_outline",
                )
                val junk = iconJunk.any { value.contains(it) }
                if (key.isEmpty() || value.isEmpty() || junk) null else key to value
            }
        }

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

        return TorrentDetail(
            id = id,
            title = doc.title().removeSuffix(" - TorrentBD").trim(),
            posterUrl = doc.selectFirst("img.pposter")?.attr("src").orEmpty(),
            info = info,
            files = files,
            downloadId = downloadId,
        )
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
