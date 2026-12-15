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
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

sealed interface LoginResult {
    data class Success(val message: String) : LoginResult
    data class NeedsOtp(val message: String) : LoginResult
    data class Failed(val message: String) : LoginResult
    data class Blocked(val message: String) : LoginResult
}

/**
 * Talks to TorrentBD with the same session the WebView cookie store holds.
 *
 * The site is behind Cloudflare's browser check, so OkHttp can only get through
 * once a real WebView has solved that challenge and left its cookies behind.
 * Sharing CookieManager means we never copy tokens around by hand.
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

    suspend fun login(
        username: String,
        password: String,
        otp: String? = null,
        phase: Int = 1,
    ): LoginResult {
        val body = postForm(
            path = Tbd.AJAX_LOGIN,
            fields = listOf(
                "username" to username,
                "password" to password,
                "auth_login" to "",
                "recaptcha_token" to "",
                "otp" to (otp ?: ""),
                "login_phase" to phase.toString(),
                "_remember" to "yes",
                "extra" to "",
            ),
            referer = Tbd.LOGIN_PAGE,
        )

        if (!body.trimStart().startsWith("{")) {
            return LoginResult.Blocked(
                "The site returned a Cloudflare check page instead of JSON. Use the browser sign-in."
            )
        }

        val json = runCatching { JSONObject(body) }.getOrElse {
            return LoginResult.Failed("Unexpected response from the login endpoint.")
        }

        val success = json.optBoolean("success", false)
        val mfa = json.optBoolean("mfa", false)
        val message = json.optString("message").ifBlank {
            if (success) "Signed in" else "Sign-in failed"
        }

        return when {
            mfa -> LoginResult.NeedsOtp(message)
            success -> LoginResult.Success(message)
            else -> LoginResult.Failed(message)
        }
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
            "searchParams[secondary_filters_extended]" to "",
        )
        if (category.isNotBlank()) fields += "searchParams[torrentcats][]" to category
        if (freeleech) fields += "searchParams[tertiary_filters][]" to "freeleech"
        if (internalOnly) fields += "searchParams[tertiary_filters][]" to "internal"
        if (activeOnly) fields += "searchParams[tertiary_filters][]" to "active"

        val html = postForm(Tbd.AJAX_SEARCH, fields, Tbd.BASE + "/")
        return TbdParser.parseSearch(html, page)
    }

    /** Fetches the .torrent file itself. Never downloads content, only the metadata file. */
    suspend fun download(id: String, title: String): File = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("${Tbd.BASE}/download.php?id=$id")
            .header("User-Agent", userAgent)
            .header("Referer", "${Tbd.BASE}/torrents-details.php?id=$id")
            .build()

        val bytes = client.newCall(request).execute().use { response ->
            val raw = response.body?.bytes() ?: throw IOException("Empty response")
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            if (raw.size > 2 && raw[0] == 0x1f.toByte() && raw[1] == 0x8b.toByte()) {
                GZIPInputStream(raw.inputStream()).use { it.readBytes() }
            } else {
                raw
            }
        }

        if (!Tbd.looksLikeTorrent(bytes)) {
            throw IOException("Server did not return a torrent file (session expired?)")
        }

        val file = File(Tbd.downloadDir(appContext), Tbd.fileName(title, id))
        file.writeBytes(bytes)
        file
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
            .header("Accept", "text/html, */*; q=0.01")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Origin", Tbd.BASE)
            .header("Referer", referer)
            .post(form.toRequestBody(FORM))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            response.body?.string().orEmpty()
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
