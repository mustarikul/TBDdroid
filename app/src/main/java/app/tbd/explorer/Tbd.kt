package app.tbd.explorer

import android.content.Context
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.io.File

/** Endpoints and constants verified against the live site. */
object Tbd {
    const val BASE = "https://www.torrentbd.net"
    const val LOGIN_PAGE = "$BASE/account-login.php"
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

    fun hasSessionCookie(): Boolean {
        val raw = runCatching { android.webkit.CookieManager.getInstance().getCookie(BASE) }
            .getOrNull()
            .orEmpty()
        return raw.contains("x_auth=") || raw.contains("user=")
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

/**
 * Parses the HTML table returned by /ajsearch.php. Selectors confirmed against live
 * markup: a.ttorr-title, div[title='File Size'], div[title='Seeders online'],
 * div[title='Leechers'], div[title='Total completed'], a[href^='download.php'].
 */
object TbdParser {

    fun parseSearch(html: String, page: Int): SearchPage {
        val doc = Jsoup.parse(html)
        val total = doc.selectFirst(".kuddus-results-counter")
            ?.text()
            ?.let { Regex("\\d[\\d,]*").find(it)?.value?.replace(",", "")?.toIntOrNull() }

        val rows = doc.select("table.kuddus-torrents-table tr")
        val items = rows.mapNotNull { parseRow(it) }.filter { it.id.isNotEmpty() }

        val hasNext = doc.select(".aj-paginator[data-paginate-to]")
            .mapNotNull { it.attr("data-paginate-to").toIntOrNull() }
            .any { it > page }

        return SearchPage(total = total, items = items, page = page, hasNext = hasNext)
    }

    private fun parseRow(row: Element): Torrent? {
        val link = row.selectFirst("a.ttorr-title") ?: return null
        val title = link.text().trim()
        if (title.isEmpty()) return null

        val downloadHref = row.selectFirst("a[href^='download.php']")?.attr("href").orEmpty()
        val id = Regex("id=(\\d+)").find(downloadHref)?.groupValues?.get(1).orEmpty()

        val category = row.selectFirst("img.cat-pic-img")?.attr("title").orEmpty()

        val size = row.selectFirst("div[title='File Size']")
            ?.text()
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()

        val uploaderBlock = row.selectFirst("div.uploaded-by")
        val uploader = uploaderBlock?.selectFirst("a")?.text().orEmpty()
        val added = uploaderBlock?.selectFirst("span[title]")?.attr("title").orEmpty()

        val freeleech = row.select("img").any {
            it.attr("title").startsWith("FreeLeech") || it.attr("src").contains("free.gif")
        }

        return Torrent(
            id = id,
            title = title,
            category = category,
            size = size,
            seeders = digits(row.selectFirst("div[title='Seeders online']")?.text()),
            leechers = digits(row.selectFirst("div[title='Leechers']")?.text()),
            completed = digits(row.selectFirst("div[title='Total completed']")?.text()),
            uploader = uploader,
            added = added,
            freeleech = freeleech,
        )
    }

    private fun digits(text: String?): Int =
        text?.filter { it.isDigit() }?.toIntOrNull() ?: 0
}
