package com.example.wellness_phone.ui.onboarding

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.wellness_phone.R

private data class PermissionText(@param:StringRes val title: Int, @param:StringRes val why: Int)

private val PERMISSION_TEXTS = mapOf(
    PermissionKind.USAGE_ACCESS to PermissionText(R.string.permission_usage_title, R.string.permission_usage_why),
    PermissionKind.NOTIFICATIONS to
        PermissionText(R.string.permission_notifications_title, R.string.permission_notifications_why),
    PermissionKind.OVERLAY to PermissionText(R.string.permission_overlay_title, R.string.permission_overlay_why),
    PermissionKind.DO_NOT_DISTURB to PermissionText(R.string.permission_dnd_title, R.string.permission_dnd_why),
    PermissionKind.LOCATION to PermissionText(R.string.permission_location_title, R.string.permission_location_why),
    PermissionKind.BATTERY to PermissionText(R.string.permission_battery_title, R.string.permission_battery_why),
)

@Composable
fun PermissionsStep(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    val context = LocalContext.current
    val activity = context as Activity
    val refresh = { viewModel.onPermissionsRead(grantedPermissions(context)) }
    // Coming back from a settings screen is the only signal that a special permission changed.
    LifecycleResumeEffect(Unit) {
        refresh()
        onPauseOrDispose { }
    }
    val notificationLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh() }
    val locationLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refresh() }
    val requestNotifications = {
        val canShowRationale = activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        if (viewModel.state.value.notificationPromptBlocked(canShowRationale)) {
            openSettingsScreen(context, appNotificationSettingsIntent(context))
        } else {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val request = { kind: PermissionKind ->
        when (kind) {
            PermissionKind.NOTIFICATIONS -> requestNotifications()
            PermissionKind.LOCATION -> locationLauncher.launch(LOCATION_PERMISSIONS)
            else -> settingsIntentFor(context, kind)?.let { openSettingsScreen(context, it) }
        }
        viewModel.onPermissionRequested(kind)
    }
    StepColumn(stringResource(R.string.onboarding_permissions_title), stringResource(R.string.onboarding_permissions_text)) {
        PermissionKind.entries.forEach { kind ->
            PermissionRow(
                kind = kind,
                state = state,
                onAllow = { request(kind) },
                onSkip = { viewModel.skipPermission(kind) },
                onCannotEnable = { viewModel.showRestrictedHelp(kind) },
            )
        }
    }
}

@Composable
private fun PermissionRow(
    kind: PermissionKind,
    state: OnboardingUiState,
    onAllow: () -> Unit,
    onSkip: () -> Unit,
    onCannotEnable: () -> Unit,
) {
    val text = PERMISSION_TEXTS.getValue(kind)
    val granted = kind in state.grantedPermissions
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(ITEM_SPACING), verticalArrangement = Arrangement.spacedBy(ITEM_SPACING)) {
            Text(stringResource(text.title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(text.why), style = MaterialTheme.typography.bodyMedium)
            if (granted) {
                Text(stringResource(R.string.onboarding_permission_granted), style = MaterialTheme.typography.labelLarge)
            } else {
                PermissionButtons(kind in state.skippedPermissions, onAllow, onSkip)
            }
            if (!granted && kind in RESTRICTABLE_PERMISSIONS) {
                RestrictedHelp(kind in state.restrictedHelpShown, onCannotEnable)
            }
        }
    }
}

@Composable
private fun PermissionButtons(skipped: Boolean, onAllow: () -> Unit, onSkip: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(ITEM_SPACING)) {
        OutlinedButton(onClick = onAllow) { Text(stringResource(R.string.onboarding_permission_allow)) }
        if (skipped) {
            Text(stringResource(R.string.onboarding_permission_skipped), style = MaterialTheme.typography.labelLarge)
        } else {
            TextButton(onClick = onSkip) { Text(stringResource(R.string.onboarding_not_now)) }
        }
    }
}

@Composable
private fun RestrictedHelp(shown: Boolean, onCannotEnable: () -> Unit) {
    if (!shown) {
        TextButton(onClick = onCannotEnable) { Text(stringResource(R.string.onboarding_permission_cannot_enable)) }
        return
    }
    val context = LocalContext.current
    val activity = context as Activity
    Text(stringResource(R.string.restricted_help_text), style = MaterialTheme.typography.bodyMedium)
    OutlinedButton(onClick = { openSettingsScreen(context, appDetailsIntent(context)) }) {
        Text(stringResource(R.string.restricted_help_button))
    }
}
