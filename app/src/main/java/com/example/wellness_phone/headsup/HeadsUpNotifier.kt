package com.example.wellness_phone.headsup

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.wellness_phone.AppLaunch
import com.example.wellness_phone.NotificationIds
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.viewmodel.MainTab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val CHANNEL_ID = "heads_up"
private const val EXTRA_WINDOW_START = "window_start_millis"
// Android shows at most three actions, so two tasks share the row with "Not now"; all tasks are listed in the text.
private const val MAX_TASK_ACTIONS = 2
private const val TASK_LIST_SEPARATOR = ", "

object HeadsUpNotifier {

    // Covers both the runtime permission and notifications the user turned off for the app.
    fun canPost(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun show(context: Context, window: RiskyWindow, windowStartMillis: Long, tasks: List<String>) {
        if (!canPost(context)) return
        createChannel(context)
        val text = headsUpText(context.resources, window)
        val body = headsUpBody(context, text, tasks)
        // The body and every task button land on the Tasks tab, and opening the app clears the heads-up.
        val openTasks = AppLaunch.pendingIntent(
            context, AppLaunch.REQUEST_OPEN_TASKS_FROM_HEADS_UP, MainTab.TASKS, NotificationIds.HEADS_UP,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.heads_up_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openTasks)
            // Real time, not the demo clock: the shade shows "now", not an age measured from a moved clock.
            .setWhen(context.appContainer.movableClock.realInstant().toEpochMilli())
            .setAutoCancel(true)
        tasks.take(MAX_TASK_ACTIONS).forEach { title -> builder.addAction(0, title, openTasks) }
        builder.addAction(0, context.getString(R.string.heads_up_not_now), notNow(context, windowStartMillis))
        // Checked by canPost above; lint cannot see that.
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(context).notify(NotificationIds.HEADS_UP, builder.build())
    }

    private fun headsUpBody(context: Context, text: String, tasks: List<String>): String {
        val why = "$text ${context.getString(R.string.heads_up_why)}"
        if (tasks.isEmpty()) return why
        return why + "\n" + context.getString(R.string.heads_up_instead, tasks.joinToString(TASK_LIST_SEPARATOR))
    }

    private fun notNow(context: Context, windowStartMillis: Long) = PendingIntent.getBroadcast(
        context, 100,
        Intent(context, NotNowReceiver::class.java).putExtra(EXTRA_WINDOW_START, windowStartMillis),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID, context.getString(R.string.heads_up_channel_name), NotificationManager.IMPORTANCE_DEFAULT,
        )
        channel.description = context.getString(R.string.heads_up_channel_description)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}

/** "Not now": silences that window and dismisses the notification. */
class NotNowReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val start = intent.getLongExtra(EXTRA_WINDOW_START, -1L)
        NotificationManagerCompat.from(context).cancel(NotificationIds.HEADS_UP)
        if (start < 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                context.appContainer.notificationBudget.recordSilenced(start)
            } finally {
                pending.finish()
            }
        }
    }
}
