package com.example.wellness_phone.winddown

import android.Manifest
import android.app.AutomaticZenRule
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.provider.Settings
import android.service.notification.Condition
import android.service.notification.ZenDeviceEffects
import android.service.notification.ZenPolicy
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import com.example.wellness_phone.AppLaunch
import com.example.wellness_phone.MainActivity
import com.example.wellness_phone.NotificationIds
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import kotlinx.coroutines.launch
import java.time.Instant

private const val TAG = "WindDown"
private const val DALTONIZER_ENABLED = "accessibility_display_daltonizer_enabled"
private const val DALTONIZER_MODE = "accessibility_display_daltonizer"
// The system default mode (deuteranomaly), used when the user never picked one.
private const val DALTONIZER_DEFAULT_MODE = 12
private const val WRITE_SECURE_SETTINGS = "android.permission.WRITE_SECURE_SETTINGS"

/** System grayscale through color correction; needs WRITE_SECURE_SETTINGS, granted once over adb. */
class SystemGrayscale(private val context: Context) : GrayscaleSetting {
    private val resolver = context.contentResolver

    override fun canWrite() = context.checkSelfPermission(WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    override fun read() = GrayscaleValues(
        enabled = Settings.Secure.getInt(resolver, DALTONIZER_ENABLED, 0),
        mode = Settings.Secure.getInt(resolver, DALTONIZER_MODE, DALTONIZER_DEFAULT_MODE),
    )

    override fun write(values: GrayscaleValues) {
        try {
            Settings.Secure.putInt(resolver, DALTONIZER_MODE, values.mode)
            Settings.Secure.putInt(resolver, DALTONIZER_ENABLED, values.enabled)
        } catch (e: SecurityException) {
            Log.w(TAG, "Grayscale not written", e)
        }
    }
}

private const val WIND_DOWN_RULE_KEY = "wind_down_rule_id"
private const val RISKY_RULE_KEY = "risky_rule_id"

/**
 * Two app-owned Do Not Disturb rules, both with the grayscale device effect: the evening one silences
 * everything except calls and alarms, the risky-hour one lets every notification through.
 */
class SystemDndRules(private val context: Context, private val prefs: SharedPreferences) : DndRules {
    private val manager = context.getSystemService(NotificationManager::class.java)

    override fun hasAccess() = manager.isNotificationPolicyAccessGranted

    override fun activate(state: DisplayState): AppliedEffects {
        if (!hasAccess()) return AppliedEffects.NOTHING
        return try {
            setRule(WIND_DOWN_RULE_KEY, on = state == DisplayState.WIND_DOWN) { windDownRule() }
            setRule(RISKY_RULE_KEY, on = state == DisplayState.RISKY_HOUR) { riskyHourRule() }
            ruleEffects(state)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Do Not Disturb rule not applied", e)
            AppliedEffects.NOTHING
        }
    }

    // Both rules carry the grayscale device effect; only the evening one quiets notifications.
    private fun ruleEffects(state: DisplayState) = when (state) {
        DisplayState.NONE -> AppliedEffects.NOTHING
        DisplayState.WIND_DOWN -> AppliedEffects(gray = true, quiet = true)
        DisplayState.RISKY_HOUR -> AppliedEffects(gray = true, quiet = false)
    }

    private fun setRule(key: String, on: Boolean, build: () -> AutomaticZenRule) {
        val savedId = prefs.getString(key, null)?.takeIf { manager.getAutomaticZenRule(it) != null }
        if (savedId == null && !on) return
        val id = savedId ?: manager.addAutomaticZenRule(build()).also { prefs.edit { putString(key, it) } }
        val rule = manager.getAutomaticZenRule(id)
        val state = if (on) Condition.STATE_TRUE else Condition.STATE_FALSE
        manager.setAutomaticZenRuleState(id, Condition(rule.conditionId, rule.name, state))
    }

    private fun windDownRule() = baseRule(context.getString(R.string.wind_down_rule_name), "foreground://wind-down")
        .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        .setZenPolicy(
            ZenPolicy.Builder()
                .allowCalls(ZenPolicy.PEOPLE_TYPE_ANYONE)
                .allowRepeatCallers(true)
                .allowAlarms(true)
                .allowMessages(ZenPolicy.PEOPLE_TYPE_NONE)
                .allowConversations(ZenPolicy.CONVERSATION_SENDERS_NONE)
                .build(),
        )
        .build()

    private fun riskyHourRule() = baseRule(context.getString(R.string.usual_hours_rule_name), "foreground://risky-hour")
        .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        .build()

    private fun baseRule(name: String, conditionId: String) = AutomaticZenRule.Builder(name, conditionId.toUri())
        .setConfigurationActivity(ComponentName(context, MainActivity::class.java))
        .setDeviceEffects(ZenDeviceEffects.Builder().setShouldDisplayGrayscale(true).build())
}

private const val KEY_NIGHT_ENDED = "night_ended_for"
private const val KEY_WINDOW_ENDED = "window_ended_at"
private const val KEY_FORCED = "forced_on"
private const val KEY_SAVED_ENABLED = "saved_grayscale_enabled"
private const val KEY_SAVED_MODE = "saved_grayscale_mode"

class PrefsWindDownMemory(private val prefs: SharedPreferences) : WindDownMemory {
    override var marks: EndMarks
        get() = EndMarks(
            nightEndedFor = prefs.instantOrNull(KEY_NIGHT_ENDED),
            windowEndedAt = prefs.instantOrNull(KEY_WINDOW_ENDED),
            forcedOn = prefs.getBoolean(KEY_FORCED, false),
        )
        set(value) {
            prefs.edit {
                putInstant(KEY_NIGHT_ENDED, value.nightEndedFor)
                putInstant(KEY_WINDOW_ENDED, value.windowEndedAt)
                putBoolean(KEY_FORCED, value.forcedOn)
            }
        }

    override var savedGrayscale: GrayscaleValues?
        get() {
            if (!prefs.contains(KEY_SAVED_ENABLED)) return null
            return GrayscaleValues(prefs.getInt(KEY_SAVED_ENABLED, 0), prefs.getInt(KEY_SAVED_MODE, 0))
        }
        // Written synchronously: the user's values must be on disk before the system setting changes.
        set(value) {
            prefs.edit(commit = true) {
                if (value == null) {
                    remove(KEY_SAVED_ENABLED)
                    remove(KEY_SAVED_MODE)
                } else {
                    putInt(KEY_SAVED_ENABLED, value.enabled)
                    putInt(KEY_SAVED_MODE, value.mode)
                }
            }
        }
}

private fun SharedPreferences.instantOrNull(key: String): Instant? =
    if (contains(key)) Instant.ofEpochMilli(getLong(key, 0)) else null

private fun SharedPreferences.Editor.putInstant(key: String, value: Instant?): SharedPreferences.Editor =
    if (value == null) remove(key) else putLong(key, value.toEpochMilli())

private const val CHANNEL_ID = "wind_down"

/** Ongoing, silent status while the screen is gray. Not an alert, so it is outside the 3-a-day budget. */
class WindDownNotifier(private val context: Context) : WindDownNotice {
    override fun show(facts: NoticeFacts?) {
        val notifications = NotificationManagerCompat.from(context)
        val text = facts?.let { windDownNoticeText(context.resources, it) }
        if (text == null) {
            notifications.cancel(NotificationIds.WIND_DOWN)
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        createChannel()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(text.title)
            .setContentText(text.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text.body))
            .setContentIntent(AppLaunch.pendingIntent(context, AppLaunch.REQUEST_OPEN))
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, text.action, endNow())
            .build()
        notifications.notify(NotificationIds.WIND_DOWN, notification)
    }

    private fun endNow() = PendingIntent.getBroadcast(
        context, 0, Intent(context, WindDownEndReceiver::class.java), PendingIntent.FLAG_IMMUTABLE,
    )

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, context.getString(R.string.wind_down_channel_name), NotificationManager.IMPORTANCE_LOW,
        )
        channel.description = context.getString(R.string.wind_down_channel_description)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}

class WindDownEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val container = context.appContainer
        container.appScope.launch {
            try {
                container.windDown.endNow()
            } finally {
                pending.finish()
            }
        }
    }
}
