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
import com.example.wellness_phone.nudge.NudgeLauncher
import com.example.wellness_phone.headsup.HeadsUpScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant

// Issue #6 asks for one to two seconds, so the nudge (A7) sees a newly opened app quickly.
private const val POLL_INTERVAL_MS = 1_500L

private const val CHANNEL_ID = "usage_monitor"
private const val NOTIFICATION_ID = 10

class UsageMonitorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val screenInteractive = MutableStateFlow(false)
    private lateinit var container: AppContainer
    private lateinit var recorder: UsageRecorder
    private lateinit var headsUp: HeadsUpScheduler

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            screenInteractive.value = intent.action == Intent.ACTION_SCREEN_ON
        }
    }

    override fun onCreate() {
        super.onCreate()
        container = appContainer
        val usageStats = getSystemService(UsageStatsManager::class.java)
        recorder = UsageRecorder(container.usageRepository, container.clock.zone, usageStats::readTrackedEvents)
        headsUp = HeadsUpScheduler(
            this, container.usageRepository, container.notificationBudget, container.clock,
            settings = container.headsUpSettings,
        )
        screenInteractive.value = getSystemService(PowerManager::class.java).isInteractive
        registerScreenReceiver()
        scope.launch { pollWhileScreenIsOn() }
        scope.launch { headsUp.runWhile { true } }
        scope.launch { container.windDown.runWhile { true } }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundWithNotification()
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterReceiver(screenReceiver)
        scope.cancel()
        container.windDown.restore()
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

    // On an empty database the first poll backfills the last 7 days; it runs on the scope's background dispatcher.
    private suspend fun poll() {
        val now = container.clock.instant()
        if (isTimeTravelling()) return
        recorder.catchUpTo(now)
        container.reportForegroundPackage(recorder.openPackage)
        showNudgeIfRisky(recorder.openPackage, now)
        recorder.deleteOldEventsOncePerDay(now)
    }

    private suspend fun showNudgeIfRisky(foregroundPackage: String?, now: Instant) {
        val nudge = container.nudgeDetector.check(foregroundPackage, now) ?: return
        NudgeLauncher.show(this, nudge)
    }

    // Demo time travel pauses live tracking; the first poll back on real time catches up from the last stored event.
    private fun isTimeTravelling(): Boolean = container.demoMode.isTimeTravelling.value

    private suspend fun closeOpenApp() {
        if (isTimeTravelling()) return
        recorder.closeOpenAppAt(container.clock.instant())
        container.reportForegroundPackage(null)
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
