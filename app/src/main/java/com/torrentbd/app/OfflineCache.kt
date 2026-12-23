package com.torrentbd.app

import android.content.Context
import java.io.File
import java.security.MessageDigest

/** A value loaded from the network, or from the last saved copy when offline. */
data class CachedResult<T>(val value: T, val offline: Boolean = false)

/**
 * Small file-backed offline store for pages the user has already opened:
 * torrent details, the first bookmarks page, watchlists and reference pages.
 * Everything stays in the app's private files directory and is cleared on sign out
 * only when the user chooses "Clear local data".
 */
object OfflineCache {
    private fun dir(context: Context): File = File(context.filesDir, "offline").apply { mkdirs() }

    private fun keyName(key: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return digest + ".txt"
    }

    private fun file(context: Context, key: String): File = File(dir(context), keyName(key))

    fun put(context: Context, key: String, value: String) {
        runCatching {
            val target = file(context, key)
            val temp = File(target.parentFile, target.name + ".tmp")
            temp.writeText(value, Charsets.UTF_8)
            if (!temp.renameTo(target)) {
                target.writeText(value, Charsets.UTF_8)
                temp.delete()
            }
        }
    }

    fun get(context: Context, key: String): String? = runCatching {
        val target = file(context, key)
        if (!target.exists()) null else target.readText(Charsets.UTF_8).takeIf { it.isNotBlank() }
    }.getOrNull()

    fun remove(context: Context, key: String) {
        runCatching { file(context, key).delete() }
    }

    fun size(context: Context): Long = runCatching {
        val base = File(context.filesDir, "offline")
        base.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }.getOrDefault(0L)

    fun clear(context: Context): Long {
        val bytes = size(context)
        runCatching { File(context.filesDir, "offline").deleteRecursively() }
        return bytes
    }

    fun formatSize(bytes: Long): String = when {
        bytes <= 0L -> "0 B"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
