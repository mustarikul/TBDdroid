package app.tbd.explorer

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

/**
 * Authenticated access to TorrentBD, sharing the WebView cookie store.
 *
 * Sign-in itself cannot happen here: account-login.php runs reCAPTCHA v3 and mints the
 * token in JavaScript, and the site sits behind Cloudflare's browser check. The user
 * signs in inside a WebView; this class then reuses the cookies it left behind
 * (ts_argon, cf_clearance, tc_uas, user, x_auth, ufp).
 */
class TbdSession(context: Context) {

    private val appContext = context.applicationContext
    private val userAgent: String = WebSettings.getDefaultUserAgent(appContext)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(WebCookieJar())
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun hasSession(): Boolean = Tbd.hasSessionCookie()

    fun signOut() {
        val cm = CookieManager.getInstance()
        cm.removeAllCookies(null)
        cm.flush()
    }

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

    /** Fetches the .torrent file only. Never touches swarm traffic. */
    suspend fun download(id: String, title: String): File = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("${Tbd.BASE}/download.php?id=$id")
            .header("User-Agent", userAgent)
            .header("Referer", "${Tbd.BASE}/torrents-details.php?id=$id")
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
            val file = File(Tbd.downloadDir(appContext), name)
            file.writeBytes(bytes)
            file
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
            .header("User-Agent", userAgent)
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
            if (body.isBlank()) {
                throw IOException("The site returned an empty answer. Session may have expired.")
            }
            body
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private companion object {
        val FORM: MediaType = "application/x-www-form-urlencoded; charset=UTF-8".toMediaType()
    }
}

/** Bridges OkHttp's cookie handling onto the WebView cookie store. */
private class WebCookieJar : CookieJar {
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
