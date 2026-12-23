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
    const val MOVIES_PAGE = "$BASE/movies.php"
    const val TV_PAGE = "$BASE/tv.php"
    const val WATCHLISTS_PAGE = "$BASE/watchlists.php"
    const val FEATURED_PAGE = "$BASE/featured-torrents.php"
    const val FAQ_PAGE = "$BASE/faq.php"
    const val BOOKMARKS_PAGE = "$BASE/bookmarks.php"
    const val DOWNLOAD_HISTORY_PAGE = "$BASE/download-history.php"
    const val NOTIFICATIONS_PAGE = "$BASE/notifications.php"
    const val COMMENTS_PAGE = "$BASE/comments.php"
    const val REQUESTS_PAGE = "$BASE/requests.php"
    const val RESEED_PAGE = "$BASE/reseed-requests.php"
    const val SEEDBONUS_PAGE = "$BASE/seedbonus.php"
    const val SEEDBONUS_HISTORY_PAGE = "$BASE/seedbonus-history.php"
    const val SEEDBONUS_BREAKDOWN_PAGE = "$BASE/seedbonus-breakdown.php"
    const val HNR_PAGE = "$BASE/hnr.php"
    const val RULES_PAGE = "$BASE/rules.php"
    const val USER_CLASSES_PAGE = "$BASE/user-classes.php"
    const val TEAMS_PAGE = "$BASE/teams.php"
    const val TRACKER_PAGE = "$BASE/istrackerup.php"
    const val AJAX_SCRIPTS = "/ajscripts.php"
    const val GITHUB_LATEST = "https://api.github.com/repos/mustarikul/TBDdroid/releases/latest"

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

    /** Values of the home page's All / Staff Picks / Top-rated / Trending switch (field `sf`). */
    enum class HomeFilter(val value: String, val label: String) {
        ALL("All", "All"),
        STAFF_PICKS("Staff Picks", "Staff Picks"),
        TOP_RATED("Top-rated", "Top-rated"),
        TRENDING_WEEKLY("Trending Weekly", "Trending Weekly"),
        TRENDING_MONTHLY("Trending Monthly", "Trending Monthly"),
        TRENDING_QUARTERLY("Trending Quarterly", "Trending Quarterly"),
        TRENDING_YEARLY("Trending Yearly", "Trending Yearly"),
    }

    /** Special filters offered by Khoj (ajsearch.php) per scope. */
    val TORRENT_SPECIALS = listOf(
        "todays_torrent" to "Today's Torrents",
        "last_3_days" to "Last 3 days",
        "trending" to "Trending",
        "all_torrent" to "Show All",
    )
    val MOVIE_SPECIALS = listOf(
        "new_movies" to "Newly Released",
        "blockbuster_movies" to "Top-Rated",
        "trending_movies" to "Trending in TBD",
    )
    val SERIES_SPECIALS = listOf(
        "new_series" to "Newly Released",
        "trending_series" to "Trending in TBD",
    )

    /** Option values of the forums search section filter (field `searchParams[genre]`). */
    val FORUM_SECTIONS = listOf(
        "29" to "Anime & Manga",
        "8" to "Announcements",
        "14" to "Buy n Sell",
        "33" to "Connection Issues",
        "38" to "Game Issues",
        "23" to "Game Tips",
        "27" to "Games",
        "22" to "Hacking Tips",
        "4" to "Introduce Yourself",
        "26" to "ISP Queries",
        "31" to "Miscellaneous",
        "28" to "Movies & Shows",
        "9" to "My collection",
        "35" to "PC & Hardware Recommendation",
        "13" to "Pc Tips",
        "36" to "Router Recommendation",
        "1" to "Rules & Regulations",
        "42" to "Seedbox",
        "25" to "Site Issues",
        "40" to "Tutorials",
        "12" to "Upload Competition",
        "2" to "Upload Issues",
    )

    /** Filter option values on movies.php?module=filter. */
    val MEDIA_GENRES = listOf(
        "Action", "Adventure", "Animation", "Comedy", "Crime", "Drama", "Fantasy",
        "History", "Horror", "Musical", "Mystery", "Romance", "Sci-Fi", "Thriller",
        "War", "Western",
    )
    val MOVIE_LANGUAGES = listOf(
        "Bengali", "Hindi", "French", "English", "Japanese", "Korean", "Spanish",
        "Tamil", "Telugu",
    )
    val TV_NETWORKS = listOf(
        "ABC", "AMC", "Amazon Prime", "BBC (All)", "CBS", "FOX", "HBO", "History",
        "Hulu", "NBC", "Netflix", "Showtime", "Starz", "Syfy", "TBS", "The CW",
        "Youtube Premium",
    )

    /** Search scopes: the option values of #kuddus-searchtype on the site. */
    enum class SearchScope(val value: String, val label: String) {
        TORRENTS("torrents", "Torrents"),
        MOVIES("movies", "Movies"),
        SERIES("series", "TV Series"),
        FORUMS("forums", "Forums"),
        FAQ("faq", "FAQ"),
        USERS("users", "Users"),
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

    enum class MediaModule(val value: String, val label: String) {
        NEW("new", "New"),
        TRENDING("trending", "Trending"),
        FILTER("filter", "Filter"),
    }

    /** Requests page sort switch (`?sort=`). */
    enum class RequestSort(val value: String, val label: String) {
        REWARD("bounty", "Reward"),
        VOTES("votes", "Votes"),
        ADDED("added", "Added"),
        FULFILLED("filled", "Fulfilled"),
    }

    /** The two offline-cacheable reference pages. */
    enum class ReferenceKind(val path: String, val label: String) {
        RULES("rules.php", "Rules"),
        FAQ("faq.php", "FAQ"),
    }

    /** Optional filters for movies.php?module=filter and tv.php?module=filter. */
    data class MediaFilter(
        val query: String = "",
        val yearFrom: String = "",
        val yearTo: String = "",
        val language: String = "",
        val genre: String = "",
        val network: String = "",
        val topRated: Boolean = false,
        val allTimeHits: Boolean = false,
        val director: String = "",
        val actor: String = "",
    )

    fun mediaUrl(
        kind: MediaKind,
        module: MediaModule,
        page: Int = 1,
        filter: MediaFilter = MediaFilter(),
    ): String {
        val params = mutableListOf<Pair<String, String>>()
        when (module) {
            MediaModule.NEW -> params += "module" to "new"
            MediaModule.TRENDING -> params += "module" to "trending"
            MediaModule.FILTER -> {
                params += "module" to "filter"
                if (filter.query.isNotBlank()) params += "itt" to filter.query.trim()
                if (filter.yearFrom.isNotBlank()) params += "iyf" to filter.yearFrom.trim()
                if (filter.yearTo.isNotBlank()) params += "iyt" to filter.yearTo.trim()
                if (filter.language.isNotBlank()) params += "ln" to filter.language
                if (filter.genre.isNotBlank()) params += "gn" to filter.genre
                if (filter.network.isNotBlank()) params += "ntw" to filter.network
                if (filter.director.isNotBlank()) params += "dr" to filter.director
                if (filter.actor.isNotBlank()) params += "pr" to filter.actor
                if (filter.topRated) params += "sort" to "gbb"
                if (filter.allTimeHits) params += "goat" to "1"
            }
        }
        if (page > 1 && module != MediaModule.TRENDING) params += "page" to page.toString()
        val query = params.joinToString("&") { (key, value) ->
            java.net.URLEncoder.encode(key, "UTF-8") + "=" + java.net.URLEncoder.encode(value, "UTF-8")
        }
        return "$BASE/${kind.path}" + if (query.isEmpty()) "" else "?$query"
    }

    /** Appends the page number to a catalogue URL (used for filmography lists). */
    fun mediaPageUrl(url: String, page: Int): String {
        val full = absoluteUrl(url)
        if (page <= 1) return full
        return if (full.contains("page=")) {
            Regex("([?&])page=\\d+").replace(full) { "${it.groupValues[1]}page=$page" }
        } else {
            full + (if (full.contains('?')) "&" else "?") + "page=$page"
        }
    }

    fun mediaDetailUrl(kind: MediaKind, id: String): String =
        "$BASE/${kind.path}?module=torrents&id=$id"

    fun watchlistsUrl(kind: MediaKind): String =
        "$WATCHLISTS_PAGE?type=" + if (kind == MediaKind.MOVIE) "movie" else "series"

    fun featuredUrl(previous: Boolean): String =
        FEATURED_PAGE + if (previous) "?previous=1" else ""

    fun downloadHistoryUrl(query: String, page: Int): String {
        val params = mutableListOf<Pair<String, String>>()
        if (query.isNotBlank()) params += "torrent" to query.trim()
        if (page > 1) params += "page" to page.toString()
        return queryUrl(DOWNLOAD_HISTORY_PAGE, params)
    }

    fun notificationsUrl(query: String = ""): String {
        val params = if (query.isBlank()) emptyList() else listOf("search" to query.trim())
        return queryUrl(NOTIFICATIONS_PAGE, params)
    }

    fun commentsUrl(torrentId: String, page: Int): String =
        "$COMMENTS_PAGE?type=torrent&id=$torrentId" + if (page > 1) "&page=$page" else ""

    fun requestsUrl(
        sort: RequestSort = RequestSort.REWARD,
        query: String = "",
        category: String = "",
        mineUserId: String = "",
        page: Int = 1,
    ): String {
        val params = mutableListOf<Pair<String, String>>()
        params += "sort" to sort.value
        if (query.isNotBlank()) params += "reqname" to query.trim()
        if (category.isNotBlank()) params += "reqcat" to category.trim()
        if (mineUserId.isNotBlank()) params += "user_id" to mineUserId.trim()
        if (page > 1) params += "page" to page.toString()
        return queryUrl(REQUESTS_PAGE, params)
    }

    fun requestDetailUrl(id: String): String = "$REQUESTS_PAGE?module=show&id=$id"

    fun reseedUrl(page: Int): String =
        RESEED_PAGE + if (page > 1) "?page=$page" else ""

    fun seedbonusHistoryUrl(page: Int): String =
        SEEDBONUS_HISTORY_PAGE + if (page > 1) "?page=$page" else ""

    fun seedbonusBreakdownUrl(): String = SEEDBONUS_BREAKDOWN_PAGE

    fun hnrUrl(): String = HNR_PAGE

    fun referenceUrl(kind: ReferenceKind): String =
        if (kind == ReferenceKind.RULES) RULES_PAGE else FAQ_PAGE

    fun trackerUrl(userId: String): String =
        TRACKER_PAGE + if (userId.isBlank()) "" else "?user_id=$userId"

    private fun queryUrl(base: String, params: List<Pair<String, String>>): String {
        if (params.isEmpty()) return base
        val query = params.joinToString("&") { (key, value) ->
            java.net.URLEncoder.encode(key, "UTF-8") + "=" + java.net.URLEncoder.encode(value, "UTF-8")
        }
        return "$base?$query"
    }

    fun userProfileUrl(id: String): String =
        if (id.isBlank()) ACCOUNT_PAGE else "$ACCOUNT_PAGE?id=$id"

    fun faqUrl(url: String): String = absoluteUrl(url)

    /** Converts a YouTube embed URL from the site's #trailer-frame into a watchable URL. */
    fun trailerWatchUrl(src: String): String {
        val value = src.trim()
        if (value.isBlank()) return ""
        val id = Regex("(?:youtube(?:-nocookie)?\\.com/(?:embed/|watch\\?v=)|youtu\\.be/)([A-Za-z0-9_-]{6,})")
            .find(value)
            ?.groupValues
            ?.get(1)
        return when {
            id != null -> "https://www.youtube.com/watch?v=$id"
            value.startsWith("http://") || value.startsWith("https://") -> value
            value.startsWith("//") -> "https:$value"
            else -> ""
        }
    }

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
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/TBDdroid")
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
            return SavedTorrent(name, uri, "Download/TBDdroid/$name")
        }

        @Suppress("DEPRECATION")
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "TBDdroid",
        )
        if (!dir.exists() && !dir.mkdirs()) throw IOException("Could not create the Download/TBDdroid folder")
        var file = File(dir, name)
        var index = 1
        while (file.exists()) {
            val suffix = name.substringAfterLast('.', "")
            val base = name.removeSuffix(if (suffix.isEmpty()) "" else ".$suffix")
            file = File(dir, if (suffix.isEmpty()) "$base ($index)" else "$base ($index).$suffix")
            index++
        }
        file.writeBytes(bytes)
        return SavedTorrent(file.name, Uri.fromFile(file), "Download/TBDdroid/${file.name}")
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

/** A rating chip that links to its source (IMDb, Rotten Tomatoes, ...). */
data class MediaRating(
    val label: String,
    val value: String,
    val url: String = "",
)

/** A director / writer / star name with an optional filmography link. */
data class MediaCredit(
    val name: String,
    val url: String = "",
)

/** One row of the title page's facts (Released, Seasons, Network, ...). */
data class SearchFilters(
    val special: String = "",
    val categories: Set<String> = emptySet(),
    val sort: String = "time",
    val freeleech: Boolean = false,
    val internalOnly: Boolean = false,
    val activeOnly: Boolean = false,
    val yearFrom: String = "",
    val yearTo: String = "",
    val minRating: String = "",
    val deepSearch: Boolean = false,
    val forumSection: String = "",
    val genre: String = "",
)

data class ForumSearchResult(
    val topicId: String,
    val title: String,
    val meta: String,
)

data class FaqResult(
    val id: String,
    val title: String,
    val url: String,
)

data class UserResult(
    val id: String,
    val username: String,
    val rank: String,
    val details: String,
)

/** The parsed answer of ajsearch.php for one scope. */
data class SearchResponse(
    val page: Int,
    val total: Int? = null,
    val hasNext: Boolean = false,
    val torrents: List<Torrent> = emptyList(),
    val media: List<MediaItem> = emptyList(),
    val topics: List<ForumSearchResult> = emptyList(),
    val faqs: List<FaqResult> = emptyList(),
    val users: List<UserResult> = emptyList(),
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
    val title: String = "",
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
    val ratings: List<MediaRating> = emptyList(),
    val torrents: List<MediaTorrent> = emptyList(),
    val trailerUrl: String = "",
    val similar: List<MediaItem> = emptyList(),
    val directors: List<MediaCredit> = emptyList(),
    val writers: List<MediaCredit> = emptyList(),
    val cast: List<MediaCredit> = emptyList(),
    val facts: List<Pair<String, String>> = emptyList(),
    /** Site content id used by the rating and watchlist forms, when present. */
    val icId: String = "",
    /** The signed-in user's own rating (10-100), when one was pre-filled. */
    val myRating: Int? = null,
    /** Existing watchlists of this kind: id to display name. */
    val watchlists: List<Pair<String, String>> = emptyList(),
)

/** Who uploaded a torrent, with rank, reputation and badges from its page. */
data class UploaderInfo(
    val name: String,
    val userId: String = "",
    val rank: String = "",
    val reputation: String = "",
    val badges: List<String> = emptyList(),
    val anonymous: Boolean = false,
)

/** One list on watchlists.php with the titles saved in it. */
data class Watchlist(
    val name: String,
    val items: List<MediaItem> = emptyList(),
    val id: String = "",
)

/** One row on featured-torrents.php (current queue or the previous archive). */
data class FeaturedTorrent(
    val id: String,
    val title: String,
    val addedBy: String = "",
    val addedOn: String = "",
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
    /** Watchable YouTube URL from the page's #trailer-frame, empty when absent. */
    val trailerUrl: String = "",
    /** Source page per rating label (IMDb, Rotten Tomatoes, Metacritic, TMDb). */
    val ratingLinks: Map<String, String> = emptyMap(),
    /** Uploader strip: name, user id, rank, reputation and badges. */
    val uploader: UploaderInfo? = null,
    /** Participation state: bookmark flag, content id, available action buttons. */
    val action: TorrentActionInfo = TorrentActionInfo(),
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
    val stats: List<Pair<String, String>> = emptyList(),
)

// ---------------------------------------------------------------- personal / community

data class BookmarkTopic(
    val id: String,
    val title: String,
    val meta: String = "",
)

data class BookmarksPage(
    val torrents: List<Torrent> = emptyList(),
    val topics: List<BookmarkTopic> = emptyList(),
)

data class DownloadHistoryItem(
    val id: String,
    val title: String,
    val uploader: String = "",
    val size: String = "",
    val completedOn: String = "",
    val seedTime: String = "",
    val active: Boolean = false,
)

data class DownloadHistoryPage(
    val items: List<DownloadHistoryItem> = emptyList(),
    val page: Int = 1,
    val hasNext: Boolean = false,
)

enum class RecentKind { TORRENT, TOPIC, MEDIA }

/** One locally remembered recently opened torrent, forum topic or title page. */
data class RecentItem(
    val kind: RecentKind,
    val id: String,
    val title: String,
    val subtitle: String = "",
    val mediaKind: Tbd.MediaKind = Tbd.MediaKind.MOVIE,
    val url: String = "",
)

data class NotificationItem(
    val id: String,
    val title: String,
    val time: String = "",
    val url: String = "",
    val unread: Boolean = false,
    val kind: String = "",
)

data class CommentItem(
    val id: String,
    val author: String,
    val userId: String = "",
    val rank: String = "",
    val time: String = "",
    val body: String = "",
)

data class CommentPage(
    val items: List<CommentItem> = emptyList(),
    val page: Int = 1,
    val hasNext: Boolean = false,
    val total: Int? = null,
)

data class RequestItem(
    val id: String,
    val title: String,
    val bounty: String = "",
    val seedbonus: String = "",
    val votes: String = "",
    val addedBy: String = "",
    val expiry: String = "",
    val category: String = "",
)

data class RequestsPage(
    val items: List<RequestItem> = emptyList(),
    val page: Int = 1,
    val hasNext: Boolean = false,
    val categories: List<Pair<String, String>> = emptyList(),
)

data class RequestDetail(
    val id: String,
    val title: String,
    val rows: List<Pair<String, String>> = emptyList(),
    val description: String = "",
    val url: String = "",
    val requester: String = "",
    val votes: String = "",
    val canVote: Boolean = false,
    val canFill: Boolean = false,
    val hasDelete: Boolean = false,
    val hasDiscard: Boolean = false,
    val hasReset: Boolean = false,
)

data class ReseedRequest(
    val torrentId: String,
    val title: String,
    val requester: String = "",
    val validTill: String = "",
    val reward: String = "",
)

data class ReseedPage(
    val items: List<ReseedRequest> = emptyList(),
    val page: Int = 1,
    val hasNext: Boolean = false,
)

data class SeedbonusShopItem(
    val name: String,
    val cost: String = "",
    val description: String = "",
    /** Hidden inputs (and the submit button's name/value) of the redeem form. */
    val fields: List<Pair<String, String>> = emptyList(),
    /** Extra confirmation text supplied by the site's confirm-ext form, when any. */
    val confirmText: String = "",
    /** True only when the form is a plain hidden-field redeem form we can replay. */
    val redeemable: Boolean = false,
    /** Why this item stays read-only, when it is not redeemable. */
    val note: String = "",
)

data class SeedbonusPage(
    val balance: String = "",
    val howItWorks: List<String> = emptyList(),
    val shop: List<SeedbonusShopItem> = emptyList(),
)

data class BonusHistoryItem(
    val date: String = "",
    val type: String = "",
    val points: String = "",
    val redeemValue: String = "",
    val effect: String = "",
)

data class SeedRate(
    val torrentId: String,
    val title: String,
    val rate: String = "",
    val seedtime: String = "",
    val size: String = "",
)

data class HnrItem(
    val torrentId: String,
    val title: String,
    val seedtime: String = "",
    val seedToGo: String = "",
    val data: String = "",
    /** Seedbonus cost shown by the site for the next zap, when offered. */
    val zapCost: String = "",
    val canZapCoupon: Boolean = false,
)

data class HnrPage(
    val intro: String = "",
    val items: List<HnrItem> = emptyList(),
)

data class ReferenceSection(
    val id: String,
    val title: String,
    val body: String = "",
    val url: String = "",
)

data class ReferenceDoc(
    val title: String,
    val sections: List<ReferenceSection> = emptyList(),
)

data class UserClassInfo(
    val name: String,
    val requirements: String = "",
    val perks: String = "",
)

data class TeamInfo(
    val name: String,
    val owner: String = "",
    val members: String = "",
    val description: String = "",
)

data class TrackerStatus(
    val online: Boolean?,
    val label: String,
)

data class UpdateInfo(
    val tag: String,
    val version: String,
    val url: String,
    val notes: String = "",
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
    /** Reply/follow/bookmark flags and which posts can be voted on. */
    val extra: ForumExtra = ForumExtra(),
)

/** The signed-in user's card from account-details.php. */
data class UserProfile(
    val username: String,
    val rank: String,
    val avatarUrl: String,
    val rows: List<Pair<String, String>>,
    val extra: List<Pair<String, String>>,
    val activity: ActivityInfo? = null,
    val userId: String = "",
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
            title = clean(doc.selectFirst(".content-title h6")?.text()),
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
            .ifEmpty { section(flat, "Premiered:", "Seasons:") }
        val director = section(flat, "Director:", "Writer:")
        val writer = section(flat, "Writer:", "Stars:")
        val stars = section(flat, "Stars:", "Plot:")
        val plot = Regex("Plot:\\s*(.+)$").find(flat)?.groupValues?.get(1)?.trim().orEmpty()

        val imdbUrl = doc.selectFirst("a[href*='imdb.com']")?.attr("href").orEmpty()

        val ratings = doc.select(".inl-rating")
            .mapNotNull { block ->
                val label = ratingLabel(
                    block.attr("data-tippy-content").ifBlank { block.attr("title") },
                )
                val value = ratingValue(block.selectFirst(".rating-val")?.text().orEmpty())
                if (label.isEmpty() || value.isEmpty()) return@mapNotNull null
                val href = block.selectFirst("a[href]")?.attr("href").orEmpty()
                val url = if (href.startsWith("#")) "" else Tbd.absoluteUrl(href)
                MediaRating(label = label, value = value, url = url)
            }
            .distinctBy { it.label }

        fun credits(label: String): List<MediaCredit> {
            val row = info.select(".imdb-data").firstOrNull {
                cleanText(it.selectFirst(".imdb-data-label")?.text().orEmpty()).trimEnd(':').trim()
                    .equals(label, ignoreCase = true)
            } ?: return emptyList()
            val links = row.select("a[href]").toList().filter { cleanText(it.text()).isNotEmpty() }
            if (links.isNotEmpty()) {
                return links.map {
                    MediaCredit(cleanText(it.text()), Tbd.absoluteUrl(it.attr("href")))
                }
            }
            val copy = row.clone()
            copy.select(".imdb-data-label, i.material-icons").remove()
            return cleanText(copy.text()).split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { MediaCredit(it) }
        }

        val facts = info.select(".imdb-data").mapNotNull { row ->
            val label = cleanText(row.selectFirst(".imdb-data-label")?.text().orEmpty())
                .trimEnd(':')
                .trim()
            val copy = row.clone()
            copy.select(".imdb-data-label, i.material-icons").remove()
            val value = cleanText(copy.text())
            if (label.isEmpty() || value.isEmpty()) null else label to value
        }.filterNot {
            it.first.equals("Plot", true) || it.first.equals("Director", true) ||
                it.first.equals("Writer", true) || it.first.equals("Stars", true)
        }

        val trailerUrl = doc.selectFirst("#trailer-frame")
            ?.let { Tbd.trailerWatchUrl(it.attr("src").ifBlank { it.attr("data-src") }) }
            .orEmpty()

        val similar = mutableListOf<MediaItem>()
        val similarHeading = doc.select("h6").firstOrNull {
            cleanText(it.text()).contains("Similar Picks", ignoreCase = true)
        }
        var sibling = similarHeading?.closest(".row")?.nextElementSibling()
        while (sibling != null && similar.isEmpty()) {
            sibling.select("a[href*='module=torrents']").toList()
                .filter { it.selectFirst("img.pposter") != null }
                .forEach { anchor -> parseMediaCard(anchor, kind)?.let { similar += it } }
            sibling = sibling.nextElementSibling()
        }

        val torrents = (
            doc.select("table.movie-torrents-table tbody tr").mapNotNull { parseMediaTorrent(it) } +
                doc.select("table.tv-table tbody tr").mapNotNull { parseMediaTorrent(it) }
            ).distinctBy { it.id }
        val participation = ParticipateParser.parseMediaParticipation(html)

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
            trailerUrl = trailerUrl,
            similar = similar.distinctBy { it.id },
            directors = credits("Director"),
            writers = credits("Writer"),
            cast = credits("Stars"),
            facts = facts,
            icId = participation.icId,
            myRating = participation.myRating,
            watchlists = participation.watchlists,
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

    // ---- Khoj search across scopes ----

    private fun searchTotal(doc: Document): Int? = doc.selectFirst(".kuddus-results-counter")
        ?.text()
        ?.let { Regex("\\d[\\d,]*").find(it)?.value?.replace(",", "")?.toIntOrNull() }

    private fun searchHasNext(doc: Document, page: Int): Boolean =
        doc.select(".aj-paginator[data-paginate-to]")
            .mapNotNull { it.attr("data-paginate-to").toIntOrNull() }
            .any { it > page } ||
            doc.select("a[href*='page=']").mapNotNull {
                Regex("page=(\\d+)").find(it.attr("href"))?.groupValues?.get(1)?.toIntOrNull()
            }.any { it > page }

    /** Parses ajsearch.php's answer for the chosen scope. */
    fun parseSearchResponse(
        html: String,
        scope: Tbd.SearchScope,
        page: Int,
        kind: Tbd.MediaKind = Tbd.MediaKind.MOVIE,
    ): SearchResponse {
        if (scope == Tbd.SearchScope.TORRENTS) {
            val result = parseSearch(html, page)
            return SearchResponse(
                page = page,
                total = result.total,
                hasNext = result.hasNext,
                torrents = result.items,
            )
        }
        val doc = Jsoup.parse(html)
        val total = searchTotal(doc)
        val hasNext = searchHasNext(doc, page)
        return when (scope) {
            Tbd.SearchScope.MOVIES, Tbd.SearchScope.SERIES -> SearchResponse(
                page = page,
                total = total,
                hasNext = hasNext,
                media = parseMediaSearch(doc, kind),
            )
            Tbd.SearchScope.FORUMS -> SearchResponse(
                page = page,
                total = total,
                hasNext = hasNext,
                topics = parseForumSearch(doc),
            )
            Tbd.SearchScope.FAQ -> SearchResponse(
                page = page,
                total = total,
                hasNext = false,
                faqs = parseFaqSearch(doc),
            )
            Tbd.SearchScope.USERS -> SearchResponse(
                page = page,
                total = total,
                hasNext = hasNext,
                users = parseUserSearch(doc),
            )
            Tbd.SearchScope.TORRENTS -> SearchResponse(page = page)
        }
    }

    private fun parseMediaSearch(doc: Document, kind: Tbd.MediaKind): List<MediaItem> =
        doc.select("table.media-table tr").mapNotNull { row ->
            val link = row.selectFirst("a.mtitle[href*='module=torrents']") ?: return@mapNotNull null
            val id = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                ?: return@mapNotNull null
            val raw = clean(link.text())
            if (raw.isEmpty()) return@mapNotNull null
            val yearMatch = Regex("^(.*?)\\s*\\((\\d{4})\\)\\s*$").find(raw)
            val title = yearMatch?.groupValues?.get(1)?.trim() ?: raw
            val year = yearMatch?.groupValues?.get(2).orEmpty()
            val cell = link.parent()
            val textDivs = cell?.children()?.toList()?.filter {
                it.tagName() == "div" && it.select(".inl-rating").isEmpty() &&
                    it.selectFirst("a") == null
            }?.map { clean(it.text()) }?.filter { it.isNotEmpty() }.orEmpty()
            val languageDiv = textDivs.firstOrNull { it.startsWith("Language:", true) }
            val genre = textDivs.firstOrNull {
                !it.startsWith("Language:", true) && !it.startsWith("Stars:", true) &&
                    !it.startsWith("Plot:", true)
            }.orEmpty()
            val language = languageDiv?.substringAfter(":")?.trim().orEmpty().ifEmpty {
                if (kind == Tbd.MediaKind.MOVIE &&
                    textDivs.size >= 2 && !textDivs[1].startsWith("Stars:", true)
                ) textDivs[1] else ""
            }
            val ratingBlock = row.select(".inl-rating").firstOrNull {
                val tip = it.attr("data-tippy-content").ifBlank { it.attr("data-tooltip") }
                tip.contains("imdb", true)
            } ?: row.select(".inl-rating").firstOrNull()
            val rating = ratingValue(ratingBlock?.selectFirst(".rating-val")?.text().orEmpty())

            MediaItem(
                id = id,
                kind = kind,
                title = title,
                year = year,
                posterUrl = Tbd.absoluteUrl(row.selectFirst("img.pposter")?.attr("src").orEmpty()),
                genres = genre,
                language = language,
                rating = rating,
                stars = "",
                plot = "",
            )
        }.distinctBy { it.id }

    private fun parseForumSearch(doc: Document): List<ForumSearchResult> =
        doc.select("tr").mapNotNull { row ->
            val link = row.selectFirst("a[href*='action=viewtopic']") ?: return@mapNotNull null
            val id = Regex("topicid=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                ?: return@mapNotNull null
            val title = clean(link.text())
            if (title.isEmpty()) return@mapNotNull null
            val spans = row.select("span").map { clean(it.text()) }.filter { it.isNotEmpty() }
            val meta = if (spans.isNotEmpty()) spans.joinToString("  ·  ")
            else clean(row.selectFirst("div")?.text().orEmpty())
            ForumSearchResult(topicId = id, title = title, meta = meta)
        }.distinctBy { it.topicId }

    private fun parseFaqSearch(doc: Document): List<FaqResult> =
        doc.select("table.kuddus-faq-table a[href]").mapNotNull { link ->
            val href = link.attr("href")
            val id = Regex("id=(\\d+)").find(href)?.groupValues?.get(1) ?: return@mapNotNull null
            val title = clean(link.text())
            if (title.isEmpty()) null else FaqResult(id, title, Tbd.absoluteUrl(href))
        }.distinctBy { it.id }

    private fun parseUserSearch(doc: Document): List<UserResult> =
        doc.select("a[href*='account-details.php?id=']").mapNotNull { link ->
            val id = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                ?: return@mapNotNull null
            val username = clean(link.selectFirst(".tbdrank")?.text() ?: link.text())
            if (username.isEmpty()) return@mapNotNull null
            val box = link.parent()?.parent() ?: return@mapNotNull null
            val lines = box.select("div").map { clean(it.text()) }
                .filter { it.startsWith("Class:", true) || it.startsWith("Privacy", true) }
            val rank = lines.firstOrNull { it.startsWith("Class:", true) }
                ?.substringAfter(":")?.trim().orEmpty()
            UserResult(
                id = id,
                username = username,
                rank = rank,
                details = lines.distinct().joinToString("  ·  "),
            )
        }.distinctBy { it.id }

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
            val value = ratingValue(chip.selectFirst(".rating-val")?.text().orEmpty())
            if (label.isEmpty() || value.isEmpty() || value.all { !it.isLetterOrDigit() }) {
                null
            } else {
                label to value
            }
        }

        val ratingLinks = db?.select(".inl-rating").orEmpty().mapNotNull { chip ->
            val label = ratingLabel(chip.attr("data-tippy-content"))
            if (label.isEmpty()) return@mapNotNull null
            val href = chip.selectFirst("a[href]")?.attr("href").orEmpty()
            val link = when {
                href.isBlank() || href.startsWith("#") -> ""
                else -> Tbd.absoluteUrl(href)
            }
            label to link
        }.toMap()

        val trailerUrl = doc.selectFirst("#trailer-frame")
            ?.let { Tbd.trailerWatchUrl(it.attr("src").ifBlank { it.attr("data-src") }) }
            .orEmpty()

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
            trailerUrl = trailerUrl,
            ratingLinks = ratingLinks,
            uploader = parseUploader(doc),
            action = ParticipateParser.parseTorrentAction(html),
        )
    }

    /** Reads the Uploaded row: uploader link, rank, reputation points and release badges. */
    private fun parseUploader(doc: Document): UploaderInfo? {
        val row = doc.select("table.torrent-info tr").toList().firstOrNull { tr ->
            val cells = tr.children().toList().filter { it.tagName() == "td" }
            cells.size >= 2 && cleanText(cells[0].text()).trimEnd(':').trim()
                .equals("Uploaded", ignoreCase = true)
        } ?: return null
        val cell = row.children().toList().filter { it.tagName() == "td" }.getOrNull(1) ?: return null

        val userLink = cell.selectFirst("a[href*='account-details.php']")
        val rankNode = userLink?.selectFirst(".tbdrank") ?: cell.selectFirst(".tbdrank")
        val name = cleanText(rankNode?.text().orEmpty())
            .ifEmpty { cleanText(userLink?.text().orEmpty()) }
            .ifEmpty { if (cell.text().contains("Anonymous", true)) "Anonymous" else "" }
        if (name.isEmpty()) return null

        val userId = Regex("id=(\\d+)")
            .find(userLink?.attr("href").orEmpty())
            ?.groupValues
            ?.get(1)
            .orEmpty()
        val rankClass = rankNode?.className().orEmpty()
            .split(Regex("\\s+"))
            .firstOrNull { it.isNotBlank() && it != "tbdrank" }
            .orEmpty()
        val rank = rankClass.split('-', '_')
            .filter { it.isNotBlank() }
            .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
        val reputation = cleanText(cell.selectFirst("#repu-counter")?.text().orEmpty())
        val badges = cell.select("img").mapNotNull { img ->
            val label = img.attr("title").ifBlank { img.attr("alt") }.trim()
            when {
                label.isBlank() -> null
                label.contains("Seedbox", true) -> "Seedbox"
                label.contains("Internal", true) -> "Internal"
                label.contains("FreeLeech", true) || label.equals("FL", true) -> "Freeleech"
                label.contains("Featured", true) -> "Featured"
                else -> label.takeIf { it.length <= 28 }
            }
        }.distinct()

        return UploaderInfo(
            name = name,
            userId = userId,
            rank = rank,
            reputation = reputation,
            badges = badges,
            anonymous = cell.text().contains("Anonymous", true) || userId.isEmpty(),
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

    /** Keeps the score from a rating cell: "7.4 (574.2K votes)" -> "7.4", "69%" -> "69%". */
    private fun ratingValue(text: String): String {
        val cleaned = cleanText(text)
        if (cleaned.isEmpty()) return ""
        return Regex("^\\s*(\\d+(?:\\.\\d+)?%?)").find(cleaned)?.groupValues?.get(1) ?: cleaned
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

    // ---- watchlists (read-only) ----

    /**
     * watchlists.php renders one card per watchlist with a table.watchlist-table of poster,
     * title and year rows. The heading above each table names the list. Empty accounts
     * simply show "No Watchlist found!".
     */
    fun parseWatchlists(html: String, kind: Tbd.MediaKind): List<Watchlist> {
        val doc = Jsoup.parse(html)
        val tables = doc.select("table.watchlist-table")
        if (tables.isEmpty()) return emptyList()

        return tables.mapIndexedNotNull { index, table ->
            val panel = table.closest(".card-panel") ?: table.parent() ?: doc.body()
            var heading = panel.selectFirst("h4, h5, h6, .card-title, .content-title")
            if (heading == null || heading.text().contains("My Watchlists", true)) {
                var prev = table.previousElementSibling()
                while (prev != null && heading == null) {
                    if (prev.tagName() in listOf("h4", "h5", "h6") ||
                        prev.selectFirst("h4, h5, h6, .card-title") != null
                    ) {
                        heading = prev.selectFirst("h4, h5, h6, .card-title") ?: prev
                    }
                    prev = prev.previousElementSibling()
                }
            }
            val name = clean(heading?.text()).ifEmpty { "Watchlist ${index + 1}" }

            val items = table.select("a[href*='module=torrents'][href*='id=']").mapNotNull { link ->
                val id = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                    ?: return@mapNotNull null
                val title = clean(link.text()).ifEmpty {
                    link.selectFirst("img[alt]")?.attr("alt").orEmpty()
                }
                if (title.isEmpty()) return@mapNotNull null
                val row = link.closest("tr")
                val year = Regex("\\((\\d{4})\\)").find(row?.text().orEmpty())?.groupValues?.get(1).orEmpty()
                val poster = Tbd.absoluteUrl(
                    row?.selectFirst("img.pposter, img")?.let {
                        it.attr("data-src").ifBlank { it.attr("src") }
                    }.orEmpty(),
                )
                MediaItem(
                    id = id,
                    kind = kind,
                    title = title,
                    year = year,
                    posterUrl = poster,
                    genres = "",
                    language = "",
                    rating = "",
                    stars = "",
                    plot = "",
                )
            }.distinctBy { it.id }

            Watchlist(name = name, items = items)
        }
    }

    // ---- featured torrents archive ----

    /** featured-torrents.php rows: Torrent link, "Added by", "Added on". */
    fun parseFeatured(html: String): List<FeaturedTorrent> {
        val doc = Jsoup.parse(html)
        val rows = doc.select("table.simple-data-table tbody tr").toList()
            .ifEmpty { doc.select("tr.traversable").toList() }
        return rows.mapNotNull { row ->
            val link = row.selectFirst("a[href*='torrents-details.php']") ?: return@mapNotNull null
            val id = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                ?: return@mapNotNull null
            val title = clean(link.text())
            if (title.isEmpty()) return@mapNotNull null
            val cells = row.children().toList().filter { it.tagName() == "td" }
            val addedBy = clean(cells.getOrNull(1)?.text())
            val addedOn = clean(cells.getOrNull(2)?.text())
            FeaturedTorrent(id = id, title = title, addedBy = addedBy, addedOn = addedOn)
        }.distinctBy { it.id }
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
            // Newest additions lead the deck regardless of the order the home page script
            // wrote the carousel markup in, so newly added exclusives show first.
            .sortedByDescending { it.id.toLongOrNull() ?: 0L }
    }

    // ---- account details ----

    /**
     * account-details.php shows the user card with:
     *   img.avatar, .card-title .tbdrank (username), the next .tbdrank (rank),
     *   table.profile-info-table tr > td(label) + td(value),
     *   and the profile panel's .cr-label / .cr-value pairs (Joined, Country, ...).
     *
     * The page also keeps the signed-in user's quick card in #left-block, so the main
     * content is preferred and #left-block is only a fallback. Otherwise viewing another
     * member's profile would show the signed-in user's card instead.
     */
    fun parseAccount(html: String, expectedUserId: String = ""): UserProfile {
        val doc = Jsoup.parse(html)
        val content = doc.clone().also { it.select("#left-block").remove() }
        val primary = parseAccountRoot(content, expectedUserId)
        val hasProfile = primary.username.isNotEmpty() || primary.rows.isNotEmpty() ||
            primary.extra.isNotEmpty()
        return if (hasProfile) primary else parseAccountRoot(doc, expectedUserId)
    }

    private fun parseAccountRoot(root: Document, expectedUserId: String): UserProfile {
        val profileContainer = root.selectFirst(".profile-tib-container")
        val table = root.selectFirst("#middle-block table.profile-info-table")
            ?: profileContainer?.selectFirst("table.profile-info-table")
            ?: profileContainer?.selectFirst("table")
            ?: root.selectFirst("#right-block table.profile-info-table")
            ?: root.selectFirst("table.profile-info-table")

        val card = table?.closest(".card")
            ?: profileContainer?.closest(".card")
            ?: profileContainer
            ?: root.selectFirst("#middle-block .card")
            ?: root.selectFirst(".card")
            ?: root.selectFirst("#middle-block")
            ?: root.body()
        val scope = card ?: root.body()

        val nameNode = scope.selectFirst(".card-title .tbdrank")
            ?: scope.selectFirst("h5 .tbdrank")
            ?: scope.selectFirst(".profile-tib-container h5 .tbdrank")
            ?: scope.selectFirst(".profile-tib-container .tbdrank")
            ?: profileContainer?.selectFirst("h5")
            ?: scope.selectFirst(".tbdrank")
            ?: root.selectFirst("#middle-block .tbdrank")
            ?: root.selectFirst(".tbdrank")
        val username = clean(nameNode?.text().orEmpty()).ifEmpty {
            val title = scope.selectFirst(".card-title")?.clone()
            title?.select("i")?.remove()
            clean(title?.text().orEmpty())
        }

        val rankNode = scope.select(".tbdrank").firstOrNull {
            val text = clean(it.text())
            text.isNotEmpty() && !text.equals(username, ignoreCase = true)
        } ?: profileContainer?.selectFirst(".u-rank-text")
            ?: root.selectFirst("#middle-block .u-rank-text")
            ?: root.selectFirst(".u-rank-text")
        val rank = clean(rankNode?.text().orEmpty())

        val avatarNode = scope.selectFirst("img.up-avatar")
            ?: scope.selectFirst("img.avatar")
            ?: profileContainer?.selectFirst("img.up-avatar")
            ?: profileContainer?.selectFirst("img.avatar")
            ?: root.selectFirst("#middle-block img.up-avatar")
            ?: root.selectFirst("#middle-block img.avatar")
            ?: root.selectFirst("img.up-avatar")
            ?: root.selectFirst("img.avatar")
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

        val extra = root.select(".cr-wrapper").mapNotNull { block ->
            val label = clean(block.selectFirst(".cr-label")?.text())
            val raw = clean(block.selectFirst(".cr-value")?.text())
            val value = raw.removePrefix(":").trim()
            if (label.isEmpty() || value.isEmpty() || value == "-") null else label to value
        }.distinctBy { it.first }

        val userId = expectedUserId.trim().ifEmpty {
            sequenceOf(
                scope.selectFirst("input[name=uid], input[name=user_id], input[name=userId]")?.attr("value"),
                scope.selectFirst("[data-user-id]")?.attr("data-user-id"),
                scope.selectFirst("a[href*='account-details.php?id=']")?.attr("href")
                    ?.let { Regex("id=(\\d+)").find(it)?.groupValues?.get(1) },
                Regex("account-details\\.php\\?id=(\\d+)").find(root.html())?.groupValues?.get(1),
                Regex("(?:user_id|userId|uid)[\\\"']?\\s*[:=]\\s*[\\\"']?(\\d{1,10})")
                    .find(root.html())?.groupValues?.get(1),
            ).map { it?.trim().orEmpty() }.firstOrNull { it.isNotEmpty() }.orEmpty()
        }

        return UserProfile(
            username = username,
            rank = rank,
            avatarUrl = avatar,
            rows = rows,
            extra = extra,
            userId = userId,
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
            stats = parseActivityStats(doc),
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
            extra = ParticipateParser.parseForumExtra(html),
        )
    }

    // ---- personal shelf ----

    /** bookmarks.php: bookmarked torrent rows plus bookmarked forum topics (#forums). */
    fun parseBookmarks(html: String): BookmarksPage {
        val doc = Jsoup.parse(html)

        val torrents = LinkedHashMap<String, Torrent>()
        doc.select("tr").toList().forEach { row ->
            if (row.selectFirst("a[href*='torrents-details.php'], a[href*='download.php']") == null) {
                return@forEach
            }
            val parsed = parseHomeTorrentRow(row) ?: run {
                val link = row.selectFirst("a[href*='torrents-details.php']") ?: return@forEach
                val id = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                    ?: return@forEach
                val title = clean(link.text()).ifEmpty { return@forEach }
                val cells = row.children().toList().filter { it.tagName() == "td" }
                Torrent(
                    id = id,
                    title = title,
                    category = row.selectFirst("img[title]")?.attr("title").orEmpty(),
                    size = SIZE.find(row.text())?.value.orEmpty(),
                    seeders = digits(row.selectFirst("[title*='Seed'], div[title='Seeders online']")?.text()),
                    leechers = digits(row.selectFirst("[title*='Leech']")?.text()),
                    completed = digits(row.selectFirst("[title*='complet']")?.text()),
                    uploader = clean(row.selectFirst("a[href*='account-details.php']")?.text()),
                    added = clean(cells.lastOrNull()?.text()).takeIf {
                        it.contains("ago") || it.contains(":") || it.contains("-")
                    }.orEmpty(),
                    freeleech = row.select("img").any {
                        it.attr("title").contains("Free", true) || it.attr("alt").contains("FL", true)
                    },
                )
            }
            if (parsed.id.isNotEmpty()) torrents.putIfAbsent(parsed.id, parsed)
        }
        // Some bookmark layouts use cards/rows rather than a table.
        if (torrents.isEmpty()) {
            doc.select("a[href*='torrents-details.php']").toList().forEach { link ->
                val id = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                    ?: return@forEach
                val title = clean(link.text())
                if (title.isEmpty()) return@forEach
                val box = link.closest(".bookmark-item, .torrent-item, .card, .clrr, li") ?: link.parent() ?: return@forEach
                torrents.putIfAbsent(
                    id,
                    Torrent(
                        id = id,
                        title = title,
                        category = box.selectFirst("img[title]")?.attr("title").orEmpty(),
                        size = SIZE.find(box.text())?.value.orEmpty(),
                        seeders = 0,
                        leechers = 0,
                        completed = 0,
                        uploader = clean(box.selectFirst("a[href*='account-details.php']")?.text()),
                        added = "",
                        freeleech = box.select("img").any { it.attr("title").contains("Free", true) },
                    ),
                )
            }
        }

        val topics = LinkedHashMap<String, BookmarkTopic>()
        doc.select("tr").toList().forEach { row ->
            val link = row.selectFirst("a[href*='action=viewtopic']") ?: return@forEach
            val id = Regex("topicid=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                ?: return@forEach
            val title = clean(link.text())
            if (title.isEmpty()) return@forEach
            val cells = row.children().toList().filter { it.tagName() == "td" }
                .map { clean(it.text()) }
                .filter { it.isNotEmpty() && it != title }
            topics.putIfAbsent(
                id,
                BookmarkTopic(id = id, title = title, meta = cells.joinToString("  ·  ")),
            )
        }
        if (topics.isEmpty()) {
            doc.select("a[href*='action=viewtopic']").toList().forEach { link ->
                val id = Regex("topicid=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                    ?: return@forEach
                val title = clean(link.text())
                if (title.isEmpty()) return@forEach
                val box = link.closest("tr, li, .bookmark-item, .topic-item, .card, .media") ?: link.parent()
                val meta = clean(box?.text().orEmpty()).removePrefix(title).trim()
                topics.putIfAbsent(id, BookmarkTopic(id = id, title = title, meta = meta.take(160)))
            }
        }

        return BookmarksPage(torrents = torrents.values.toList(), topics = topics.values.toList())
    }

    /** download-history.php rows: torrent + uploader, size, completed on, seed time, active. */
    fun parseDownloadHistory(html: String, page: Int): DownloadHistoryPage {
        val doc = Jsoup.parse(html)
        val items = LinkedHashMap<String, DownloadHistoryItem>()
        doc.select("tr").toList().forEach { row ->
            val link = row.selectFirst("a[href*='torrents-details.php']")
                ?: row.selectFirst("a[href*='download.php']")
                ?: return@forEach
            val id = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                ?: return@forEach
            val title = clean(link.text()).ifEmpty {
                row.selectFirst("a.torrent-name, .torrent-name")?.text()?.trim().orEmpty()
            }
            if (title.isEmpty()) return@forEach
            val table = link.closest("table")
            val headers = tableHeaders(table)
            val cells = row.children().toList().filter { it.tagName() == "td" }
            val texts = cells.map { clean(it.text()) }

            fun cell(header: String, fallback: Int): String {
                val idx = headers.indexOfFirst { it.contains(header, true) }
                return texts.getOrNull(if (idx >= 0) idx else fallback).orEmpty()
            }

            val uploader = clean(row.selectFirst("a[href*='account-details.php']")?.text())
                .ifEmpty { cell("upload", 0).takeIf { it != title }?.let { if (texts.size > 1) "" else it }.orEmpty() }
            val size = SIZE.find(cell("size", 1))?.value
                ?: SIZE.find(row.text())?.value.orEmpty()
            val completedOn = cell("completed", 2).ifEmpty { cell("date", 2) }
            val seedTime = cell("seed", 3).ifEmpty {
                cells.getOrNull(3)?.text()?.let { clean(it) }.orEmpty()
            }
            val activeCell = cells.getOrNull(headers.indexOfFirst { it.contains("active", true) }.takeIf { it >= 0 } ?: 4)
            val active = activeCell?.let { cellEl ->
                val txt = clean(cellEl.text()).lowercase()
                val cls = (cellEl.className() + " " + cellEl.select("*").joinToString(" ") { it.className() }).lowercase()
                val style = cellEl.select("[style]").joinToString(" ") { it.attr("style") }.lowercase()
                val imgAlt = cellEl.select("img").joinToString(" ") { it.attr("alt") + " " + it.attr("src") }.lowercase()
                txt.contains("active") || txt.contains("online") || txt == "yes" ||
                    txt == "●" || cls.contains("active") || cls.contains("online") ||
                    cls.contains("green") || style.contains("green") ||
                    imgAlt.contains("online") || imgAlt.contains("active") || imgAlt.contains("green")
            } ?: false

            items.putIfAbsent(
                id,
                DownloadHistoryItem(
                    id = id,
                    title = title,
                    uploader = uploader,
                    size = size,
                    completedOn = completedOn,
                    seedTime = seedTime,
                    active = active,
                ),
            )
        }
        if (items.isEmpty()) {
            doc.select("a[href*='torrents-details.php']").toList().forEach { link ->
                val id = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                    ?: return@forEach
                val title = clean(link.text())
                if (title.isEmpty()) return@forEach
                val box = link.closest(".card, .download-item, .history-item, li, tr") ?: link.parent()
                val text = clean(box?.text().orEmpty())
                items.putIfAbsent(
                    id,
                    DownloadHistoryItem(
                        id = id,
                        title = title,
                        uploader = clean(box?.selectFirst("a[href*='account-details.php']")?.text()),
                        size = SIZE.find(text)?.value.orEmpty(),
                        completedOn = Regex("(\\d{4}-\\d{2}-\\d{2}[^\\n]*)").find(text)?.value.orEmpty(),
                        seedTime = Regex("(\\d+[dhms](?:\\s*\\d+[dhms])?)").find(text)?.value.orEmpty(),
                        active = text.contains("active", true) || text.contains("online", true),
                    ),
                )
            }
        }
        return DownloadHistoryPage(
            items = items.values.toList(),
            page = page,
            hasNext = searchHasNext(doc, page),
        )
    }

    // ---- activity stats & tracker ----

    /** Reads activities.php's all-time stat cards (Total Upload, Avg Ratio, ...). */
    private fun parseActivityStats(doc: Document): List<Pair<String, String>> {
        val wanted = listOf(
            "Total Upload" to listOf("Total Upload", "Total Uploaded"),
            "Total Download" to listOf("Total Download", "Total Downloaded"),
            "Avg Ratio" to listOf("Avg Ratio", "Average Ratio"),
            "Total Seedtime" to listOf("Total Seedtime", "Total Seed Time"),
            "Avg Seedtime" to listOf("Avg Seedtime", "Average Seedtime", "Avg Seed Time"),
            "Avg Upload" to listOf("Avg Upload", "Average Upload"),
        )

        fun fromBlocks(): Map<String, String> {
            val found = LinkedHashMap<String, String>()
            doc.select(".cr-wrapper").forEach { block ->
                val label = clean(block.selectFirst(".cr-label")?.text()).removePrefix(":").trim()
                val value = clean(block.selectFirst(".cr-value")?.text()).removePrefix(":").trim()
                if (label.isNotEmpty() && value.isNotEmpty()) found.putIfAbsent(label, value)
            }
            doc.select("table tr").forEach { row ->
                val cells = row.children().toList().filter { it.tagName() == "td" || it.tagName() == "th" }
                if (cells.size >= 2) {
                    val label = clean(cells[0].text()).trimEnd(':').trim()
                    val value = clean(cells[1].text())
                    if (label.isNotEmpty() && value.isNotEmpty()) found.putIfAbsent(label, value)
                }
            }
            doc.select("[class*=stat], [class*=Stat], [class*=counter], [class*=Counter]").forEach { el ->
                val label = clean(el.selectFirst(".label, .stat-label, .title, small, h6")?.text())
                val value = clean(el.selectFirst(".value, .stat-value, .number, strong, h4")?.text())
                if (label.isNotEmpty() && value.isNotEmpty()) found.putIfAbsent(label, value)
            }
            return found
        }

        val blocks = fromBlocks()
        val plain = doc.body().clone().also {
            it.select("script, style, nav, header, footer").remove()
        }.text()

        fun extract(candidates: List<String>): String {
            blocks.entries.firstOrNull { (key, _) ->
                candidates.any { key.equals(it, ignoreCase = true) || key.startsWith(it, ignoreCase = true) }
            }?.value?.let { return it.trim().take(60) }

            for (candidate in candidates) {
                val leaf = doc.allElements.firstOrNull { el ->
                    el.children().isEmpty() && clean(el.text()).trimEnd(':')
                        .equals(candidate, ignoreCase = true)
                }
                if (leaf != null) {
                    val parent = leaf.parent()
                    val siblingTexts = listOfNotNull(
                        leaf.nextElementSibling(),
                        parent?.nextElementSibling(),
                    ).map { clean(it.text()) }.filter { it.isNotEmpty() }
                    val direct = siblingTexts.firstOrNull { !it.contains(candidate, true) }
                    if (direct != null) return direct.take(60)
                    val own = clean(parent?.text().orEmpty())
                        .replaceFirst(Regex(Regex.escape(candidate), RegexOption.IGNORE_CASE), "")
                        .trim(' ', ':', '-', '–')
                    if (own.isNotEmpty() && own.length <= 60 &&
                        wanted.none { (_, aliases) -> aliases.any { a -> own.contains(a, true) } }
                    ) return own
                }
            }

            val allAliases = wanted.flatMap { it.second }.sortedByDescending { it.length }
            for (candidate in candidates) {
                val idx = plain.indexOf(candidate, ignoreCase = true)
                if (idx < 0) continue
                val after = plain.substring(idx + candidate.length)
                    .replace(Regex("^[\\s:]+"), "")
                val stop = allAliases.mapNotNull { alias ->
                    after.indexOf(alias, ignoreCase = true).takeIf { it > 0 }
                }.minOrNull() ?: minOf(after.length, 60)
                val value = clean(after.take(stop))
                if (value.isNotEmpty()) return value.take(60)
            }
            return ""
        }

        return wanted.mapNotNull { (label, aliases) ->
            val value = extract(aliases)
            if (value.isBlank()) null else label to value
        }
    }

    fun parseTrackerStatus(body: String): TrackerStatus {
        val parsedText = runCatching { Jsoup.parse(body).text() }.getOrNull().orEmpty()
        val text = clean(parsedText.ifBlank { body })
        val lower = text.lowercase()
        val online = when {
            lower.contains("not active") || lower.contains("inactive") ||
                lower.contains("offline") || lower.contains("not online") ||
                lower.contains("not connected") || lower.contains("no peer") -> false
            lower.contains("online") || lower.contains("active") ||
                lower.contains("connected") || lower == "1" || lower.startsWith("yes") ||
                lower.contains("is up") -> true
            lower == "0" || lower.startsWith("no") -> false
            else -> null
        }
        val label = when (online) {
            true -> "Tracker status: online"
            false -> "Tracker status: not active as peer"
            null -> text.take(140).ifBlank { "Tracker status unavailable" }
        }
        return TrackerStatus(online, label)
    }

    // ---- notifications ----

    fun parseNotifications(html: String): List<NotificationItem> {
        val doc = Jsoup.parse(html)
        val root = doc.selectFirst(
            "#notifications, .notifications, .notification-list, .notification-centre, " +
                ".notification-center, .my-notifications",
        ) ?: doc.body()

        fun isContentHref(href: String): Boolean {
            val lower = href.lowercase()
            if (lower.isBlank() || lower.startsWith("#") || lower.startsWith("javascript:")) return false
            return lower.contains("viewtopic") || lower.contains("torrents-details") ||
                lower.contains("support.php") || lower.contains("ticket") ||
                lower.contains("messages.php") || lower.contains("mailbox") ||
                lower.contains("inbox.php") || lower.contains("pm.php") ||
                lower.contains("private-messages") || lower.contains("comments.php") ||
                (lower.contains("requests.php") && lower.contains("id="))
        }

        val anchors = root.select("a[href]").toList().filter { isContentHref(it.attr("href")) }
            .ifEmpty {
                doc.select(
                    "a[href*='viewtopic'], a[href*='torrents-details'], a[href*='support.php'], " +
                        "a[href*='messages.php'], a[href*='mailbox'], a[href*='inbox'], a[href*='pm.php']",
                ).toList()
            }
        val seenContainers = LinkedHashSet<Element>()
        val result = mutableListOf<NotificationItem>()

        for (anchor in anchors) {
            val container = anchor.closest(
                "tr, li, .notification-item, .notif-item, .notification, .alert, .media, " +
                    ".list-group-item, .card-panel, .card",
            ) ?: anchor.parent() ?: continue
            if (!seenContainers.add(container)) continue
            val links = container.select("a[href]").toList().filter { isContentHref(it.attr("href")) }
            val main = (links.maxByOrNull { clean(it.text()).length } ?: anchor)
            val href = main.attr("href")
            val url = Tbd.absoluteUrl(href)
            val titleNode = container.selectFirst(
                ".notification-title, .notif-title, .title, h4, h5, h6, strong",
            )
            val title = clean(main.text()).ifEmpty {
                clean(titleNode?.text()).ifEmpty { clean(anchor.text()) }
            }
            if (title.isEmpty()) continue
            val timeNode = container.selectFirst(
                ".notification-time, .notif-time, time, .time, .date, .text-muted, .muted, .small",
            )
            val timeValue = timeNode?.let { node ->
                clean(node.attr("datetime").ifBlank { node.attr("title") }).ifEmpty { clean(node.text()) }
            }.orEmpty().ifEmpty {
                Regex(
                    "\\b(?:\\d{1,2}\\s+[A-Za-z]{3,9}\\s+\\d{4}|\\d{4}-\\d{2}-\\d{2}|" +
                        "\\d+\\s+(?:sec|secs|second|seconds|min|mins|minute|minutes|hour|hours|day|days|week|weeks|month|months)\\s+ago)\\b",
                ).find(container.text())?.value.orEmpty()
            }
            val cls = (container.className() + " " +
                container.select(".unread, .notif-unread, .mark-unread").joinToString(" ") { it.className() })
                .lowercase()
            val unread = cls.contains("unread") || cls.contains("notif-new") ||
                container.select(".badge, .unread, .dot, .notif-new").isNotEmpty()
            val lower = href.lowercase()
            val kind = when {
                lower.contains("viewtopic") -> "Topic"
                lower.contains("torrents-details") -> "Torrent"
                lower.contains("support.php") || lower.contains("ticket") -> "Support"
                lower.contains("message") || lower.contains("mailbox") ||
                    lower.contains("inbox") || lower.contains("pm.php") -> "Mailbox"
                lower.contains("comments.php") -> "Comment"
                else -> "Link"
            }
            val id = container.id().ifBlank {
                main.attr("data-id").ifBlank {
                    Regex("(?:id|topicid|postid)=(\\d+)").find(href)?.groupValues?.get(1).orEmpty()
                }
            }.ifBlank { (result.size + 1).toString() }
            result += NotificationItem(
                id = id,
                title = title,
                time = timeValue,
                url = url,
                unread = unread,
                kind = kind,
            )
        }
        return result.distinctBy { it.url + "|" + it.title }
    }

    // ---- torrent comments ----

    fun parseComments(html: String, page: Int): CommentPage {
        val doc = Jsoup.parse(html)
        val root = doc.selectFirst(
            "#comments, .comments, #comment-container, .comment-list, .comments-list, #comment-section",
        ) ?: doc.body()

        val selectorSets = listOf(
            ".comment-item, .comment-block",
            ".comment, .comment-row",
            ".post-container, .media",
        )
        fun usable(el: Element): Boolean =
            clean(el.text()).length > 8 &&
                (el.selectFirst("a[href*='account-details']") != null ||
                    el.selectFirst(".comment-body, .comment-text, .comment-content, .body, p") != null)

        val raw: List<Element> = selectorSets.firstNotNullOfOrNull { selector ->
            root.select(selector).toList().filter(::usable).takeIf { it.isNotEmpty() }
        } ?: doc.select("table tr").toList().filter {
            it.selectFirst("a[href*='account-details']") != null && clean(it.text()).length > 20
        }

        val items = raw.mapIndexedNotNull { index, el ->
            val authorLink = el.selectFirst("a[href*='account-details']")
            val author = clean(authorLink?.selectFirst(".tbdrank")?.text() ?: authorLink?.text())
            val userId = Regex("id=(\\d+)").find(authorLink?.attr("href").orEmpty())
                ?.groupValues?.get(1).orEmpty()
            val authorNode = authorLink
            val rank = el.select(
                ".poster-rank, .user-rank, .rank, .rank-text, .user-title, .tbdrank",
            ).toList().firstOrNull {
                it !== authorNode && !clean(it.text()).equals(author, ignoreCase = true) &&
                    it !in authorLink?.select(".tbdrank")?.toList().orEmpty()
            }?.let { clean(it.text()) }.orEmpty()
            val timeNode = el.selectFirst("time, .comment-time, .time, .date, .posted-on, .post-date, [title]")
            val time = timeNode?.let {
                clean(it.attr("datetime").ifBlank { it.attr("title") }).ifEmpty { clean(it.text()) }
            }.orEmpty()
            val bodyNode = el.selectFirst(
                ".comment-body, .comment-text, .comment-content, .comment-message, .body, .content, p",
            )
            var body = bodyNode?.let(::htmlBlockText).orEmpty()
            if (body.isBlank()) {
                val copy = el.clone()
                copy.select(
                    "a[href*='account-details'], .comment-meta, .comment-author, .comment-actions, " +
                        ".actions, script, style, .tbdrank, .poster-rank, .user-rank, .rank, img",
                ).remove()
                body = htmlBlockText(copy)
            }
            if (body.isBlank() && author.isBlank()) return@mapIndexedNotNull null
            val id = el.id().removePrefix("comment").ifBlank {
                el.attr("data-id").ifBlank { (index + 1).toString() }
            }
            CommentItem(
                id = id,
                author = author.ifEmpty { "Member" },
                userId = userId,
                rank = rank,
                time = time,
                body = body,
            )
        }.distinctBy { it.id + "|" + it.author + "|" + it.body.take(80) }

        val total = searchTotal(doc) ?: Regex("(?i)(\\d[\\d,]*)\\s+comments?").find(doc.text())
            ?.groupValues?.get(1)?.replace(",", "")?.toIntOrNull()
        val hasNext = searchHasNext(doc, page) ||
            doc.select("a[href*='comments.php'][href*='page=']").mapNotNull {
                Regex("page=(\\d+)").find(it.attr("href"))?.groupValues?.get(1)?.toIntOrNull()
            }.any { it > page }

        return CommentPage(items = items, page = page, hasNext = hasNext, total = total)
    }

    // ---- requests & reseed requests ----

    fun parseRequests(html: String, page: Int): RequestsPage {
        val doc = Jsoup.parse(html)
        val categories = doc.select("select[name=reqcat] option, select[name=category] option, #reqcat option")
            .toList()
            .mapNotNull { option ->
                val value = clean(option.attr("value"))
                val label = clean(option.text())
                if (value.isEmpty() || label.isEmpty()) null else value to label
            }
            .distinctBy { it.first }

        val items = LinkedHashMap<String, RequestItem>()
        doc.select("tr").toList().forEach { row ->
            val link = row.select("a[href*='requests.php']").toList()
                .filter { anchor ->
                    val href = anchor.attr("href")
                    Regex("module=show", RegexOption.IGNORE_CASE).containsMatchIn(href) &&
                        Regex("id=\\d+").containsMatchIn(href)
                }
                .maxByOrNull { clean(it.text()).length } ?: return@forEach
            val id = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                ?: return@forEach
            val title = clean(link.text())
            if (title.isEmpty()) return@forEach

            val table = link.closest("table")
            val headers = tableHeaders(table)
            val cells = row.children().toList().filter { it.tagName() == "td" }
            val texts = cells.map { clean(it.text()) }

            fun fromHeader(vararg keys: String): String {
                val idx = headers.indexOfFirst { header -> keys.any { header.contains(it, true) } }
                return if (idx >= 0) texts.getOrNull(idx).orEmpty() else ""
            }

            val titleIdx = cells.indexOfFirst { it.selectFirst("a[href*='requests.php']") === link }
            val remaining = texts.filterIndexed { index, text ->
                index != titleIdx && text.isNotEmpty() && text != title
            }
            val addedLink = row.select("a[href*='account-details.php']").toList()
                .firstOrNull { it !== link }
            var addedBy = clean(addedLink?.text()).ifEmpty { fromHeader("added", "requester", "user", "by") }
            var category = clean(
                row.selectFirst("img[title]")?.attr("title")
                    ?: row.selectFirst(".badge, .label, .cat, [class*=categ]")?.text(),
            ).ifEmpty { fromHeader("cat", "type") }
            var bounty = fromHeader("bounty", "upload", "reward")
            var seedbonus = fromHeader("seedbonus", "bonus", "points")
            var votes = fromHeader("vote")
            var expiry = fromHeader("expir")
            val fallback = remaining.filterNot {
                it == addedBy || it == category || it == bounty || it == seedbonus || it == votes || it == expiry
            }
            fallback.forEach { text ->
                val lower = text.lowercase()
                when {
                    expiry.isBlank() && (
                        lower.contains("expir") || lower.contains("left") ||
                            Regex("\\b(?:\\d{1,2}\\s+[A-Za-z]{3,9}|[A-Za-z]{3,9}\\s+\\d{1,2}|\\d{4}-\\d{2}-\\d{2})\\b")
                                .containsMatchIn(text)
                        ) -> expiry = text
                    votes.isBlank() && (lower.contains("vote") ||
                        (Regex("^\\d+$").matches(text) && bounty.isNotBlank())) -> {
                        votes = text.replace(Regex("(?i)\\s*votes?"), "").trim()
                    }
                    lower.contains("seedbonus") || lower.contains("bonus") ||
                        lower.contains(" sb") || Regex("^\\d+(?:\\.\\d+)?\\s*(?:SB|pts|points)$", RegexOption.IGNORE_CASE)
                            .matches(text) -> {
                            if (seedbonus.isBlank()) seedbonus = text else if (bounty.isBlank()) bounty = text
                        }
                    SIZE.containsMatchIn(text) || lower.contains("upload") ||
                        Regex("^\\d+(?:\\.\\d+)?\\s*(?:GB|MB|TB|GiB|MiB)$", RegexOption.IGNORE_CASE)
                            .containsMatchIn(text) -> {
                            if (bounty.isBlank()) bounty = text else if (seedbonus.isBlank()) seedbonus = text
                        }
                    category.isBlank() && Tbd.HOME_CATEGORIES.any { it.equals(text, true) } -> category = text
                    addedBy.isBlank() && Regex("^[\\w .-]{2,24}$").matches(text) -> addedBy = text
                    votes.isBlank() && Regex("^\\d+$").matches(text) -> votes = text
                }
            }
            if (votes.isNotBlank()) votes = votes.replace(Regex("(?i)\\s*votes?"), "").trim()

            items.putIfAbsent(
                id,
                RequestItem(
                    id = id,
                    title = title,
                    bounty = bounty,
                    seedbonus = seedbonus,
                    votes = votes,
                    addedBy = addedBy,
                    expiry = expiry,
                    category = category,
                ),
            )
        }
        return RequestsPage(
            items = items.values.toList(),
            page = page,
            hasNext = searchHasNext(doc, page),
            categories = categories,
        )
    }

    fun parseRequestDetail(html: String, id: String): RequestDetail {
        val doc = Jsoup.parse(html)
        val title = clean(
            doc.selectFirst(".request-title, .content-title h6, .forum-page-title h6, h1, h2, .card-title")?.text(),
        ).ifEmpty { clean(doc.title().substringBefore(" - ")) }

        val rows = LinkedHashMap<String, String>()
        doc.select("table tr").toList().forEach { row ->
            val cells = row.children().toList().filter { it.tagName() == "td" || it.tagName() == "th" }
            if (cells.size < 2) return@forEach
            val label = clean(cells[0].text()).trimEnd(':').trim()
            val copy = cells[1].clone()
            copy.select("script, style").remove()
            val value = clean(copy.text())
            if (label.isNotEmpty() && value.isNotEmpty() && label.length <= 48) {
                rows.putIfAbsent(label, value)
            }
        }

        val descNode = doc.selectFirst(
            "#description, .request-description, .request-desc, .description, .post-body, " +
                ".card-panel .content, .panel-body",
        ) ?: doc.selectFirst(".card-panel, .card")
        val description = descNode?.let { node ->
            val copy = node.clone()
            copy.select("script, style, table, nav, header, footer, .content-title, .request-title, h1, h2").remove()
            htmlBlockText(copy)
        }.orEmpty().take(6000).trim()

        val requester = rows.entries.firstOrNull {
            it.key.contains("Requested by", ignoreCase = true)
        }?.value?.substringBefore("(")?.trim().orEmpty()
        val votes = rows.entries.firstOrNull {
            it.key.equals("Votes", ignoreCase = true)
        }?.value?.takeWhile { ch -> ch.isDigit() }.orEmpty()
        val forms = doc.select("form")
        val canVote = forms.any { form ->
            form.selectFirst("input[name=module][value=voteForRequest]") != null
        }
        val canFill = forms.any { form ->
            form.selectFirst("input[name=request_fill_url]") != null
        }
        fun hasButton(module: String): Boolean = forms.any { form ->
            form.select("button[name=module]").any { it.attr("value") == module }
        }

        return RequestDetail(
            id = id,
            title = title.ifEmpty { "Request #$id" },
            rows = rows.toList(),
            description = description,
            url = Tbd.requestDetailUrl(id),
            requester = requester,
            votes = votes,
            canVote = canVote,
            canFill = canFill,
            hasDelete = hasButton("deleteRequest"),
            hasDiscard = hasButton("discardRequest"),
            hasReset = hasButton("resetRequest"),
        )
    }

    fun parseReseed(html: String, page: Int): ReseedPage {
        val doc = Jsoup.parse(html)
        val items = LinkedHashMap<String, ReseedRequest>()
        doc.select("tr").toList().forEach { row ->
            val link = row.selectFirst("a[href*='torrents-details.php']") ?: return@forEach
            val torrentId = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                ?: return@forEach
            val title = clean(link.text())
            if (title.isEmpty()) return@forEach
            val table = link.closest("table")
            val headers = tableHeaders(table)
            val texts = row.children().toList()
                .filter { it.tagName() == "td" }
                .map { clean(it.text()) }
            fun fromHeader(vararg keys: String): String {
                val idx = headers.indexOfFirst { header -> keys.any { header.contains(it, true) } }
                return if (idx >= 0) texts.getOrNull(idx).orEmpty() else ""
            }
            val requester = clean(row.selectFirst("a[href*='account-details.php']")?.text())
                .ifEmpty { fromHeader("request", "user", "by") }
            var validTill = fromHeader("valid", "expir", "till", "date")
            var reward = fromHeader("reward", "bonus", "seedbonus", "points")
            val remaining = texts.filterNot {
                it == title || it == requester || it == validTill || it == reward
            }
            remaining.forEach { text ->
                val lower = text.lowercase()
                when {
                    validTill.isBlank() && (lower.contains("valid") || lower.contains("expir") ||
                        lower.contains("left") || Regex("\\b\\d{1,2}\\s+[A-Za-z]{3,9}\\b|\\d{4}-\\d{2}-\\d{2}")
                            .containsMatchIn(text)) -> validTill = text
                    reward.isBlank() && (lower.contains("bonus") || lower.contains("reward") ||
                        lower.contains("sb") || Regex("^[\\d,.]+$").matches(text) ||
                        SIZE.containsMatchIn(text) || lower.contains("gb") || lower.contains("mb")) ->
                        reward = text
                }
            }
            if (validTill.isBlank() && remaining.isNotEmpty()) validTill = remaining.first()
            if (reward.isBlank() && remaining.size > 1) reward = remaining.last()
            items.putIfAbsent(
                torrentId,
                ReseedRequest(
                    torrentId = torrentId,
                    title = title,
                    requester = requester,
                    validTill = validTill,
                    reward = reward,
                ),
            )
        }
        if (items.isEmpty()) {
            doc.select("a[href*='torrents-details.php']").toList().forEach { link ->
                val torrentId = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                    ?: return@forEach
                val title = clean(link.text())
                if (title.isEmpty()) return@forEach
                val box = link.closest(".card, .reseed-item, li, tr") ?: link.parent()
                val text = clean(box?.text().orEmpty()).removePrefix(title).trim()
                items.putIfAbsent(
                    torrentId,
                    ReseedRequest(
                        torrentId = torrentId,
                        title = title,
                        requester = clean(box?.selectFirst("a[href*='account-details.php']")?.text()),
                        validTill = Regex("(\\d{1,2}\\s+[A-Za-z]{3,9}(?:\\s+\\d{4})?|\\d{4}-\\d{2}-\\d{2})")
                            .find(text)?.value.orEmpty(),
                        reward = Regex("([\\d,.]+\\s*(?:GB|MB|TB|SB|seedbonus|points)?)")
                            .find(text)?.value.orEmpty(),
                    ),
                )
            }
        }
        return ReseedPage(items = items.values.toList(), page = page, hasNext = searchHasNext(doc, page))
    }

    // ---- seedbonus ----

    fun parseSeedbonus(html: String): SeedbonusPage {
        val doc = Jsoup.parse(html)
        val bodyText = doc.body().clone().also {
            it.select("script, style, nav, header, footer").remove()
        }.text()

        fun findLabel(label: String): String {
            val leaf = doc.allElements.firstOrNull { el ->
                el.children().isEmpty() && clean(el.text()).trimEnd(':')
                    .equals(label, ignoreCase = true)
            } ?: return ""
            val parent = leaf.parent()
            val direct = listOfNotNull(leaf.nextElementSibling(), parent?.nextElementSibling())
                .map { clean(it.text()) }
                .firstOrNull { it.isNotEmpty() && !it.equals(label, true) }
            if (direct != null) return direct.take(40)
            val own = clean(parent?.text().orEmpty())
                .replaceFirst(Regex(Regex.escape(label), RegexOption.IGNORE_CASE), "")
                .trim(' ', ':', '-', '–')
            return own.take(40)
        }

        val balance = sequenceOf(
            doc.selectFirst(".sb-balance, .seedbonus-balance, .bonus-balance, .balance, #balance")
                ?.text()?.trim().orEmpty(),
            findLabel("Current Balance"),
            findLabel("Your Balance"),
            findLabel("Balance"),
            Regex("(?i)(?:current|your|available)\\s+balance\\s*[:\\-]?\\s*([\\d,]+(?:\\.\\d+)?)")
                .find(bodyText)?.groupValues?.get(1).orEmpty(),
            Regex("(?i)([\\d,]+(?:\\.\\d+)?)\\s*(?:seedbonus|seed bonus|SB|points)\\b")
                .find(bodyText.substringBefore("How it works", bodyText))?.groupValues?.get(1).orEmpty(),
        ).map { clean(it).removePrefix(":").trim() }
            .firstOrNull { it.isNotEmpty() && Regex("\\d").containsMatchIn(it) }.orEmpty()

        val howItems = mutableListOf<String>()
        val howHeading = doc.select("h1, h2, h3, h4, h5, h6, .card-title, .content-title, strong, b")
            .toList()
            .firstOrNull { clean(it.text()).contains("How it works", ignoreCase = true) }
        if (howHeading != null) {
            val listItems = howHeading.parent()?.select("li, p")?.map { clean(it.text()) }
                ?.filter { it.isNotEmpty() && it.length > 4 }.orEmpty()
            if (listItems.isNotEmpty()) howItems += listItems
            var sibling = howHeading.closest(".card, .card-panel")?.let { null } ?: howHeading.nextElementSibling()
            val container = howHeading.closest(".card, .card-panel, section") ?: howHeading.parent()
            if (container != null && howItems.isEmpty()) {
                container.select("li, p, .how-it-works-row, .row").toList().forEach {
                    val t = clean(it.text())
                    if (t.length > 8 && !t.contains("How it works", true)) howItems += t
                }
            }
        }
        if (howItems.isEmpty()) {
            val idx = bodyText.indexOf("How it works", ignoreCase = true)
            if (idx >= 0) {
                val afterHow = bodyText.substring(idx + "How it works".length)
                val shopAt = afterHow.indexOf("Shop", ignoreCase = true)
                val tail = (if (shopAt >= 0) afterHow.substring(0, shopAt) else afterHow).take(1200)
                howItems += tail.split(Regex("(?<=[.!?])\\s+|\\s{2,}"))
                    .map { clean(it) }
                    .filter { it.length > 12 }
                    .take(10)
            }
        }

        val shop = ParticipateParser.parseShop(html)

        return SeedbonusPage(
            balance = balance,
            howItWorks = howItems.distinct().take(15),
            shop = shop,
        )
    }

    fun parseBonusHistory(html: String): List<BonusHistoryItem> {
        val doc = Jsoup.parse(html)
        val table = doc.select("table").toList().maxByOrNull { table ->
            table.select("tr").size
        } ?: return emptyList()
        val headers = tableHeaders(table)
        fun indexOf(vararg keys: String): Int =
            headers.indexOfFirst { header -> keys.any { header.contains(it, true) } }

        val dateIdx = indexOf("date", "time")
        val typeIdx = indexOf("type", "action", "trade")
        val pointsIdx = indexOf("point", "amount", "bonus")
        val redeemIdx = indexOf("redeem", "value", "cost")
        val effectIdx = indexOf("effect", "status", "result")

        return table.select("tr").toList().drop(1).mapNotNull { row ->
            val cells = row.children().toList().filter { it.tagName() == "td" }
            if (cells.size < 2) return@mapNotNull null
            val texts = cells.map { clean(it.text()) }
            if (texts.any { it.contains("No history", true) || it.contains("No records", true) }) {
                return@mapNotNull null
            }
            BonusHistoryItem(
                date = texts.getOrNull(if (dateIdx >= 0) dateIdx else 0).orEmpty(),
                type = texts.getOrNull(if (typeIdx >= 0) typeIdx else 1).orEmpty(),
                points = texts.getOrNull(if (pointsIdx >= 0) pointsIdx else 2).orEmpty(),
                redeemValue = texts.getOrNull(if (redeemIdx >= 0) redeemIdx else 3).orEmpty(),
                effect = texts.getOrNull(if (effectIdx >= 0) effectIdx else 4).orEmpty(),
            )
        }.filter { listOf(it.date, it.type, it.points, it.redeemValue, it.effect).any(String::isNotBlank) }
    }

    fun parseSeedRates(html: String): List<SeedRate> {
        val doc = Jsoup.parse(html)
        val result = LinkedHashMap<String, SeedRate>()
        doc.select("tr").toList().forEach { row ->
            val link = row.selectFirst("a[href*='torrents-details.php']") ?: return@forEach
            val id = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                ?: return@forEach
            val title = clean(link.text())
            if (title.isEmpty()) return@forEach
            val table = link.closest("table")
            val headers = tableHeaders(table)
            val texts = row.children().toList().filter { it.tagName() == "td" }.map { clean(it.text()) }
            fun fromHeader(vararg keys: String): String {
                val idx = headers.indexOfFirst { header -> keys.any { header.contains(it, true) } }
                return if (idx >= 0) texts.getOrNull(idx).orEmpty() else ""
            }
            var rate = fromHeader("rate", "point", "bonus", "seedbonus")
            var seedtime = fromHeader("seed", "time")
            val size = SIZE.find(row.text())?.value.orEmpty()
            val remaining = texts.filterNot {
                it == title || it == rate || it == seedtime || it == size || SIZE.containsMatchIn(it)
            }
            remaining.forEach { text ->
                if (rate.isBlank() && Regex("^[\\d,.]+$").matches(text)) rate = text
                if (seedtime.isBlank() && Regex("\\d+[dhms]").containsMatchIn(text)) seedtime = text
            }
            if (seedtime.isBlank()) {
                Regex("\\d+[dhms](?:\\s*\\d+[dhms])?").find(row.text())?.value?.let { seedtime = it }
            }
            result.putIfAbsent(
                id,
                SeedRate(torrentId = id, title = title, rate = rate, seedtime = seedtime, size = size),
            )
        }
        if (result.isEmpty()) {
            doc.select("a[href*='torrents-details.php']").toList().forEach { link ->
                val id = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                    ?: return@forEach
                val title = clean(link.text())
                if (title.isEmpty()) return@forEach
                val box = link.closest(".card, .seed-rate, .row, li") ?: link.parent()
                val text = clean(box?.text().orEmpty()).removePrefix(title)
                result.putIfAbsent(
                    id,
                    SeedRate(
                        torrentId = id,
                        title = title,
                        rate = Regex("[\\d,.]+").find(text)?.value.orEmpty(),
                        seedtime = Regex("\\d+[dhms](?:\\s*\\d+[dhms])?").find(text)?.value.orEmpty(),
                        size = SIZE.find(text)?.value.orEmpty(),
                    ),
                )
            }
        }
        return result.values.toList()
    }

    // ---- hit & run ----

    fun parseHnr(html: String): HnrPage {
        val doc = Jsoup.parse(html)
        val introParts = mutableListOf<String>()
        doc.select("h1, h2, h3, h4, h5, h6, .card-title, .content-title, strong").toList()
            .filter { clean(it.text()).contains("Seed To Go", ignoreCase = true) }
            .forEach { heading ->
                val box = heading.closest(".card, .card-panel, section") ?: heading.parent()
                box?.select("p, li")?.toList()?.forEach { node ->
                    val t = clean(node.text())
                    if (t.length > 12) introParts += t
                }
            }
        if (introParts.isEmpty()) {
            val idx = doc.text().indexOf("Seed To Go", ignoreCase = true)
            if (idx >= 0) {
                val slice = doc.text().substring(idx).take(700)
                introParts += clean(slice)
            }
        }

        val items = LinkedHashMap<String, HnrItem>()
        doc.select("tr").toList().forEach { row ->
            val link = row.selectFirst("a[href*='torrents-details.php']") ?: return@forEach
            val torrentId = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                ?: return@forEach
            val title = clean(link.text())
            if (title.isEmpty()) return@forEach
            val table = link.closest("table")
            val headers = tableHeaders(table)
            val texts = row.children().toList().filter { it.tagName() == "td" }.map { clean(it.text()) }
            fun fromHeader(vararg keys: String): String {
                val idx = headers.indexOfFirst { header -> keys.any { header.contains(it, true) } }
                return if (idx >= 0) texts.getOrNull(idx).orEmpty() else ""
            }
            var seedtime = fromHeader("seed time", "seedtime", "seeding")
            var seedToGo = fromHeader("to go", "remaining", "required", "need")
            val dataParts = mutableListOf<String>()
            val duration = Regex("\\d+[dhms](?:\\s*\\d+[dhms])?")
            val remaining = texts.filterNot {
                it == title || it == seedtime || it == seedToGo || it.isEmpty()
            }
            remaining.forEach { text ->
                val lower = text.lowercase()
                when {
                    seedToGo.isBlank() && (lower.contains("to go") || lower.contains("remaining") ||
                        lower.contains("left")) -> seedToGo = text
                    seedtime.isBlank() && duration.containsMatchIn(text) -> seedtime = text
                    seedToGo.isBlank() && duration.containsMatchIn(text) && seedtime != text ->
                        seedToGo = text
                    else -> dataParts += text
                }
            }
            items.putIfAbsent(
                torrentId,
                HnrItem(
                    torrentId = torrentId,
                    title = title,
                    seedtime = seedtime,
                    seedToGo = seedToGo,
                    data = dataParts.distinct().joinToString("  ·  "),
                ),
            )
        }
        if (items.isEmpty()) {
            doc.select("a[href*='torrents-details.php']").toList().forEach { link ->
                val torrentId = Regex("id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)
                    ?: return@forEach
                val title = clean(link.text())
                if (title.isEmpty()) return@forEach
                val box = link.closest(".card, .hnr-item, li, tr") ?: link.parent()
                val text = clean(box?.text().orEmpty()).removePrefix(title)
                val durations = Regex("\\d+[dhms](?:\\s*\\d+[dhms])?").findAll(text)
                    .map { it.value }.toList()
                items.putIfAbsent(
                    torrentId,
                    HnrItem(
                        torrentId = torrentId,
                        title = title,
                        seedtime = durations.getOrNull(0).orEmpty(),
                        seedToGo = durations.getOrNull(1).orEmpty(),
                        data = text.take(160),
                    ),
                )
            }
        }
        val (zapCosts, couponTids) = ParticipateParser.parseHnrActions(html)
        return HnrPage(
            intro = introParts.distinct().joinToString("\n\n").take(1500),
            items = items.values.map { item ->
                item.copy(
                    zapCost = zapCosts[item.torrentId].orEmpty(),
                    canZapCoupon = item.torrentId in couponTids,
                )
            },
        )
    }

    // ---- reference hub (rules / faq) ----

    fun parseReference(html: String, kind: Tbd.ReferenceKind): ReferenceDoc {
        val doc = Jsoup.parse(html)
        val title = clean(
            doc.selectFirst(".content-title h6, .forum-page-title h6, .page-title, .faq-title, h1, h2")?.text(),
        ).ifEmpty { clean(doc.title().substringBefore(" - ")) }.ifEmpty { kind.label }

        val sections = mutableListOf<ReferenceSection>()
        fun add(id: String, titleText: String, body: String, url: String = "") {
            val cleanTitle = clean(titleText)
            val cleanBody = body.trim()
            if (cleanTitle.isEmpty()) return
            val key = if (url.isNotBlank()) "url:$url" else "title:${cleanTitle.lowercase()}"
            if (sections.any { (if (it.url.isNotBlank()) "url:${it.url}" else "title:${it.title.lowercase()}") == key }) {
                return
            }
            sections += ReferenceSection(
                id = id.ifBlank { (sections.size + 1).toString() },
                title = cleanTitle,
                body = cleanBody,
                url = url,
            )
        }

        // FAQ table variant: one row per question, answer in a second cell or linked page.
        doc.select("table.kuddus-faq-table tr").toList().forEach { row ->
            val link = row.selectFirst("a[href]")
            val cells = row.children().toList().filter { it.tagName() == "td" || it.tagName() == "th" }
            val titleText = clean(link?.text()).ifEmpty {
                clean(cells.firstOrNull()?.text()).ifEmpty { clean(row.text()).take(100) }
            }
            val body = if (cells.size >= 2) {
                cells.drop(1).joinToString("\n") { clean(it.text()) }.trim()
            } else {
                clean(row.text()).removePrefix(titleText).trim()
            }
            val href = link?.attr("href").orEmpty()
            val url = if (href.isNotBlank() && !href.startsWith("#") &&
                (href.contains("faq.php") || href.contains("rules.php") || href.contains("support.php"))
            ) Tbd.absoluteUrl(href) else ""
            add(link?.attr("id").orEmpty(), titleText, body, url)
        }

        // Accordion / card variant: a heading followed by an answer body.
        doc.select(".accordion-item, .faq-item, .rule-item, details, .card-panel, .panel").toList()
            .forEach { item ->
                val heading = item.selectFirst(
                    "summary, .accordion-header, .accordion-button, .faq-question, .rule-title, " +
                        ".card-header, .card-title, .panel-heading, h1, h2, h3, h4, h5, h6",
                ) ?: return@forEach
                val titleText = clean(heading.text())
                if (titleText.isEmpty() || titleText.equals(title, true) ||
                    titleText.length > 220
                ) return@forEach
                val bodyNode = item.selectFirst(
                    ".accordion-body, .accordion-content, .faq-answer, .rule-content, .card-body, " +
                        ".card-content, .panel-body, .content, .body, article",
                )
                var body = bodyNode?.let { node ->
                    if (node === heading) "" else {
                        val copy = node.clone()
                        copy.select("script, style, form, button, .btn").remove()
                        htmlBlockText(copy)
                    }
                }.orEmpty()
                if (body.isBlank()) {
                    val copy = item.clone()
                    copy.select("script, style, form, button, .btn, summary, .accordion-header, .card-header, .card-title").remove()
                    body = htmlBlockText(copy)
                }
                if (body.length > 3 && body != titleText) {
                    val link = item.selectFirst("a[href*='faq.php'], a[href*='rules.php']")
                    val href = link?.attr("href").orEmpty()
                    val url = if (href.isNotBlank() && !href.startsWith("#") &&
                        Regex("(?:id|section|view|p)=\\d+").containsMatchIn(href)
                    ) Tbd.absoluteUrl(href) else ""
                    add(item.id(), titleText, body, url)
                }
            }

        // Heading-based variant: content split under each heading.
        if (sections.isEmpty()) {
            val container = doc.selectFirst(".card-panel .content, .article-content, #content, .post-body, article, .card-panel")
                ?: doc.body()
            val headings = container.select("h1, h2, h3, h4, h5, h6").toList()
            headings.forEachIndexed { index, heading ->
                val headingText = clean(heading.text())
                if (headingText.isEmpty() || headingText.equals(title, true)) return@forEachIndexed
                val body = StringBuilder()
                var sibling = heading.nextElementSibling()
                while (sibling != null &&
                    !Regex("^h[1-6]$").matches(sibling.tagName())
                ) {
                    val text = htmlBlockText(sibling)
                    if (text.isNotBlank()) {
                        if (body.isNotEmpty()) body.append("\n\n")
                        body.append(text)
                    }
                    val nested = sibling.select("h1, h2, h3, h4, h5, h6").firstOrNull()
                    if (nested != null) break
                    sibling = sibling.nextElementSibling()
                }
                if (body.isNotBlank()) {
                    add(heading.id(), headingText, body.toString(), "")
                } else {
                    val link = heading.selectFirst("a[href]")
                    val href = link?.attr("href").orEmpty()
                    val url = if (href.isNotBlank() && !href.startsWith("#")) Tbd.absoluteUrl(href) else ""
                    if (url.isNotBlank()) add(heading.id(), headingText, "", url)
                }
            }
        }

        // Link-list variant: each rule / FAQ article is its own page.
        val articleLinks = doc.select("a[href]").toList().filter { anchor ->
            val href = anchor.attr("href")
            val lower = href.lowercase()
            val matchesPage = lower.contains(kind.path) || lower.contains("support.php")
            val hasDetail = Regex("(?:id|section|view|article|p)=\\d+").containsMatchIn(lower)
            val anchorId = href.substringAfter('#', "")
            title.isNotEmpty() && ((matchesPage && hasDetail) ||
                (href.startsWith("#") && anchorId.isNotBlank() && anchor.text().trim().length in 3..140))
        }
        articleLinks.forEach { anchor ->
            val href = anchor.attr("href")
            val titleText = clean(anchor.text())
            if (titleText.isEmpty()) return@forEach
            val url = if (href.startsWith("#")) "" else Tbd.absoluteUrl(href)
            val existingBody = sections.firstOrNull {
                (url.isNotBlank() && it.url == url) ||
                    ("#" + it.id == href) ||
                    it.title.equals(titleText, true)
            }?.body.orEmpty()
            val id = if (href.startsWith("#")) href.removePrefix("#") else ""
            add(id, titleText, existingBody, url)
        }

        if (sections.isEmpty()) {
            val node = doc.selectFirst(".card-panel .content, .article-content, #content, .post-body, .card-panel")
                ?: doc.body()
            val copy = node.clone()
            copy.select("script, style, nav, header, footer, .content-title").remove()
            val body = htmlBlockText(copy)
            if (body.isNotBlank()) {
                add("1", kind.label, body.take(12000), "")
            }
        }

        return ReferenceDoc(title = title, sections = sections)
    }

    /** Detail page of a rule / FAQ article: its title and readable body text. */
    fun parseReferenceArticle(html: String, fallbackTitle: String): Pair<String, String> {
        val doc = Jsoup.parse(html)
        val title = clean(
            doc.selectFirst(".content-title h6, .forum-page-title h6, .faq-title, .page-title, h1, h2, h3")?.text(),
        ).ifEmpty { fallbackTitle }
        val node = doc.select(
            ".faq-content, .rule-content, .article-content, .post-body, .card-panel .content, " +
                ".card-body, #content, .card-panel, article",
        ).toList().firstOrNull { candidate ->
            val text = clean(candidate.text())
            text.length > 20 && candidate.selectFirst("form[action*=login], input[type=password]") == null &&
                !text.contains("account-logout", true)
        } ?: doc.body()
        val copy = node.clone()
        copy.select(
            "script, style, nav, header, footer, form, button, .content-title, .page-title, h1, h2, " +
                ".cnav, .navbar, .breadcrumb, .pagination",
        ).remove()
        var body = htmlBlockText(copy).take(12000).trim()
        if (body.isBlank()) {
            body = htmlBlockText(doc.body()).take(12000).trim()
        }
        return title to body
    }

    // ---- reference: user classes & teams ----

    fun parseUserClasses(html: String): List<UserClassInfo> {
        val doc = Jsoup.parse(html)
        val result = LinkedHashMap<String, UserClassInfo>()
        doc.select("tr").toList().forEach { row ->
            val cells = row.children().toList().filter { it.tagName() == "td" || it.tagName() == "th" }
            if (cells.size < 2) return@forEach
            val texts = cells.map { clean(it.text()) }
            if (texts.any { it.equals("Class", true) || it.equals("Rank", true) || it.equals("Name", true) }) {
                return@forEach
            }
            if (texts[0].isEmpty() || texts.drop(1).all { it.isEmpty() }) return@forEach
            val table = row.closest("table")
            val headers = tableHeaders(table)
            val reqIdx = headers.indexOfFirst { it.contains("require", true) || it.contains("need", true) }
            val perkIdx = headers.indexOfFirst { it.contains("perk", true) || it.contains("benefit", true) || it.contains("privilege", true) }
            val name = texts[0]
            val requirements = texts.getOrNull(if (reqIdx >= 0) reqIdx else 1).orEmpty()
            val perks = if (perkIdx >= 0) texts.getOrNull(perkIdx).orEmpty()
            else texts.drop(if (reqIdx >= 0) maxOf(2, reqIdx + 1) else 2).filter { it.isNotBlank() }
                .joinToString("  ·  ")
            result.putIfAbsent(name.lowercase(), UserClassInfo(name, requirements, perks))
        }
        if (result.isEmpty()) {
            doc.select(".card, .card-panel, .user-class, .rank-item, .class-item").toList().forEach { card ->
                val heading = card.selectFirst("h1, h2, h3, h4, h5, h6, .card-title, .title, strong")
                    ?: return@forEach
                val name = clean(heading.text())
                if (name.isEmpty() || name.length > 80) return@forEach
                val full = clean(card.text()).removePrefix(name).trim()
                if (full.length < 4) return@forEach
                val requirements = Regex("(?i)requirements?\\s*[:\\-]\\s*(.+?)(?=\\bperks?\\b|$)")
                    .find(full)?.groupValues?.get(1)?.trim().orEmpty()
                val perks = Regex("(?i)perks?\\s*[:\\-]\\s*(.+)$").find(full)?.groupValues?.get(1)?.trim().orEmpty()
                result.putIfAbsent(
                    name.lowercase(),
                    UserClassInfo(
                        name = name,
                        requirements = requirements.ifEmpty { full.take(180) },
                        perks = perks,
                    ),
                )
            }
        }
        return result.values.toList()
    }

    fun parseTeams(html: String): List<TeamInfo> {
        val doc = Jsoup.parse(html)
        val result = LinkedHashMap<String, TeamInfo>()
        var headers = emptyList<String>()
        doc.select("table").toList().forEach { table ->
            val h = tableHeaders(table)
            if (h.isNotEmpty()) headers = h
        }
        doc.select("tr").toList().forEach { row ->
            val cells = row.children().toList().filter { it.tagName() == "td" || it.tagName() == "th" }
            if (cells.size < 2) return@forEach
            val texts = cells.map { clean(it.text()) }
            if (texts.any { it.equals("Team", true) || it.equals("Name", true) }) return@forEach
            val table = row.closest("table")
            val th = tableHeaders(table).ifEmpty { headers }
            fun idx(vararg keys: String) = th.indexOfFirst { header -> keys.any { header.contains(it, true) } }
            val nameIdx = idx("team", "name").takeIf { it >= 0 } ?: 0
            val ownerIdx = idx("owner", "leader", "founder")
            val membersIdx = idx("member", "size", "count")
            val descIdx = idx("desc", "about", "info")
            val name = texts.getOrNull(nameIdx).orEmpty()
            if (name.isEmpty() || name.length > 100) return@forEach
            val owner = texts.getOrNull(if (ownerIdx >= 0) ownerIdx else 1).orEmpty()
            val members = if (membersIdx >= 0) texts.getOrNull(membersIdx).orEmpty() else ""
            val desc = if (descIdx >= 0) texts.getOrNull(descIdx).orEmpty()
            else texts.filterIndexed { index, text ->
                index != nameIdx && index != ownerIdx && index != membersIdx && text.isNotBlank() && text != name
            }.joinToString("  ·  ")
            if (owner.isEmpty() && desc.isEmpty()) return@forEach
            result.putIfAbsent(name.lowercase(), TeamInfo(name, owner, members, desc))
        }
        if (result.isEmpty()) {
            doc.select(".team, .team-card, .card-panel, .card").toList().forEach { card ->
                val heading = card.selectFirst("h1, h2, h3, h4, h5, h6, .card-title, .team-name, .title")
                    ?: return@forEach
                val name = clean(heading.text())
                if (name.isEmpty() || name.length > 100) return@forEach
                val full = clean(card.text()).removePrefix(name).trim()
                if (full.length < 6) return@forEach
                val owner = clean(card.selectFirst("a[href*='account-details.php']")?.text())
                    .ifEmpty { Regex("(?i)owner\\s*[:\\-]\\s*([^\\n·|]+)").find(full)?.groupValues?.get(1)?.trim().orEmpty() }
                val members = Regex("(?i)members?\\s*[:\\-]?\\s*(\\d+)").find(full)?.groupValues?.get(1).orEmpty()
                result.putIfAbsent(name.lowercase(), TeamInfo(name, owner, members, full.take(400)))
            }
        }
        return result.values.toList()
    }

    // ---- small parser helpers ----

    private fun tableHeaders(table: Element?): List<String> {
        if (table == null) return emptyList()
        val head = table.select("thead tr").firstOrNull()
            ?: table.select("tr").firstOrNull { row ->
                row.children().toList().any { it.tagName() == "th" }
            }
            ?: return emptyList()
        return head.children().toList().map { clean(it.text()).lowercase() }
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
