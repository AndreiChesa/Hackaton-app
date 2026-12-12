package com.example.wellness_phone

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.wellness_phone.viewmodel.MainTab

private const val EXTRA_TAB = "com.example.wellness_phone.extra.TAB"
private const val EXTRA_DISMISS_NOTIFICATION = "com.example.wellness_phone.extra.DISMISS_NOTIFICATION"
private const val EXTRA_FOCUS_TASK = "com.example.wellness_phone.extra.FOCUS_TASK"
private const val NO_NOTIFICATION = -1
private const val NO_TASK = -1L

/**
 * Every way into the app from outside it (notifications, the pause screen). The intent has the launcher's shape,
 * so an app already open is brought to the front as it is instead of getting a second copy; MainActivity is
 * singleTop, so when it is on top it receives the tab in onNewIntent.
 */
object AppLaunch {
    // One request code per distinct set of extras: PendingIntents that differ only in extras would replace each other.
    const val REQUEST_OPEN = 0
    const val REQUEST_OPEN_TASKS_FROM_HEADS_UP = 1

    fun intent(context: Context, tab: MainTab? = null, dismissNotification: Int? = null, focusTaskId: Long? = null): Intent {
        // No setPackage: the launcher's own intent has none, and the task is only reused when the two match.
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(context, MainActivity::class.java))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        tab?.let { intent.putExtra(EXTRA_TAB, it.name) }
        dismissNotification?.let { intent.putExtra(EXTRA_DISMISS_NOTIFICATION, it) }
        focusTaskId?.let { intent.putExtra(EXTRA_FOCUS_TASK, it) }
        return intent
    }

    fun pendingIntent(
        context: Context,
        requestCode: Int,
        tab: MainTab? = null,
        dismissNotification: Int? = null,
    ): PendingIntent = PendingIntent.getActivity(
        context,
        requestCode,
        intent(context, tab, dismissNotification),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun tabFrom(intent: Intent): MainTab? =
        launchTab(intent.getStringExtra(EXTRA_TAB), isRuleConfiguration(intent))

    fun notificationToDismiss(intent: Intent): Int? =
        intent.getIntExtra(EXTRA_DISMISS_NOTIFICATION, NO_NOTIFICATION).takeIf { it != NO_NOTIFICATION }

    /** The task the pause screen sent the user to, for Tasks to scroll to. */
    fun taskToFocus(intent: Intent): Long? =
        intent.getLongExtra(EXTRA_FOCUS_TASK, NO_TASK).takeIf { it != NO_TASK }

    // The "configure" entry of our Do Not Disturb rules in system settings; it carries the rule id.
    private fun isRuleConfiguration(intent: Intent): Boolean =
        intent.action == NotificationManager.ACTION_AUTOMATIC_ZEN_RULE ||
            intent.hasExtra(NotificationManager.EXTRA_AUTOMATIC_RULE_ID)
}

/** The tab to show for a launch: Profile for the Do Not Disturb rule settings, else the named tab, else none. */
fun launchTab(tabName: String?, isRuleConfiguration: Boolean): MainTab? {
    if (isRuleConfiguration) return MainTab.PROFILE
    return MainTab.entries.firstOrNull { it.name == tabName }
}
