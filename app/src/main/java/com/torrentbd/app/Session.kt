package com.torrentbd.app

import android.content.Context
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

    suspend fun media(kind: Tbd.MediaKind, module: Tbd.MediaModule, page: Int): MediaPage {
        val html = getHtml(Tbd.mediaUrl(kind, module, page))
        return TbdParser.parseMediaList(html, kind, page)
    }

    suspend fun mediaDetail(kind: Tbd.MediaKind, id: String): MediaDetail {
        val html = getHtml(Tbd.mediaDetailUrl(kind, id))
        return TbdParser.parseMediaDetail(html, kind, id)
    }

    suspend fun torrentDetail(id: String): TorrentDetail {
        val pageUrl = Tbd.torrentDetailUrl(id)
        val html = getHtml(pageUrl)
        // The description (MediaInfo, screenshots) is injected by ajloaddescr.php after load.
        val description = runCatching {
            postForm(Tbd.AJAX_DESCRIPTION, listOf("i" to id), pageUrl)
        }.getOrDefault("")
        return TbdParser.parseTorrentDetail(html, id, description)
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

    /** The home page's Torrents block, fetched from the same endpoint its own JS uses. */
    suspend fun homeTorrents(
        filter: Tbd.HomeFilter,
        categories: Set<String>,
        page: Int,
    ): SearchPage {
        val fields = mutableListOf(
            "page" to page.toString(),
            "origin" to "home",
            "sortBy" to "",
            "order" to "",
            "query" to "",
            "fl" to "false",
            "intRelease" to "false",
            "active" to "false",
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

    suspend fun search(
        query: String,
        page: Int,
        category: String,
        sort: String,
        freeleech: Boolean,
        internalOnly: Boolean,
        activeOnly: Boolean,
    ): SearchPage {
        val fields = mutableListOf(
            "page" to page.toString(),
            "kuddus_searchtype" to "torrents",
            "kuddus_searchkey" to query,
            "searchParams[sortBy]" to sort,
            "searchParams[special_filters]" to Tbd.SPECIAL_FILTER,
            "searchParams[secondary_filters_extended]" to "",
        )
        if (category.isNotBlank()) fields += "searchParams[torrentcats][]" to category
        if (freeleech) fields += "searchParams[tertiary_filters][]" to "freeleech"
        if (internalOnly) fields += "searchParams[tertiary_filters][]" to "internal"
        if (activeOnly) fields += "searchParams[tertiary_filters][]" to "active"

        val html = postForm(Tbd.AJAX_SEARCH, fields, Tbd.BASE + "/index.php?initK=&all=")
        return TbdParser.parseSearch(html, page)
    }

    // ---------------------------------------------------------------- download

    /** Fetches the .torrent file only. Never touches swarm traffic. */
    suspend fun download(id: String, title: String): SavedTorrent = withContext(Dispatchers.IO) {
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
            Tbd.saveTorrent(appContext, name, bytes)
        }
    }

    // ---------------------------------------------------------------- transport

    private suspend fun getHtml(url: String): String = withContext(Dispatchers.IO) {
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
