package com.syahrul.gamebooster

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

object RestoreNotification {
    const val CHANNEL_ID = "gb_resolution_guard"
    private const val NOTIFICATION_ID = 4001
    const val EXTRA_FORCE_RESTORE = "com.syahrul.gamebooster.FORCE_RESTORE"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Pemulihan Resolusi Darurat",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Notifikasi saat resolusi layar diturunkan agar mudah dipulihkan kapan saja."
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun show(context: Context, profileLabel: String, gameName: String?) {
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val restoreIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_FORCE_RESTORE, true)
        }
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openPi = PendingIntent.getActivity(context, 10, openIntent, piFlags)
        val restorePi = PendingIntent.getActivity(context, 11, restoreIntent, piFlags)

        val subtitle = if (!gameName.isNullOrBlank()) {
            "Mode game ($gameName) • $profileLabel"
        } else {
            "Resolusi diubah sementara • $profileLabel"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_revert)
            .setContentTitle("GameBooster aktif — Resolusi ringan")
            .setContentText("$subtitle. Ketuk tombol untuk pulihkan.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$subtitle.\nKembali ke GameBooster atau tekan Pulihkan Resolusi untuk kembali ke 1080×2436 (420 dpi).")
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPi)
            .addAction(
                android.R.drawable.ic_menu_revert,
                "Pulihkan Resolusi",
                restorePi
            )
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        try {
            nm.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted yet on Android 13+; banner inside app still works.
        }
    }

    fun cancel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIFICATION_ID)
    }
}
