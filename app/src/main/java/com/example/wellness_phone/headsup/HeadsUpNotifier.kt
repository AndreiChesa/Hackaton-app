package com.example.wellness_phone.headsup

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.wellness_phone.MainActivity
import com.example.wellness_phone.NotificationIds
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.detection.RiskyWindow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val CHANNEL_ID = "heads_up"
private const val EXTRA_WINDOW_START = "window_start_millis"
// Android shows at most three actions, so two tasks share the row with "Not now"; all tasks are listed in the text.
private const val MAX_TASK_ACTIONS = 2

object HeadsUpNotifier {

    fun show(context: Context, window: RiskyWindow, windowStartMillis: Long, tasks: List<String>) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) return
        createChannel(context)
        val text = headsUpText(window)
        val why = "$text We're telling you so you have time to choose."
        val body = if (tasks.isEmpty()) why else why + "\nInstead: " + tasks.joinToString(" · ")
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("A small heads-up")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp(context, 0))
            .setAutoCancel(true)
        tasks.take(MAX_TASK_ACTIONS).forEachIndexed { i, title ->
            builder.addAction(0, title, openApp(context, i + 1))
        }
        builder.addAction(0, "Not now", notNow(context, windowStartMillis))
        NotificationManagerCompat.from(context).notify(NotificationIds.HEADS_UP, builder.build())
    }

    private fun openApp(context: Context, requestCode: Int) = PendingIntent.getActivity(
        context, requestCode, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
    )

    private fun notNow(context: Context, windowStartMillis: Long) = PendingIntent.getBroadcast(
        context, 100,
        Intent(context, NotNowReceiver::class.java).putExtra(EXTRA_WINDOW_START, windowStartMillis),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL_ID, "Heads-ups before busy hours", NotificationManager.IMPORTANCE_DEFAULT)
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
