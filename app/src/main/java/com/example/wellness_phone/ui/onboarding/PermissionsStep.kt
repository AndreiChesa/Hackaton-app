package com.example.wellness_phone.ui.onboarding

import android.Manifest
import android.app.Activity
import android.content.res.Resources
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.wellness_phone.R
import com.example.wellness_phone.ui.components.Hairline
import com.example.wellness_phone.ui.theme.ExtendedTheme
import com.example.wellness_phone.ui.theme.Spacing

private val STATUS_ICON_SIZE = 18.dp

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

/** "Choose Allow or Not now for: Location", so a disabled Continue says why; null once all are answered. */
fun permissionsStillNeededText(resources: Resources, unanswered: List<PermissionKind>): String? {
    if (unanswered.isEmpty()) return null
    val names = unanswered.joinToString(", ") { resources.getString(PERMISSION_TEXTS.getValue(it).title) }
    return resources.getString(R.string.onboarding_permissions_still_needed, names)
}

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
            Hairline()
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
    // A plain row under a hairline: name, one line of why, the state, and the actions only while it is needed.
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(stringResource(text.title), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(text.why), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PermissionStatus(granted)
        if (!granted) PermissionButtons(kind in state.skippedPermissions, onAllow, onSkip)
        if (!granted && kind in RESTRICTABLE_PERMISSIONS) {
            RestrictedHelp(kind in state.restrictedHelpShown, onCannotEnable)
        }
    }
}

// Icon and words carry the state; "not allowed yet" stays neutral, never red.
@Composable
private fun PermissionStatus(granted: Boolean) {
    val tone = if (granted) ExtendedTheme.colors.success else MaterialTheme.colorScheme.onSurfaceVariant
    val icon = if (granted) R.drawable.ic_check_circle else R.drawable.ic_circle_outline
    val label = if (granted) R.string.onboarding_permission_granted else R.string.onboarding_permission_not_granted
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), contentDescription = null, tint = tone, modifier = Modifier.size(STATUS_ICON_SIZE))
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, color = tone)
    }
}

@Composable
private fun PermissionButtons(skipped: Boolean, onAllow: () -> Unit, onSkip: () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), itemVerticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = onAllow) { Text(stringResource(R.string.onboarding_permission_allow)) }
        if (skipped) {
            Text(stringResource(R.string.onboarding_permission_skipped), style = MaterialTheme.typography.bodyMedium)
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
