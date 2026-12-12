package com.example.wellness_phone.ui.onboarding

import com.example.wellness_phone.data.InstalledApp
import java.time.LocalTime

enum class OnboardingStep { WELCOME, APPS, INTERESTS, TASKS, EVENING, PERMISSIONS, FINISH }

// Notifications come before the finish step, so the monitor's ongoing notification is visible when it starts.
enum class PermissionKind { USAGE_ACCESS, NOTIFICATIONS, OVERLAY, DO_NOT_DISTURB, LOCATION, BATTERY }

// Side-loaded builds can have these two toggles greyed out until "Allow restricted settings" is on.
val RESTRICTABLE_PERMISSIONS = setOf(PermissionKind.USAGE_ACCESS, PermissionKind.OVERLAY)

enum class FinishProblem { NOT_SAVED, MONITOR_NOT_STARTED }

data class DraftTask(val title: String, val durationMinutes: Int)

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val installedApps: List<InstalledApp> = emptyList(),
    val appsLoaded: Boolean = false,
    val taggedPackages: Set<String> = emptySet(),
    val interests: List<String> = emptyList(),
    val tasks: List<DraftTask> = emptyList(),
    val bedtime: LocalTime? = null,
    val grantedPermissions: Set<PermissionKind> = emptySet(),
    val skippedPermissions: Set<PermissionKind> = emptySet(),
    val requestedPermissions: Set<PermissionKind> = emptySet(),
    val restrictedHelpShown: Set<PermissionKind> = emptySet(),
    val finishing: Boolean = false,
    val finishProblem: FinishProblem? = null,
) {
    // After the dialog was refused twice Android stops showing it (no rationale either); only settings can help then.
    fun notificationPromptBlocked(canShowRationale: Boolean): Boolean =
        PermissionKind.NOTIFICATIONS in requestedPermissions &&
            PermissionKind.NOTIFICATIONS !in grantedPermissions &&
            !canShowRationale

    // Continue on the permissions step waits for Allow or Not now on each of these.
    val unansweredPermissions: List<PermissionKind>
        get() = PermissionKind.entries.filter { it !in grantedPermissions && it !in skippedPermissions }

    val hasRequiredChoices: Boolean get() = taggedPackages.isNotEmpty() && interests.isNotEmpty() && bedtime != null

    val canContinue: Boolean
        get() = when (step) {
            OnboardingStep.APPS -> taggedPackages.isNotEmpty()
            OnboardingStep.INTERESTS -> interests.isNotEmpty()
            OnboardingStep.EVENING -> bedtime != null
            OnboardingStep.PERMISSIONS -> unansweredPermissions.isEmpty()
            else -> true
        }
}

data class StepProgress(val number: Int, val total: Int)

// Welcome is not counted: "Step 1 of 6" is the first step with a choice.
fun stepProgress(step: OnboardingStep): StepProgress? {
    if (step == OnboardingStep.WELCOME) return null
    return StepProgress(number = step.ordinal, total = OnboardingStep.entries.size - 1)
}
