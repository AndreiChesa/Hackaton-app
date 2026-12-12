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
private const val WRITE_SECURE_SETTINGS = "android.permission.WRITE_SECURE_SETTINGS"

/** System grayscale through color correction; needs WRITE_SECURE_SETTINGS, granted once over adb. */
class SystemGrayscale(private val context: Context) : GrayscaleSetting {
    private val resolver = context.contentResolver

    override fun canWrite() = context.checkSelfPermission(WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    override fun read() = GrayscaleValues(
        enabled = Settings.Secure.getString(resolver, DALTONIZER_ENABLED)?.toIntOrNull(),
        mode = Settings.Secure.getString(resolver, DALTONIZER_MODE)?.toIntOrNull(),
    )

    // A null value goes back as null, so a setting the user never had is not created.
    override fun write(values: GrayscaleValues): Boolean = try {
        Settings.Secure.putString(resolver, DALTONIZER_MODE, values.mode?.toString()) &&
            Settings.Secure.putString(resolver, DALTONIZER_ENABLED, values.enabled?.toString())
    } catch (e: SecurityException) {
        Log.w(TAG, "Grayscale not written", e)
        false
    }
}

private const val WIND_DOWN_RULE_KEY = "wind_down_rule_id"
private const val RISKY_RULE_KEY = "risky_rule_id"
private const val ACTIVE_RULE_KEY = "active_rule_state"

/**
 * Two app-owned Do Not Disturb rules, both with the grayscale device effect: the evening one silences
 * everything except calls and alarms, the risky-hour one lets every notification through.
 */
class SystemDndRules(private val context: Context, private val prefs: SharedPreferences) : DndRules {
    private val manager = context.getSystemService(NotificationManager::class.java)

    override fun hasAccess() = manager.isNotificationPolicyAccessGranted

    // Tried even without access: switching off must never be skipped, and the system says no by throwing.
    override fun activate(state: DisplayState): DisplayState = try {
        setRule(WIND_DOWN_RULE_KEY, on = state == DisplayState.WIND_DOWN) { windDownRule() }
        setRule(RISKY_RULE_KEY, on = state == DisplayState.RISKY_HOUR) { riskyHourRule() }
        prefs.edit { putString(ACTIVE_RULE_KEY, state.name) }
        state
    } catch (e: RuntimeException) {
        Log.w(TAG, "Do Not Disturb rule not switched", e)
        activeState()
    }

    private fun activeState(): DisplayState =
        prefs.getString(ACTIVE_RULE_KEY, null)?.let(DisplayState::valueOf) ?: DisplayState.NONE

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
private const val KEY_SAVED = "saved_grayscale"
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
        // Older versions saved both values without the marker.
        get() {
            if (!prefs.contains(KEY_SAVED) && !prefs.contains(KEY_SAVED_ENABLED)) return null
            return GrayscaleValues(prefs.intOrNull(KEY_SAVED_ENABLED), prefs.intOrNull(KEY_SAVED_MODE))
        }
        // Written synchronously: the user's values must be on disk before the system setting changes.
        set(value) {
            prefs.edit(commit = true) {
                remove(KEY_SAVED)
                remove(KEY_SAVED_ENABLED)
                remove(KEY_SAVED_MODE)
                if (value == null) return@edit
                putBoolean(KEY_SAVED, true)
                value.enabled?.let { putInt(KEY_SAVED_ENABLED, it) }
                value.mode?.let { putInt(KEY_SAVED_MODE, it) }
            }
        }
}

private fun SharedPreferences.intOrNull(key: String): Int? = if (contains(key)) getInt(key, 0) else null

private fun SharedPreferences.instantOrNull(key: String): Instant? =
    if (contains(key)) Instant.ofEpochMilli(getLong(key, 0)) else null

private fun SharedPreferences.Editor.putInstant(key: String, value: Instant?): SharedPreferences.Editor =
    if (value == null) remove(key) else putLong(key, value.toEpochMilli())

private const val CHANNEL_ID = "wind_down_status"
private const val OLD_CHANNEL_ID = "wind_down"

/**
 * Ongoing status while the screen is gray or the evening is quiet. Not an alert, so it is outside the 3-a-day budget.
 * Its channel has default importance without sound or vibration, so it sits with the alerting notifications,
 * shown open with its button, instead of folded into the silent ones.
 */
class WindDownNotifier(private val context: Context) : WindDownNotice {
    override fun show(content: NoticeContent?) {
        val notifications = NotificationManagerCompat.from(context)
        val text = content?.let { windDownNoticeText(context.resources, it) }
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
            .setOnlyAlertOnce(true)
            .addAction(0, text.action, actionFor(content))
            .build()
        notifications.notify(NotificationIds.WIND_DOWN, notification)
    }

    private fun actionFor(content: NoticeContent): PendingIntent = when (content) {
        is NoticeFacts -> endNow()
        is StillOn -> openFix(content)
    }

    private fun endNow() = PendingIntent.getBroadcast(
        context, 0, Intent(context, WindDownEndReceiver::class.java), PendingIntent.FLAG_IMMUTABLE,
    )

    private fun openFix(stillOn: StillOn) = PendingIntent.getActivity(
        context, 0, stillOnFixIntent(stillOn).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE,
    )

    // The old low-importance channel is removed: a channel's importance cannot change once it exists.
    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, context.getString(R.string.wind_down_channel_name), NotificationManager.IMPORTANCE_DEFAULT,
        )
        channel.description = context.getString(R.string.wind_down_channel_description)
        channel.setSound(null, null)
        channel.enableVibration(false)
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel(OLD_CHANNEL_ID)
        manager.createNotificationChannel(channel)
    }
}

// The notice goes at once, so one tap ends it; the controller posts it again only if something is still on.
class WindDownEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationManagerCompat.from(context).cancel(NotificationIds.WIND_DOWN)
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
