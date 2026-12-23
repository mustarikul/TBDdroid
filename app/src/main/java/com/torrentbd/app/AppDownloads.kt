package com.torrentbd.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException

/** One .torrent saved by the app, kept locally so it can be reopened or re-shared. */
data class LocalDownload(
    val id: String,
    val title: String,
    val fileName: String,
    val sizeBytes: Long,
    val savedAt: Long,
    val uri: String,
    val location: String,
)

/**
 * Saves downloaded .torrent files into the public Download/TBDdroid folder.
 * Android 10+ writes through MediaStore; Android 8/9 uses the public Downloads
 * directory (after WRITE_EXTERNAL_STORAGE is granted) plus a FileProvider copy
 * for sharing. Completion notifications and the local "My downloads" list live here.
 */
object AppDownloads {
    private const val PREFS = "tbddroid_downloads"
    private const val KEY = "items"
    const val CHANNEL_ID = "downloads"
    const val CHANNEL_NAME = "Downloads"

    fun load(context: Context): List<LocalDownload> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val id = item.optString("id")
                val uri = item.optString("uri")
                if (id.isBlank() || uri.isBlank()) return@mapNotNull null
                LocalDownload(
                    id = id,
                    title = item.optString("title"),
                    fileName = item.optString("fileName"),
                    sizeBytes = item.optLong("sizeBytes"),
                    savedAt = item.optLong("savedAt"),
                    uri = uri,
                    location = item.optString("location"),
                )
            }
        }.getOrDefault(emptyList()).sortedByDescending { it.savedAt }
    }

    private fun persist(context: Context, items: List<LocalDownload>) {
        val array = JSONArray()
        items.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("title", entry.title)
                    put("fileName", entry.fileName)
                    put("sizeBytes", entry.sizeBytes)
                    put("savedAt", entry.savedAt)
                    put("uri", entry.uri)
                    put("location", entry.location)
                },
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, array.toString()).apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    fun remove(context: Context, id: String) {
        persist(context, load(context).filterNot { it.id == id })
    }

    /** Writes the .torrent into Download/TBDdroid and returns the saved entry. */
    fun save(
        context: Context,
        id: String,
        title: String,
        suggestedName: String,
        bytes: ByteArray,
    ): LocalDownload {
        val name = Tbd.fileName(suggestedName.ifBlank { title }, id)
        val savedAt = System.currentTimeMillis()
        val uri: Uri
        val location: String
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/x-bittorrent")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/TBDdroid")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val inserted = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Could not create the file in Download/TBDdroid")
            try {
                resolver.openOutputStream(inserted)?.use { it.write(bytes) }
                    ?: throw IOException("Could not write to Download/TBDdroid")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(inserted, values, null, null)
            } catch (failure: Throwable) {
                runCatching { resolver.delete(inserted, null, null) }
                throw failure
            }
            uri = inserted
            location = "Download/TBDdroid/$name"
        } else {
            @Suppress("DEPRECATION")
            val publicDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "TBDdroid",
            )
            if (!publicDir.exists() && !publicDir.mkdirs()) {
                throw IOException("Could not create Download/TBDdroid")
            }
            val publicFile = uniqueFile(publicDir, name)
            publicFile.writeBytes(bytes)
            // FileProvider cannot expose the public directory on API 26-28, so keep an
            // app-private copy with the same name for open/share intents.
            val privateDir = Tbd.downloadDir(context)
            val privateFile = uniqueFile(privateDir, publicFile.name)
            privateFile.writeBytes(bytes)
            uri = FileProvider.getUriForFile(context, context.packageName + ".files", privateFile)
            location = "Download/TBDdroid/${publicFile.name}"
        }
        val entry = LocalDownload(
            id = id,
            title = title.ifBlank { name },
            fileName = name,
            sizeBytes = bytes.size.toLong(),
            savedAt = savedAt,
            uri = uri.toString(),
            location = location,
        )
        persist(context, listOf(entry) + load(context).filterNot { it.id == id })
        notifySaved(context, entry)
        return entry
    }

    private fun uniqueFile(dir: File, name: String): File {
        var file = File(dir, name)
        var index = 1
        val suffix = name.substringAfterLast('.', "")
        val base = name.removeSuffix(if (suffix.isEmpty()) "" else ".$suffix")
        while (file.exists()) {
            file = File(dir, if (suffix.isEmpty()) "$base ($index)" else "$base ($index).$suffix")
            index++
        }
        return file
    }

    fun formatSize(bytes: Long): String = when {
        bytes <= 0L -> "0 B"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }

    fun formatDate(millis: Long): String = runCatching {
        java.text.SimpleDateFormat("d MMM yyyy, HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(millis))
    }.getOrDefault("")

    private fun uriOf(entry: LocalDownload): Uri = Uri.parse(entry.uri)

    private fun withGrant(intent: Intent, context: Context, entry: LocalDownload): Intent {
        val uri = uriOf(entry)
        intent.clipData = ClipData.newUri(context.contentResolver, entry.fileName, uri)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return intent
    }

    fun openWithIntent(context: Context, entry: LocalDownload): Intent =
        withGrant(Intent(Intent.ACTION_VIEW).setDataAndType(uriOf(entry), "application/x-bittorrent"), context, entry)

    fun shareIntent(context: Context, entry: LocalDownload): Intent =
        withGrant(
            Intent(Intent.ACTION_SEND).apply {
                type = "application/x-bittorrent"
                putExtra(Intent.EXTRA_STREAM, uriOf(entry))
                putExtra(Intent.EXTRA_SUBJECT, entry.fileName)
            },
            context,
            entry,
        )

    fun openWith(context: Context, entry: LocalDownload) {
        runCatching { context.startActivity(Intent.createChooser(openWithIntent(context, entry), "Open .torrent with")) }
            .onFailure {
                Toast.makeText(context, "No app can open .torrent files", Toast.LENGTH_SHORT).show()
            }
    }

    fun share(context: Context, entry: LocalDownload) {
        runCatching { context.startActivity(Intent.createChooser(shareIntent(context, entry), "Share .torrent")) }
            .onFailure {
                Toast.makeText(context, "No app can share this file", Toast.LENGTH_SHORT).show()
            }
    }

    /** Notification channel for finished downloads. */
    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "Finished .torrent downloads" }
        manager.createNotificationChannel(channel)
    }

    private fun notifySaved(context: Context, entry: LocalDownload) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        runCatching {
            ensureChannel(context)
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val openDetail = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("tbddroid://torrent?id=" + Uri.encode(entry.id))
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val content = PendingIntent.getActivity(context, entry.id.hashCode(), openDetail, flags)
            val openWith = PendingIntent.getActivity(
                context,
                entry.id.hashCode() + 1,
                Intent.createChooser(openWithIntent(context, entry), "Open .torrent with"),
                flags,
            )
            val share = PendingIntent.getActivity(
                context,
                entry.id.hashCode() + 2,
                Intent.createChooser(shareIntent(context, entry), "Share .torrent"),
                flags,
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle("Torrent saved")
                .setContentText("${entry.fileName} · ${formatSize(entry.sizeBytes)}")
                .setStyle(NotificationCompat.BigTextStyle().bigText("Saved to ${entry.location}"))
                .setContentIntent(content)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .addAction(0, "Open with", openWith)
                .addAction(0, "Share", share)
                .build()
            manager.notify(entry.id.hashCode(), notification)
        }
    }
}
