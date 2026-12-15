package app.tbd.explorer

import android.content.Context
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.io.File

/** Everything we know about the site's endpoints lives here. */
object Tbd {
    const val BASE = "https://www.torrentbd.net"
    const val LOGIN_PAGE = "$BASE/login.php"

    /** Form fields accepted by /ajtakelogin.php (phase 1 = id+pass, phase 2 = otp). */
    const val AJAX_LOGIN = "/ajtakelogin.php"
    const val AJAX_SEARCH = "/ajsearch.php"

    /** Categories are the values of searchParams[torrentcats][] on the site. */
    val CATEGORIES = listOf(
        "" to "All",
        "Movies" to "Movies",
        "TV" to "TV",
        "Music" to "Music",
        "Games" to "Games",
        "Anime" to "Anime",
        "65" to "Software",
    )

    val SORTS = listOf(
        "seeders" to "Seeders",
        "added" to "Newest",
        "leechers" to "Leechers",
        "size" to "Size",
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

    fun fileName(title: String, id: String): String {
        val clean = title
            .replace(Regex("[^A-Za-z0-9]+"), " ")
            .trim()
            .replace(' ', '_')
            .take(80)
            .ifBlank { "torrent" }
        return "${clean}-$id.torrent"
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
 * The search endpoint returns an HTML table (same markup the old qBittorrent plugin parsed).
 * Row shape:
 *   td > img.cat-pic-img[title="Movies: 1080p Blu-Ray"]
 *   td > a.ttorr-title[href="torrents-details.php?id=.."]
 *      > div[title="File Size"], div.uploaded-by, div[title="Seeders online"], div[title="Leechers"]
 *   td > a[href="download.php?id=.."]
 */
object TbdParser {

    fun parseSearch(html: String, page: Int): SearchPage {
        val doc = Jsoup.parse(html)
        val total = doc.selectFirst(".kuddus-results-counter")
            ?.text()
            ?.let { Regex("\\d[\\d,]*").find(it)?.value?.replace(",", "")?.toIntOrNull() }

        val rows = doc.select("table.kuddus-torrents-table tr")

        val items = rows.mapNotNull { row -> parseRow(row) }.filter { it.id.isNotEmpty() }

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
            it.attr("title").startsWith("FreeLeech") || it.attr("src").contains("free")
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
