package com.torrentbd.app

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.CookieManager
import android.webkit.WebSettings
import coil.ImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

/**
 * Authenticated access to TorrentBD, sharing the WebView cookie store.
 *
 * Sign-in cannot happen here: account-login.php runs reCAPTCHA v3 and mints the token in
 * JavaScript, and the site sits behind Cloudflare's browser check. The user signs in
 * inside a WebView; this class then reuses the cookies it leaves behind
 * (ts_argon, cf_clearance, tc_uas, user, x_auth, ufp).
 */
class TbdSession(context: Context) {

    private val appContext = context.applicationContext
    private val client: OkHttpClient = TbdHttp.client(appContext)

    fun hasSession(): Boolean = Tbd.hasSessionCookie()

    /** Fingerprint of the current session cookie, used to notice a fresh sign-in. */
    fun sessionFingerprint(): String = Tbd.sessionCookie()

    /**
     * Confirms with the server that the cookies really belong to a finished, signed-in
     * session. Cookie presence alone is not enough: the site can set them before the
     * email code / captcha step completes, or leave stale ones behind after expiry.
     */
    suspend fun verifySignedIn(): Boolean = withContext(Dispatchers.IO) {
        if (!hasSession()) return@withContext false
        val request = Request.Builder()
            .url(Tbd.ACCOUNT_PAGE)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Referer", Tbd.BASE + "/")
            .build()
        runCatching {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                response.isSuccessful &&
                    !TbdParser.looksLikeLogin(body) &&
                    TbdParser.parseAccount(body).username.isNotEmpty()
            }
        }.getOrDefault(false)
    }

    fun signOut() {
        val manager = CookieManager.getInstance()
        manager.removeAllCookies(null)
        manager.flush()
    }

    // ---------------------------------------------------------------- catalogue

    suspend fun media(
        kind: Tbd.MediaKind,
        module: Tbd.MediaModule,
        page: Int,
        filter: Tbd.MediaFilter = Tbd.MediaFilter(),
    ): MediaPage {
        val html = getHtml(Tbd.mediaUrl(kind, module, page, filter))
        return TbdParser.parseMediaList(html, kind, page)
    }

    /** Fetches any movie / TV list URL (for example a filmography: movies.php?module=filter&dr=...). */
    suspend fun mediaListUrl(kind: Tbd.MediaKind, url: String, page: Int): MediaPage {
        val html = getHtml(Tbd.mediaPageUrl(url, page))
        return TbdParser.parseMediaList(html, kind, page)
    }

    suspend fun watchlists(kind: Tbd.MediaKind): CachedResult<List<Watchlist>> {
        val key = "watchlists:${kind.name}"
        return try {
            val html = getHtml(Tbd.watchlistsUrl(kind))
            val summaries = ParticipateParser.parseWatchlistSummaries(html)
            val lists = if (summaries.isEmpty()) {
                TbdParser.parseWatchlists(html, kind)
            } else {
                summaries.map { (id, name) ->
                    val page = runCatching {
                        getHtml(Tbd.BASE + "/watchlists.php?module=show&id=" + id)
                    }.getOrNull()
                    Watchlist(
                        name = name,
                        items = page?.let { ParticipateParser.parseWatchlistItems(it, kind) }.orEmpty(),
                        id = id,
                    )
                }
            }
            OfflineCache.put(appContext, key, watchlistsToJson(lists))
            CachedResult(lists, offline = false)
        } catch (failure: Throwable) {
            if (failure is kotlinx.coroutines.CancellationException) throw failure
            val cached = OfflineCache.get(appContext, key)?.let { watchlistsFromJson(it) }
            if (cached != null) CachedResult(cached, offline = true) else throw failure
        }
    }

    private fun watchlistsToJson(lists: List<Watchlist>): String {
        val array = org.json.JSONArray()
        lists.forEach { list ->
            val items = org.json.JSONArray()
            list.items.forEach { item ->
                items.put(
                    org.json.JSONObject().apply {
                        put("id", item.id)
                        put("kind", item.kind.name)
                        put("title", item.title)
                        put("year", item.year)
                        put("posterUrl", item.posterUrl)
                        put("genres", item.genres)
                        put("language", item.language)
                        put("rating", item.rating)
                        put("stars", item.stars)
                        put("plot", item.plot)
                    },
                )
            }
            array.put(
                org.json.JSONObject().apply {
                    put("id", list.id)
                    put("name", list.name)
                    put("items", items)
                },
            )
        }
        return array.toString()
    }

    private fun watchlistsFromJson(raw: String): List<Watchlist>? = runCatching {
        val array = org.json.JSONArray(raw)
        val lists = (0 until array.length()).mapNotNull { index ->
            val obj = array.optJSONObject(index) ?: return@mapNotNull null
            val itemsArray = obj.optJSONArray("items") ?: org.json.JSONArray()
            val items = (0 until itemsArray.length()).mapNotNull { itemIndex ->
                val item = itemsArray.optJSONObject(itemIndex) ?: return@mapNotNull null
                val kind = runCatching { Tbd.MediaKind.valueOf(item.optString("kind")) }
                    .getOrDefault(Tbd.MediaKind.MOVIE)
                MediaItem(
                    id = item.optString("id"),
                    kind = kind,
                    title = item.optString("title"),
                    year = item.optString("year"),
                    posterUrl = item.optString("posterUrl"),
                    genres = item.optString("genres"),
                    language = item.optString("language"),
                    rating = item.optString("rating"),
                    stars = item.optString("stars"),
                    plot = item.optString("plot"),
                )
            }
            Watchlist(
                name = obj.optString("name"),
                items = items,
                id = obj.optString("id"),
            )
        }
        if (lists.isEmpty() && array.length() > 0) null else lists
    }.getOrNull()

    suspend fun featured(previous: Boolean): List<FeaturedTorrent> {
        val html = getHtml(Tbd.featuredUrl(previous))
        return TbdParser.parseFeatured(html)
    }

    suspend fun mediaDetail(kind: Tbd.MediaKind, id: String): MediaDetail {
        val html = getHtml(Tbd.mediaDetailUrl(kind, id))
        return TbdParser.parseMediaDetail(html, kind, id)
    }

    suspend fun torrentDetail(id: String): CachedResult<TorrentDetail> {
        val key = "torrent:$id"
        return try {
            val pageUrl = Tbd.torrentDetailUrl(id)
            val html = getHtml(pageUrl)
            // The description (MediaInfo, screenshots) is injected by ajloaddescr.php after load.
            val description = runCatching {
                postForm(Tbd.AJAX_DESCRIPTION, listOf("i" to id), pageUrl)
            }.getOrDefault("")
            val detail = TbdParser.parseTorrentDetail(html, id, description)
            runCatching {
                OfflineCache.put(
                    appContext,
                    key,
                    org.json.JSONObject().apply {
                        put("html", html)
                        put("description", description)
                    }.toString(),
                )
            }
            CachedResult(detail, offline = false)
        } catch (failure: Throwable) {
            if (failure is kotlinx.coroutines.CancellationException) throw failure
            val cached = runCatching {
                val raw = OfflineCache.get(appContext, key) ?: return@runCatching null
                val json = org.json.JSONObject(raw)
                val html = json.optString("html")
                if (html.isBlank()) return@runCatching null
                TbdParser.parseTorrentDetail(html, id, json.optString("description"))
            }.getOrNull()
            if (cached != null) CachedResult(cached, offline = true) else throw failure
        }
    }

    suspend fun exclusives(): List<Exclusive> {
        val html = getHtml(Tbd.HOME_PAGE)
        return TbdParser.parseExclusives(html)
    }

    suspend fun account(): UserProfile {
        val html = getHtml(Tbd.ACCOUNT_PAGE)
        val profile = TbdParser.parseAccount(html)
        val activity = runCatching {
            TbdParser.parseActivity(getHtml(Tbd.ACTIVITY_PAGE))
        }.getOrNull()
        return profile.copy(activity = activity)
    }

    /** Another member's profile page (account-details.php?id=...), without own activity. */
    suspend fun userProfile(id: String): UserProfile {
        val html = getHtml(Tbd.userProfileUrl(id))
        return TbdParser.parseAccount(html, expectedUserId = id)
    }

    /** The home page's Torrents block, fetched from the same endpoint its own JS uses. */
    suspend fun homeTorrents(
        filter: Tbd.HomeFilter,
        categories: Set<String>,
        page: Int,
        query: String = "",
        freeleech: Boolean = false,
        internalOnly: Boolean = false,
        activeOnly: Boolean = false,
        sortBy: String = "",
        order: String = "",
    ): SearchPage {
        val fields = mutableListOf(
            "page" to page.toString(),
            "origin" to "home",
            "sortBy" to sortBy,
            "order" to order,
            "query" to query.trim(),
            "fl" to freeleech.toString(),
            "intRelease" to internalOnly.toString(),
            "active" to activeOnly.toString(),
            "spCat" to "",
            "sf" to filter.value,
            "initialList" to if (page == 1) "1" else "0",
            "uid" to "",
            "count" to "",
            "mto" to "false",
        )
        categories.forEach { category -> fields += "categories[]" to category }

        val html = postForm(Tbd.AJAX_TORRENTS, fields, Tbd.HOME_PAGE)
        return TbdParser.parseHomeTorrents(html, page)
    }

    // ---------------------------------------------------------------- forums

    suspend fun forums(): ForumsPage {
        val html = getHtml(Tbd.FORUMS_PAGE)
        return TbdParser.parseForums(html)
    }

    suspend fun forumBoard(forumId: String, page: Int = 1): ForumBoard {
        val html = getHtml(Tbd.forumUrl(forumId))
        return TbdParser.parseForumBoard(html, forumId, page)
    }

    suspend fun forumTopic(topicId: String, page: Int = 1): ForumTopicPage {
        val html = getHtml(Tbd.forumTopicUrl(topicId, page))
        return TbdParser.parseForumTopic(html, topicId, page)
    }

    // ---------------------------------------------------------------- search

    /**
     * Khoj search across every scope the site offers. One endpoint (ajsearch.php) answers
     * torrents, movies, series, forums, FAQ and users; the field names differ per scope.
     */
    suspend fun search(
        scope: Tbd.SearchScope,
        query: String,
        page: Int,
        filters: SearchFilters = SearchFilters(),
    ): SearchResponse {
        val fields = mutableListOf(
            "page" to page.toString(),
            "kuddus_searchtype" to scope.value,
            "kuddus_searchkey" to query.trim(),
            "searchParams[sortBy]" to filters.sort.ifBlank { "time" },
            "searchParams[special_filters]" to filters.special.ifBlank {
                when (scope) {
                    Tbd.SearchScope.MOVIES -> "new_movies"
                    Tbd.SearchScope.SERIES -> "new_series"
                    else -> "all_torrent"
                }
            },
            "searchParams[secondary_filters_extended]" to "",
        )
        when (scope) {
            Tbd.SearchScope.TORRENTS -> {
                filters.categories.forEach { fields += "searchParams[torrentcats][]" to it }
                if (filters.freeleech) fields += "searchParams[tertiary_filters][]" to "freeleech"
                if (filters.internalOnly) fields += "searchParams[tertiary_filters][]" to "internal"
                if (filters.activeOnly) fields += "searchParams[tertiary_filters][]" to "active"
                if (filters.yearFrom.trim().length == 4) fields += "searchParams[yearFrom]" to filters.yearFrom.trim()
                if (filters.yearTo.trim().length == 4) fields += "searchParams[yearTo]" to filters.yearTo.trim()
                if (filters.minRating.isNotBlank()) fields += "searchParams[minRating]" to filters.minRating.trim()
            }
            Tbd.SearchScope.MOVIES, Tbd.SearchScope.SERIES -> {
                if (filters.genre.isNotBlank()) fields += "searchParams[genre]" to filters.genre
                if (filters.yearFrom.trim().length == 4) fields += "searchParams[yearFrom]" to filters.yearFrom.trim()
                if (filters.yearTo.trim().length == 4) fields += "searchParams[yearTo]" to filters.yearTo.trim()
                if (filters.minRating.isNotBlank()) fields += "searchParams[minRating]" to filters.minRating.trim()
            }
            Tbd.SearchScope.FORUMS -> {
                if (filters.deepSearch) fields += "searchParams[tertiary_filters][]" to "forum_deep_search"
                if (filters.forumSection.isNotBlank()) fields += "searchParams[genre]" to filters.forumSection
            }
            else -> Unit
        }

        val html = postForm(Tbd.AJAX_SEARCH, fields, Tbd.BASE + "/index.php?initK=&all=")
        val kind = if (scope == Tbd.SearchScope.SERIES) Tbd.MediaKind.TV else Tbd.MediaKind.MOVIE
        return TbdParser.parseSearchResponse(html, scope, page, kind)
    }

    // ---------------------------------------------------------------- download

    /** Fetches the .torrent file only. Never touches swarm traffic. */
    suspend fun downloadPayload(id: String, title: String): Pair<String, ByteArray> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(Tbd.downloadUrl(id))
                .header("Referer", Tbd.torrentDetailUrl(id))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.bytes() ?: throw IOException("Empty response")
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")

                val bytes = if (raw.size > 2 && raw[0] == 0x1f.toByte() && raw[1] == 0x8b.toByte()) {
                    GZIPInputStream(raw.inputStream()).use { it.readBytes() }
                } else {
                    raw
                }

                if (!Tbd.looksLikeTorrent(bytes)) {
                    throw IOException("Server did not return a torrent file (session expired?)")
                }

                val suggested = response.header("Content-Disposition")
                    ?.let { Regex("filename=\"?([^\";]+)\"?").find(it)?.groupValues?.get(1) }
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }

                val name = Tbd.fileName(suggested ?: title, id)
                name to bytes
            }
        }

    /** Legacy in-memory save path, kept working for any caller that still uses it. */
    suspend fun download(id: String, title: String): SavedTorrent {
        val (name, bytes) = downloadPayload(id, title)
        return Tbd.saveTorrent(appContext, name, bytes)
    }

    /** Saves a screenshot from the detail page into the gallery / Downloads. */
    suspend fun downloadImage(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("Referer", Tbd.BASE + "/")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val bytes = response.body?.bytes() ?: throw IOException("Empty image")
            if (bytes.isEmpty()) throw IOException("Empty image")
            val mime = response.header("Content-Type")?.substringBefore(';')?.trim()
                ?.takeIf { it.startsWith("image/") } ?: "image/jpeg"
            val ext = when (mime) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                "image/gif" -> "gif"
                else -> "jpg"
            }
            val stamp = System.currentTimeMillis()
            val name = "tbddroid_$stamp.$ext"
            val resolver = appContext.contentResolver
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, mime)
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/TBDdroid")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IOException("Could not create image entry")
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: throw IOException("Could not write image")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Pictures/TBDdroid/$name"
            } else {
                // Android 8/9: keep saved images in app-specific storage (no extra permission).
                val dir = java.io.File(
                    appContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                    "TBDdroid",
                )
                if (!dir.exists()) dir.mkdirs()
                val file = java.io.File(dir, name)
                file.outputStream().use { it.write(bytes) }
                dir.absolutePath
            }
        }
    }

    // ---------------------------------------------------------------- personal / community

    suspend fun bookmarks(): CachedResult<BookmarksPage> {
        val key = "bookmarks:1"
        return try {
            val html = getHtml(Tbd.BOOKMARKS_PAGE)
            val page = TbdParser.parseBookmarks(html)
            OfflineCache.put(appContext, key, html)
            CachedResult(page, offline = false)
        } catch (failure: Throwable) {
            if (failure is kotlinx.coroutines.CancellationException) throw failure
            val cached = OfflineCache.get(appContext, key)?.let { TbdParser.parseBookmarks(it) }
            if (cached != null) CachedResult(cached, offline = true) else throw failure
        }
    }

    suspend fun downloadHistory(query: String, page: Int): DownloadHistoryPage {
        val html = getHtml(Tbd.downloadHistoryUrl(query, page))
        return TbdParser.parseDownloadHistory(html, page)
    }

    suspend fun notifications(query: String = ""): List<NotificationItem> {
        val html = getHtml(Tbd.notificationsUrl(query))
        return TbdParser.parseNotifications(html)
    }

    /** Asks the site's notification task to mark everything read. */
    suspend fun markNotificationsRead(ids: List<String> = emptyList()): Boolean {
        val fields = mutableListOf("task" to "markNotificationsAsRead")
        ids.take(40).forEach { fields += "ids[]" to it }
        val body = postRaw(Tbd.AJAX_SCRIPTS, fields, Tbd.notificationsUrl())
        if (body.isBlank()) return true
        val lower = body.lowercase()
        return lower.contains("success") || lower.contains("\"ok\"") ||
            lower.contains("true") || lower.contains("done") ||
            lower.contains("marked") || lower.contains("read")
    }

    /** Unread count straight from the site's pending-notifications task (JSON or plain number). */
    suspend fun pendingNotifications(): Int? {
        val body = postRaw(
            Tbd.AJAX_SCRIPTS,
            listOf("task" to "getPendingNotifications"),
            Tbd.notificationsUrl(),
        )
        if (body.isBlank() || body.trimStart().startsWith("<")) return null
        runCatching {
            val json = org.json.JSONObject(body)
            for (key in listOf("count", "pending", "unread", "total", "notifications")) {
                if (!json.has(key) || json.isNull(key)) continue
                when (val value = json.opt(key)) {
                    is Number -> return value.toInt()
                    is String -> value.trim().toIntOrNull()?.let { return it }
                    is org.json.JSONArray -> return value.length()
                }
            }
        }
        return Regex("\\d+").find(body)?.value?.toIntOrNull()
    }

    suspend fun snoozeNotification(id: String, time: String): Boolean {
        val body = postRaw(
            Tbd.AJAX_SCRIPTS,
            listOf("task" to "snoozeNotification", "id" to id, "time" to time),
            Tbd.notificationsUrl(),
        )
        return body.isBlank() || body.lowercase().contains("success")
    }

    suspend fun comments(torrentId: String, page: Int): CommentPage {
        val html = getHtml(Tbd.commentsUrl(torrentId, page))
        return TbdParser.parseComments(html, page)
    }

    suspend fun requests(
        sort: Tbd.RequestSort,
        query: String,
        category: String,
        mineUserId: String,
        page: Int,
    ): RequestsPage {
        val html = getHtml(Tbd.requestsUrl(sort, query, category, mineUserId, page))
        return TbdParser.parseRequests(html, page)
    }

    suspend fun requestDetail(id: String): RequestDetail {
        val html = getHtml(Tbd.requestDetailUrl(id))
        return TbdParser.parseRequestDetail(html, id)
    }

    suspend fun reseedRequests(page: Int): ReseedPage {
        val html = getHtml(Tbd.reseedUrl(page))
        return TbdParser.parseReseed(html, page)
    }

    suspend fun seedbonus(): SeedbonusPage {
        val html = getHtml(Tbd.SEEDBONUS_PAGE)
        return TbdParser.parseSeedbonus(html)
    }

    suspend fun seedbonusHistory(page: Int): List<BonusHistoryItem> {
        val html = getHtml(Tbd.seedbonusHistoryUrl(page))
        return TbdParser.parseBonusHistory(html)
    }

    suspend fun seedbonusBreakdown(): List<SeedRate> {
        val html = getHtml(Tbd.seedbonusBreakdownUrl())
        return TbdParser.parseSeedRates(html)
    }

    suspend fun hnr(): HnrPage {
        val html = getHtml(Tbd.hnrUrl())
        return TbdParser.parseHnr(html)
    }

    suspend fun reference(kind: Tbd.ReferenceKind): ReferenceDoc {
        val html = getHtml(Tbd.referenceUrl(kind))
        return TbdParser.parseReference(html, kind)
    }

    suspend fun referenceArticle(url: String, fallbackTitle: String): Pair<String, String> {
        val html = getHtml(url)
        return TbdParser.parseReferenceArticle(html, fallbackTitle)
    }

    suspend fun userClasses(): List<UserClassInfo> {
        val html = getHtml(Tbd.USER_CLASSES_PAGE)
        return TbdParser.parseUserClasses(html)
    }

    suspend fun teams(): List<TeamInfo> {
        val html = getHtml(Tbd.TEAMS_PAGE)
        return TbdParser.parseTeams(html)
    }

    suspend fun trackerStatus(userId: String): TrackerStatus {
        val html = getHtml(Tbd.trackerUrl(userId))
        return TbdParser.parseTrackerStatus(html)
    }

    /** Latest GitHub release of the app itself; null when offline or nothing is published. */
    suspend fun latestRelease(): UpdateInfo? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(Tbd.GITHUB_LATEST)
            .header("Accept", "application/vnd.github+json")
            .build()
        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                val json = org.json.JSONObject(body)
                val tag = json.optString("tag_name").trim().removePrefix("v").removePrefix("V")
                if (tag.isEmpty()) return@use null
                UpdateInfo(
                    tag = json.optString("tag_name").trim(),
                    version = tag,
                    url = json.optString("html_url"),
                    notes = json.optString("body").take(4000),
                )
            }
        }.getOrNull()
    }

    // ---------------------------------------------------------------- transport

    internal suspend fun getHtml(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Referer", Tbd.BASE + "/")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body?.string().orEmpty()
            checkUsable(body)
            body
        }
    }

    internal suspend fun postPage(
        path: String,
        fields: List<Pair<String, String>>,
        referer: String,
    ): String = postForm(path, fields, referer)

    private suspend fun postForm(
        path: String,
        fields: List<Pair<String, String>>,
        referer: String,
    ): String = withContext(Dispatchers.IO) {
        val form = fields.joinToString("&") { (key, value) -> encode(key) + "=" + encode(value) }
        val request = Request.Builder()
            .url(Tbd.BASE + path)
            .header("Accept", "*/*")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Origin", Tbd.BASE)
            .header("Referer", referer)
            .post(form.toRequestBody(FORM))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body?.string().orEmpty()
            checkUsable(body)
            body
        }
    }

    /** POST that accepts JSON / plain-text AJAX replies (ajscripts.php tasks). */
    internal suspend fun postRaw(
        path: String,
        fields: List<Pair<String, String>>,
        referer: String,
    ): String = withContext(Dispatchers.IO) {
        val form = fields.joinToString("&") { (key, value) -> encode(key) + "=" + encode(value) }
        val request = Request.Builder()
            .url(Tbd.BASE + path)
            .header("Accept", "application/json, text/javascript, */*; q=0.01")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Origin", Tbd.BASE)
            .header("Referer", referer)
            .post(form.toRequestBody(FORM))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body?.string().orEmpty()
            if (body.contains("<title>Just a moment", ignoreCase = true)) {
                throw IOException("Cloudflare wants a browser check. Reopen the sign-in page.")
            }
            body
        }
    }

    private fun checkUsable(body: String) {
        if (body.isBlank()) {
            throw IOException("The site returned an empty answer. Session may have expired.")
        }
        if (body.contains("<title>Just a moment", ignoreCase = true)) {
            throw IOException("Cloudflare wants a browser check. Reopen the sign-in page.")
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private companion object {
        val FORM: MediaType = "application/x-www-form-urlencoded; charset=UTF-8".toMediaType()
    }
}

/** One HTTP client for pages, downloads and images, all using the WebView's cookies. */
object TbdHttp {

    fun client(context: Context): OkHttpClient {
        val userAgent = WebSettings.getDefaultUserAgent(context)
        return OkHttpClient.Builder()
            .cookieJar(WebCookieJar())
            .addInterceptor(Interceptor { chain ->
                val request = chain.request()
                if (request.header("User-Agent") == null) {
                    chain.proceed(request.newBuilder().header("User-Agent", userAgent).build())
                } else {
                    chain.proceed(request)
                }
            })
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}

/** Coil loader that reuses the signed-in session, so posters behind the login load. */
object TbdImages {

    @Volatile
    private var cached: ImageLoader? = null

    fun loader(context: Context): ImageLoader {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val created = ImageLoader.Builder(context.applicationContext)
                .callFactory(TbdHttp.client(context.applicationContext))
                .crossfade(true)
                .build()
            cached = created
            return created
        }
    }
}

/** Bridges OkHttp's cookie handling onto the WebView cookie store. */
internal class WebCookieJar : CookieJar {
    private val manager = CookieManager.getInstance()

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val header = runCatching { manager.getCookie(url.toString()) }.getOrNull()
            ?: return emptyList()
        return header.split(';').mapNotNull { part ->
            val trimmed = part.trim()
            if (trimmed.isEmpty() || !trimmed.contains('=')) null
            else runCatching { Cookie.parse(url, trimmed) }.getOrNull()
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookies.forEach { cookie ->
            runCatching { manager.setCookie(url.toString(), cookie.toString()) }
        }
        runCatching { manager.flush() }
    }
}
