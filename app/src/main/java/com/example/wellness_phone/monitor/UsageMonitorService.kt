package com.example.wellness_phone.monitor

import android.app.NotificationChannel
import android.app.NotificationManager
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
import com.example.wellness_phone.AppLaunch
import com.example.wellness_phone.NotificationIds
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.nudge.NudgeLauncher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Issue #6 asks for one to two seconds, so the nudge (A7) sees a newly opened app quickly.
private const val POLL_INTERVAL_MS = 1_500L

private const val CHANNEL_ID = "usage_monitor"
private const val TAG = "UsageMonitor"

class UsageMonitorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default + loggingExceptionHandler(TAG))
    private val screenInteractive = MutableStateFlow(false)
    private lateinit var container: AppContainer
    private lateinit var poller: MonitorPoller

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            screenInteractive.value = intent.action == Intent.ACTION_SCREEN_ON
        }
    }

    override fun onCreate() {
        super.onCreate()
        container = appContainer
        poller = createPoller()
        screenInteractive.value = getSystemService(PowerManager::class.java).isInteractive
        registerScreenReceiver()
        scope.launch { pollWhileScreenIsOn() }
        scope.launch { container.headsUp.runWhile { true } }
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

    // On an empty database the first poll backfills the last 7 days; it runs on the scope's background dispatcher.
    private suspend fun pollWhileScreenIsOn() {
        val onFailure = logLoopFailure(TAG)
        while (true) {
            screenInteractive.first { it }
            while (screenInteractive.value) {
                runLoopStep(onFailure) { poller.poll() }
                delay(POLL_INTERVAL_MS)
            }
            runLoopStep(onFailure) { poller.poll() }
            runLoopStep(onFailure) { poller.screenOff() }
        }
    }

    private fun createPoller(): MonitorPoller {
        val usageStats = getSystemService(UsageStatsManager::class.java)
        return MonitorPoller(
            recorder = UsageRecorder(container.usageRepository, { container.clock.zone }, usageStats::readTrackedEvents),
            timeTravelForeground = TimeTravelForeground(usageStats::readTrackedEvents),
            nudgeDetector = container.nudgeDetector,
            clock = container.movableClock,
            isTimeTravelling = { container.demoMode.isTimeTravelling.value },
            reportForegroundPackage = container::reportForegroundPackage,
            showNudge = { NudgeLauncher.show(this, it) },
        )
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
        val openApp = AppLaunch.pendingIntent(this, AppLaunch.REQUEST_OPEN)
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.monitor_notification_title))
            .setContentText(getString(R.string.monitor_notification_text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NotificationIds.MONITOR, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NotificationIds.MONITOR, notification)
        }
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, getString(R.string.monitor_channel_name), NotificationManager.IMPORTANCE_LOW,
        )
        channel.description = getString(R.string.monitor_channel_description)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
