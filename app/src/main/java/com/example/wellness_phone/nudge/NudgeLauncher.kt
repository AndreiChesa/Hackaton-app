package com.example.wellness_phone.nudge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.example.wellness_phone.NotificationIds
import com.example.wellness_phone.R

private const val CHANNEL_ID = "nudges"

object NudgeLauncher {
    // Same path as the A0 spike: with "draw over other apps" a service may start an activity from the background.
    fun show(context: Context, nudge: Nudge) {
        val intent = NudgeActivity.intent(context, nudge)
        if (Settings.canDrawOverlays(context)) {
            context.startActivity(intent)
            return
        }
        postFullScreenNotification(context, intent, nudge)
    }

    private fun postFullScreenNotification(context: Context, intent: Intent, nudge: Nudge) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        createChannel(context, notificationManager)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.nudge_title))
            .setContentText(nudge.reasonText)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(NotificationIds.PAUSE_SCREEN_FALLBACK, notification)
    }

    private fun createChannel(context: Context, notificationManager: NotificationManager) {
        val channel = NotificationChannel(
            CHANNEL_ID, context.getString(R.string.nudge_channel_name), NotificationManager.IMPORTANCE_HIGH,
        )
        channel.description = context.getString(R.string.pause_channel_description)
        notificationManager.createNotificationChannel(channel)
    }
}

// Known names first: since Android 11 the label of another app needs package visibility, which this app does not declare.
fun appDisplayName(context: Context, packageName: String): String {
    DEFAULT_TAGGED_APP_NAMES[packageName]?.let { return it }
    val packageManager = context.packageManager
    return runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(context.getString(R.string.pause_unknown_app))
}
