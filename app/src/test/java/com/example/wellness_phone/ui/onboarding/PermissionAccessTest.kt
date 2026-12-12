package com.example.wellness_phone.ui.onboarding

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.provider.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class PermissionAccessTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val activity: Activity by lazy { Robolectric.buildActivity(Activity::class.java).setup().get() }

    @Before
    fun failOnScreensNoAppHandles() {
        shadowOf(app).checkActivities(true)
    }

    private fun settingsHandles(intent: Intent) {
        val info = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.android.settings"
                name = "SettingsScreen"
            }
        }
        shadowOf(app.packageManager).addResolveInfoForIntent(intent, info)
    }

    @Test
    fun usageAccessOpensTheAppsOwnPage() {
        val intent = settingsIntentFor(app, PermissionKind.USAGE_ACCESS)!!

        assertEquals(Settings.ACTION_USAGE_ACCESS_SETTINGS, intent.action)
        assertEquals("package:${app.packageName}", intent.dataString)
    }

    @Test
    fun theAppsOwnPageIsOpenedWhereThePhoneHasIt() {
        val ownPage = settingsIntentFor(app, PermissionKind.USAGE_ACCESS)!!
        settingsHandles(ownPage)

        openSettingsScreen(activity, ownPage)

        assertEquals(ownPage.dataString, shadowOf(activity).nextStartedActivity.dataString)
    }

    @Test
    fun withoutTheAppsOwnPageTheGeneralListOpens() {
        settingsHandles(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))

        openSettingsScreen(activity, settingsIntentFor(activity, PermissionKind.USAGE_ACCESS)!!)

        val opened = shadowOf(activity).nextStartedActivity
        assertEquals(Settings.ACTION_USAGE_ACCESS_SETTINGS, opened.action)
        assertNull(opened.data)
    }
}
