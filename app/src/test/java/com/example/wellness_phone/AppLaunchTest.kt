package com.example.wellness_phone

import android.app.NotificationManager
import android.content.Intent
import com.example.wellness_phone.viewmodel.MainTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class AppLaunchTest {
    private val app = RuntimeEnvironment.getApplication()

    @Test
    fun namedTabIsShown() {
        assertEquals(MainTab.TASKS, launchTab("TASKS", isRuleConfiguration = false))
    }

    @Test
    fun plainLaunchKeepsTheCurrentTab() {
        assertNull(launchTab(null, isRuleConfiguration = false))
        assertNull(launchTab("NOT_A_TAB", isRuleConfiguration = false))
    }

    @Test
    fun doNotDisturbRuleSettingsOpenProfile() {
        assertEquals(MainTab.PROFILE, launchTab(null, isRuleConfiguration = true))
    }

    @Test
    fun intentHasTheLauncherShapeAndCarriesTabAndNotification() {
        val intent = AppLaunch.intent(app, MainTab.TASKS, dismissNotification = NotificationIds.HEADS_UP)

        assertEquals(Intent.ACTION_MAIN, intent.action)
        assertEquals(setOf(Intent.CATEGORY_LAUNCHER), intent.categories)
        assertNull(intent.`package`)
        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertEquals(MainTab.TASKS, AppLaunch.tabFrom(intent))
        assertEquals(NotificationIds.HEADS_UP, AppLaunch.notificationToDismiss(intent))
    }

    @Test
    fun ruleConfigurationIntentOpensProfile() {
        val intent = Intent().putExtra(NotificationManager.EXTRA_AUTOMATIC_RULE_ID, "rule-1")

        assertEquals(MainTab.PROFILE, AppLaunch.tabFrom(intent))
        assertNull(AppLaunch.notificationToDismiss(intent))
    }

    @Test
    fun taskChosenOnThePauseScreenTravelsWithTheIntent() {
        val intent = AppLaunch.intent(app, MainTab.TASKS, focusTaskId = 42L)

        assertEquals(42L, AppLaunch.taskToFocus(intent))
        assertNull(AppLaunch.taskToFocus(AppLaunch.intent(app, MainTab.TASKS)))
    }
}
