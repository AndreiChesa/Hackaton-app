package com.example.wellness_phone.ui.onboarding

import androidx.lifecycle.SavedStateHandle
import java.time.LocalTime

// The choices survive Android stopping the app while the user is in system Settings.
// The installed apps are not kept: they are read again when the apps step shows.
private const val KEY_STEP = "onboarding_step"
private const val KEY_TAGGED = "onboarding_tagged"
private const val KEY_INTERESTS = "onboarding_interests"
private const val KEY_TASK_TITLES = "onboarding_task_titles"
private const val KEY_TASK_MINUTES = "onboarding_task_minutes"
private const val KEY_BEDTIME = "onboarding_bedtime"
private const val KEY_REQUESTED = "onboarding_requested"
private const val KEY_SKIPPED = "onboarding_skipped"
private const val KEY_RESTRICTED_HELP = "onboarding_restricted_help"

fun saveDraft(state: OnboardingUiState, handle: SavedStateHandle) {
    handle[KEY_STEP] = state.step.name
    handle[KEY_TAGGED] = ArrayList(state.taggedPackages)
    handle[KEY_INTERESTS] = ArrayList(state.interests)
    handle[KEY_TASK_TITLES] = ArrayList(state.tasks.map { it.title })
    handle[KEY_TASK_MINUTES] = state.tasks.map { it.durationMinutes }.toIntArray()
    handle[KEY_BEDTIME] = state.bedtime?.toString()
    handle[KEY_REQUESTED] = names(state.requestedPermissions)
    handle[KEY_SKIPPED] = names(state.skippedPermissions)
    handle[KEY_RESTRICTED_HELP] = names(state.restrictedHelpShown)
}

fun restoreDraft(handle: SavedStateHandle): OnboardingUiState {
    val titles = handle.get<ArrayList<String>>(KEY_TASK_TITLES).orEmpty()
    val minutes = handle.get<IntArray>(KEY_TASK_MINUTES) ?: IntArray(0)
    return OnboardingUiState(
        step = handle.get<String>(KEY_STEP)?.let(OnboardingStep::valueOf) ?: OnboardingStep.WELCOME,
        taggedPackages = handle.get<ArrayList<String>>(KEY_TAGGED).orEmpty().toSet(),
        interests = handle.get<ArrayList<String>>(KEY_INTERESTS).orEmpty(),
        tasks = titles.zip(minutes.toList(), ::DraftTask),
        bedtime = handle.get<String>(KEY_BEDTIME)?.let(LocalTime::parse),
        requestedPermissions = permissions(handle, KEY_REQUESTED),
        skippedPermissions = permissions(handle, KEY_SKIPPED),
        restrictedHelpShown = permissions(handle, KEY_RESTRICTED_HELP),
    )
}

private fun names(kinds: Set<PermissionKind>): ArrayList<String> = ArrayList(kinds.map { it.name })

private fun permissions(handle: SavedStateHandle, key: String): Set<PermissionKind> =
    handle.get<ArrayList<String>>(key).orEmpty().map(PermissionKind::valueOf).toSet()
