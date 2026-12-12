package com.example.wellness_phone.monitor

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.wellness_phone.AppContainer
import com.example.wellness_phone.MainActivity
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.detection.ForegroundInterval
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Duration

// Issue #6 asks for one to two seconds, so the nudge (A7) sees a newly opened app quickly.
private const val POLL_INTERVAL_MS = 1_500L

// On a fresh install there is no stored event to resume from; the last hour gives the risk grid a little history.
private val FIRST_START_LOOKBACK: Duration = Duration.ofHours(1)

private const val CHANNEL_ID = "usage_monitor"
private const val NOTIFICATION_ID = 10

class UsageMonitorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val screenInteractive = MutableStateFlow(false)
    private val tracker = ForegroundTracker()
    private lateinit var container: AppContainer
    private lateinit var usageStats: UsageStatsManager

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            screenInteractive.value = intent.action == Intent.ACTION_SCREEN_ON
        }
    }

    override fun onCreate() {
        super.onCreate()
        container = appContainer
        usageStats = getSystemService(UsageStatsManager::class.java)
        screenInteractive.value = getSystemService(PowerManager::class.java).isInteractive
        registerScreenReceiver()
        scope.launch { pollWhileScreenIsOn() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundWithNotification()
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterReceiver(screenReceiver)
        scope.cancel()
        container.reportForegroundPackage(null)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private suspend fun pollWhileScreenIsOn() {
        while (true) {
            screenInteractive.first { it }
            while (screenInteractive.value) {
                poll()
                delay(POLL_INTERVAL_MS)
            }
            poll()
            closeOpenApp()
        }
    }

    private suspend fun poll() {
        val repository = container.usageRepository
        val now = container.clock.instant()
        val from = repository.nextPollStart() ?: now.minus(FIRST_START_LOOKBACK)
        val events = usageStats.readTrackedEvents(from, now)
        if (events.isNotEmpty()) repository.insertEvents(events.map { it.toEntity() })
        addToHourlyUsage(tracker.advance(events, now))
        container.reportForegroundPackage(tracker.openPackage)
    }

    private suspend fun closeOpenApp() {
        addToHourlyUsage(tracker.closeAt(container.clock.instant()))
        container.reportForegroundPackage(null)
    }

    // Every package is aggregated, not only tagged ones, so an app tagged later already has history (filter at read time).
    private suspend fun addToHourlyUsage(intervals: List<ForegroundInterval>) {
        for (bucket in splitIntoHourlyMinutes(intervals, container.clock.zone)) {
            container.usageRepository.addMinutes(bucket.date, bucket.hour, bucket.packageName, bucket.minutes)
        }
    }

    private fun registerScreenReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun startForegroundWithNotification() {
        createChannel()
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(getString(R.string.monitor_notification_title))
            .setContentText(getString(R.string.monitor_notification_text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID, getString(R.string.monitor_channel_name), NotificationManager.IMPORTANCE_LOW,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
