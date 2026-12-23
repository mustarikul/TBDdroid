package com.torrentbd.app

import android.content.Intent
import android.net.Uri

/** Destinations reachable from a web link, a shared text, a notification or a launcher shortcut. */
sealed interface DeepDestination {
    data class Torrent(val id: String) : DeepDestination
    data class ForumTopic(val id: String) : DeepDestination
    data class Media(val id: String, val kind: Tbd.MediaKind) : DeepDestination
    data class Search(val query: String) : DeepDestination
    data object SearchTab : DeepDestination
    data object Bookmarks : DeepDestination
    data object Hnr : DeepDestination
    data object Mailbox : DeepDestination
    data object Seedbonus : DeepDestination
    data object Notifications : DeepDestination
    data object MyDownloads : DeepDestination
}

object DeepLinks {
    private val URL_REGEX = Regex("https?://[^\\s<>\"']+")

    /** Parses a torrentbd.net link or one of the app's own tbddroid:// shortcut links. */
    fun parseUri(uri: Uri?): DeepDestination? {
        if (uri == null) return null
        val scheme = uri.scheme.orEmpty().lowercase()
        if (scheme == "tbddroid") {
            val route = (uri.host ?: uri.path.orEmpty().trim('/')).lowercase()
            val id = uri.getQueryParameter("id").orEmpty().trim()
            return when (route) {
                "torrent" -> id.takeIf { it.isNotEmpty() }?.let { DeepDestination.Torrent(it) }
                "search" -> uri.getQueryParameter("q")?.trim()?.takeIf { it.isNotEmpty() }
                    ?.let { DeepDestination.Search(it) } ?: DeepDestination.SearchTab
                "bookmarks" -> DeepDestination.Bookmarks
                "hnr" -> DeepDestination.Hnr
                "mailbox" -> DeepDestination.Mailbox
                "seedbonus" -> DeepDestination.Seedbonus
                "notifications" -> DeepDestination.Notifications
                "downloads" -> DeepDestination.MyDownloads
                else -> null
            }
        }
        val host = uri.host.orEmpty().lowercase().removePrefix("www.")
        if (host != "torrentbd.net") return null
        val path = uri.path.orEmpty().lowercase()
        return when {
            path.endsWith("/torrents-details.php") -> {
                val id = uri.getQueryParameter("id").orEmpty().trim()
                id.takeIf { it.isNotEmpty() && it.all { c -> c.isDigit() } }?.let { DeepDestination.Torrent(it) }
            }
            path.endsWith("/forums.php") -> {
                val action = uri.getQueryParameter("action").orEmpty().lowercase()
                val id = uri.getQueryParameter("topicid").orEmpty().trim()
                if (action == "viewtopic" && id.isNotEmpty() && id.all { c -> c.isDigit() }) {
                    DeepDestination.ForumTopic(id)
                } else null
            }
            path.endsWith("/movies.php") || path.endsWith("/tv.php") -> {
                val module = uri.getQueryParameter("module").orEmpty().lowercase()
                val id = uri.getQueryParameter("id").orEmpty().trim()
                if (module == "torrents" && id.isNotEmpty() && id.all { c -> c.isDigit() }) {
                    val kind = if (path.endsWith("/tv.php")) Tbd.MediaKind.TV else Tbd.MediaKind.MOVIE
                    DeepDestination.Media(id, kind)
                } else null
            }
            else -> null
        }
    }

    /** Shared plain text: a torrentbd.net link opens that page, anything else starts a search. */
    fun parseText(raw: String?): DeepDestination? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        val link = URL_REGEX.find(text)?.value
            ?.trimEnd('.', ',', ';', ')', ']', '}', '!', '?', '"', '\'')
        if (link != null) {
            val direct = parseUri(Uri.parse(link))
            if (direct != null) return direct
        }
        return DeepDestination.Search(text.take(200))
    }

    fun parseIntent(intent: Intent?): DeepDestination? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_VIEW -> parseUri(intent.data)
            Intent.ACTION_SEND -> if (intent.type.orEmpty().startsWith("text/")) {
                parseText(intent.getStringExtra(Intent.EXTRA_TEXT))
            } else null
            else -> null
        }
    }
}
