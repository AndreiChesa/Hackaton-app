package com.example.wellness_phone.demo

import android.content.pm.PackageManager
import com.example.wellness_phone.ui.profile.demoControlsIntent
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DemoControlsLinkDebugTest {

    @Test
    fun theDebugBuildOpensTheDemoControlsPage() {
        val context = RuntimeEnvironment.getApplication()
        val intent = requireNotNull(demoControlsIntent(context))

        val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)

        assertEquals(DemoControlsActivity::class.java.name, resolved?.activityInfo?.name)
    }
}
