package com.example.wellness_phone.spike

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

private const val HEARTBEAT_INTERVAL_MS = 30_000L
private const val LAUNCH_DELAY_MS = 10_000L
private const val PROBE_WINDOW_MS = 5_000L
private const val CHANNEL_SERVICE = "a0spike_service"
private const val CHANNEL_FULL_SCREEN = "a0spike_full_screen"
private const val NOTIFICATION_SERVICE_ID = 1
private const val NOTIFICATION_FULL_SCREEN_ID = 2

class SpikeService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var heartbeatCount = 0
    private var probeWindow: View? = null

    private val heartbeat = object : Runnable {
        override fun run() {
            heartbeatCount++
            val powerManager = getSystemService(PowerManager::class.java)
            SpikeLog.record(
                this@SpikeService,
                "HB",
                "seq=$heartbeatCount pid=${Process.myPid()} at=${System.currentTimeMillis()} elapsed=${SystemClock.elapsedRealtime()} " +
                    "interactive=${powerManager.isInteractive}",
            )
            handler.postDelayed(this, HEARTBEAT_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        runningPid = Process.myPid()
        SpikeLog.record(this, "CREATE", "pid=${Process.myPid()}")
        handler.post(heartbeat)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundWithNotification()
        when (intent?.action) {
            ACTION_LAUNCH_OVERLAY -> handler.postDelayed(::launchOverlayActivity, LAUNCH_DELAY_MS)
            ACTION_LAUNCH_OVERLAY_WITH_WINDOW -> handler.postDelayed(::launchWithOverlayWindow, LAUNCH_DELAY_MS)
            ACTION_FULL_SCREEN_NOTIFICATION -> handler.postDelayed(::postFullScreenNotification, LAUNCH_DELAY_MS)
        }
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        SpikeLog.record(this, "TASK_REMOVED")
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        runningPid = 0
        removeProbeWindow()
        SpikeLog.record(this, "DESTROY", "pid=${Process.myPid()}")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundWithNotification() {
        createChannel(CHANNEL_SERVICE, "A0 spike service", NotificationManager.IMPORTANCE_LOW)
        val notification = NotificationCompat.Builder(this, CHANNEL_SERVICE)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("A0 spike service running")
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_SERVICE_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_SERVICE_ID, notification)
        }
    }

    private fun launchOverlayActivity() {
        val intent = Intent(this, SpikeOverlayActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        SpikeLog.record(this, "OVERLAY_START_CALLED")
        try {
            startActivity(intent)
        } catch (e: Exception) {
            SpikeLog.record(this, "OVERLAY_START_FAILED", "${e.javaClass.simpleName}: ${e.message}")
        }
    }

    // Variant: a small TYPE_APPLICATION_OVERLAY window first, then the activity start (Android 15+ rules).
    private fun launchWithOverlayWindow() {
        val windowManager = getSystemService(WindowManager::class.java)
        try {
            val view = TextView(this).apply {
                text = "A0 probe"
                setBackgroundColor(Color.RED)
                setTextColor(Color.WHITE)
            }
            val params = WindowManager.LayoutParams(
                300, 150,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT,
            )
            windowManager.addView(view, params)
            probeWindow = view
            SpikeLog.record(this, "OVERLAY_WINDOW_ADDED")
        } catch (e: Exception) {
            SpikeLog.record(this, "OVERLAY_WINDOW_FAILED", "${e.javaClass.simpleName}: ${e.message}")
        }
        launchOverlayActivity()
        handler.postDelayed(::removeProbeWindow, PROBE_WINDOW_MS)
    }

    private fun removeProbeWindow() {
        val view = probeWindow ?: return
        probeWindow = null
        try {
            getSystemService(WindowManager::class.java).removeView(view)
        } catch (_: Exception) {
        }
    }

    private fun postFullScreenNotification() {
        createChannel(CHANNEL_FULL_SCREEN, "A0 spike full screen", NotificationManager.IMPORTANCE_HIGH)
        val intent = Intent(this, SpikeOverlayActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, CHANNEL_FULL_SCREEN)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("A0 spike full-screen notification")
            .setCategory(Notification.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setFullScreenIntent(pendingIntent, true)
            .setAutoCancel(true)
            .build()
        SpikeLog.record(this, "FULL_SCREEN_NOTIFICATION_POSTED")
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_FULL_SCREEN_ID, notification)
    }

    private fun createChannel(id: String, name: String, importance: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(id, name, importance))
    }

    companion object {
        // Process-local: 0 when no service instance is alive in this process, so a killed process reads as not running.
        @Volatile
        var runningPid = 0

        const val ACTION_START = "a0spike.START"
        const val ACTION_LAUNCH_OVERLAY_WITH_WINDOW = "a0spike.LAUNCH_OVERLAY_WITH_WINDOW"
        const val ACTION_LAUNCH_OVERLAY = "a0spike.LAUNCH_OVERLAY"
        const val ACTION_FULL_SCREEN_NOTIFICATION = "a0spike.FULL_SCREEN_NOTIFICATION"

        fun start(context: Context, action: String) {
            val intent = Intent(context, SpikeService::class.java).setAction(action)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, SpikeService::class.java))
        }
    }
}
