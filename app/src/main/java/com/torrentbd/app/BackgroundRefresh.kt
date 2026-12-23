package com.torrentbd.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Schedules the signed-in background check and posts "Messages and alerts" notifications. */
object BackgroundRefresh {
    const val PREFS = "tbddroid_settings"
    const val KEY_ENABLED = "background_checks"
    const val KEY_LAST = "last_pending_count"
    const val KEY_MAILBOX_LAST = "last_mailbox_unread"
    const val CHANNEL_ID = "messages_alerts"
    const val CHANNEL_NAME = "Messages and alerts"
    const val PERIODIC_WORK = "tbddroid_pending_notifications"
    const val NOW_WORK = "tbddroid_pending_notifications_now"

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "Site notifications and private messages" }
        manager.createNotificationChannel(channel)
    }

    fun schedule(context: Context) {
        if (!enabled(context) || !Tbd.hasSessionCookie()) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<TbdWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }
    }

    /** Cheap "on app open" check, in addition to the 15-minute periodic window. */
    fun syncNow(context: Context) {
        if (!enabled(context) || !Tbd.hasSessionCookie()) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<TbdWorker>()
            .setConstraints(constraints)
            .build()
        runCatching {
            WorkManager.getInstance(context).enqueueUniqueWork(
                NOW_WORK,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }

    fun cancel(context: Context) {
        runCatching {
            val manager = WorkManager.getInstance(context)
            manager.cancelUniqueWork(PERIODIC_WORK)
            manager.cancelUniqueWork(NOW_WORK)
        }
    }

    fun baseline(context: Context, unread: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_LAST, unread.coerceAtLeast(0)).apply()
    }

    fun reset(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY_LAST).remove(KEY_MAILBOX_LAST).apply()
    }

    fun notifyPending(context: Context, count: Int) {
        if (count <= 0) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        runCatching {
            ensureChannel(context)
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            fun destination(link: String, requestCode: Int): PendingIntent {
                val intent = Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse(link)
                    addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                return PendingIntent.getActivity(context, requestCode, intent, flags)
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(if (count == 1) "New notification on TorrentBD" else "$count new notifications")
                .setContentText("Tap to open Messages and alerts")
                .setNumber(count)
                .setContentIntent(destination("tbddroid://notifications", 4101))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .addAction(0, "Mailbox", destination("tbddroid://mailbox", 4102))
                .build()
            manager.notify(4100, notification)
        }
    }
}

/**
 * Uses the cookies left by the in-app sign-in only. It never asks for credentials and
 * silently stops when there is no session, no permission or background checks are off.
 */
class TbdWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences(BackgroundRefresh.PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(BackgroundRefresh.KEY_ENABLED, true)) return Result.success()
        if (!Tbd.hasSessionCookie()) return Result.success()

        val pending = runCatching { TbdSession(applicationContext).pendingNotifications() }
        val count = pending.getOrNull()
        if (count == null) {
            // A transient HTTP / offline failure: WorkManager will try again later.
            val message = pending.exceptionOrNull()?.message.orEmpty()
            return if (message.contains("HTTP 403") || message.contains("HTTP 401")) {
                Result.success()
            } else {
                Result.retry()
            }
        }

        val hasBaseline = prefs.contains(BackgroundRefresh.KEY_LAST)
        val last = prefs.getInt(BackgroundRefresh.KEY_LAST, 0)
        if (hasBaseline && count > last) {
            BackgroundRefresh.notifyPending(applicationContext, count)
        }
        prefs.edit().putInt(BackgroundRefresh.KEY_LAST, count).apply()
        return Result.success()
    }
}
