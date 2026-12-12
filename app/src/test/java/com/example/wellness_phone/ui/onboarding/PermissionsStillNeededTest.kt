package com.example.wellness_phone.ui.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class PermissionsStillNeededTest {

    private val resources = RuntimeEnvironment.getApplication().resources

    @Test
    fun namesEachPermissionStillWaitingForAnAnswer() {
        val state = OnboardingUiState(
            grantedPermissions = setOf(PermissionKind.USAGE_ACCESS, PermissionKind.OVERLAY, PermissionKind.BATTERY),
            skippedPermissions = setOf(PermissionKind.NOTIFICATIONS, PermissionKind.DO_NOT_DISTURB),
        )

        assertEquals(
            "Choose Allow or Not now for: Location while using the app",
            permissionsStillNeededText(resources, state.unansweredPermissions),
        )
    }

    @Test
    fun listsSeveralInScreenOrder() {
        val state = OnboardingUiState(grantedPermissions = setOf(PermissionKind.USAGE_ACCESS, PermissionKind.NOTIFICATIONS))

        assertEquals(
            "Choose Allow or Not now for: Display over other apps, Do Not Disturb access, " +
                "Location while using the app, No battery optimization",
            permissionsStillNeededText(resources, state.unansweredPermissions),
        )
    }

    @Test
    fun nothingToSayOnceEveryPermissionIsAnswered() {
        val state = OnboardingUiState(
            grantedPermissions = PermissionKind.entries.toSet() - PermissionKind.LOCATION,
            skippedPermissions = setOf(PermissionKind.LOCATION),
        )

        assertNull(permissionsStillNeededText(resources, state.unansweredPermissions))
    }
}
