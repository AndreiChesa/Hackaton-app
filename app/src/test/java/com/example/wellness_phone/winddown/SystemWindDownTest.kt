package com.example.wellness_phone.winddown

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.provider.Settings
import com.example.wellness_phone.NotificationIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class SystemWindDownTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val notSet = GrayscaleValues(enabled = null, mode = null)

    @Test
    fun aDaltonizerTheUserNeverSetIsReadAsNotSetAndPutBackAsNotSet() {
        val grayscale = SystemGrayscale(app)
        assertEquals(notSet, grayscale.read())
        grayscale.write(GRAYSCALE_ON)
        grayscale.write(notSet)
        assertNull(Settings.Secure.getString(app.contentResolver, "accessibility_display_daltonizer"))
        assertEquals(notSet, grayscale.read())
    }

    @Test
    fun savedValuesKeepWhatWasNotSet() {
        val memory = PrefsWindDownMemory(app.getSharedPreferences("test", Context.MODE_PRIVATE))
        memory.savedGrayscale = GrayscaleValues(enabled = 0, mode = null)
        assertEquals(GrayscaleValues(enabled = 0, mode = null), memory.savedGrayscale)
        memory.savedGrayscale = notSet
        assertEquals(notSet, memory.savedGrayscale)
        memory.savedGrayscale = null
        assertNull(memory.savedGrayscale)
    }

    @Test
    fun aRuleLeftOnOffersDoNotDisturbAccess() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        WindDownNotifier(app).show(StillOn.WIND_DOWN_RULE)
        val manager = app.getSystemService(NotificationManager::class.java)
        val notification = shadowOf(manager).getNotification(NotificationIds.WIND_DOWN)
        val action = notification.actions.single()
        assertEquals("Allow Do Not Disturb access", action.title)
        assertEquals(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, shadowOf(action.actionIntent).savedIntent.action)
    }

}
