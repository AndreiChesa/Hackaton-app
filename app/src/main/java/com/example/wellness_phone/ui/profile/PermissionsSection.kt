package com.example.wellness_phone.ui.profile

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.ui.components.StatusRow
import com.example.wellness_phone.ui.onboarding.PermissionKind
import com.example.wellness_phone.ui.onboarding.appDetailsIntent
import com.example.wellness_phone.ui.onboarding.appNotificationSettingsIntent
import com.example.wellness_phone.ui.onboarding.settingsIntentFor
import com.example.wellness_phone.ui.theme.ExtendedTheme
import com.example.wellness_phone.ui.theme.Spacing

private val INFO_ICON_SIZE = 18.dp

private data class PermissionText(@param:StringRes val title: Int, @param:StringRes val powers: Int)

private val PERMISSION_TEXTS = mapOf(
    PermissionKind.USAGE_ACCESS to PermissionText(R.string.permission_usage_title, R.string.profile_powers_usage),
    PermissionKind.OVERLAY to PermissionText(R.string.permission_overlay_title, R.string.profile_powers_overlay),
    PermissionKind.NOTIFICATIONS to PermissionText(R.string.permission_notifications_title, R.string.profile_powers_notifications),
    PermissionKind.DO_NOT_DISTURB to PermissionText(R.string.permission_dnd_title, R.string.profile_powers_dnd),
    PermissionKind.LOCATION to PermissionText(R.string.permission_location_title, R.string.profile_powers_location),
    PermissionKind.BATTERY to PermissionText(R.string.permission_battery_title, R.string.profile_powers_battery),
)

/** The settings screen where [kind] is changed; runtime permissions go to the app's own pages, as their dialogs may be blocked. */
fun profileSettingsIntent(context: Context, kind: PermissionKind, granted: Boolean): Intent = when {
    kind == PermissionKind.NOTIFICATIONS -> appNotificationSettingsIntent(context)
    kind == PermissionKind.LOCATION -> appDetailsIntent(context)
    // The request dialog only adds the app to the list, so once allowed the list itself is the place to change it.
    kind == PermissionKind.BATTERY && granted -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    else -> settingsIntentFor(context, kind) ?: appDetailsIntent(context)
}

// Opened from Profile: one row per permission, with its state and the place to change it.
@Composable
fun PermissionsScreen(granted: Set<PermissionKind>, onOpen: (PermissionKind) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    ProfileSubScreen(stringResource(R.string.profile_permissions_title), onBack, modifier) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            PERMISSION_TEXTS.forEach { (kind, text) ->
                PermissionRow(text, kind in granted) { onOpen(kind) }
            }
        }
    }
}

/** How many of the permissions on [PermissionsScreen] are allowed, for its row in Profile. */
fun allowedPermissionCount(granted: Set<PermissionKind>): Int = PERMISSION_TEXTS.keys.count { it in granted }

val PERMISSION_COUNT = PERMISSION_TEXTS.size

@Composable
private fun PermissionRow(text: PermissionText, granted: Boolean, onOpen: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(text.title)) },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(stringResource(text.powers))
                PermissionState(granted)
            }
        },
        trailingContent = {
            TextButton(onClick = onOpen) {
                Text(stringResource(if (granted) R.string.profile_permission_change else R.string.onboarding_permission_allow))
            }
        },
        colors = profileRowColors(),
        modifier = Modifier.padding(horizontal = ROW_OUTSET),
    )
}

// Icon and words carry the state; "not allowed" stays neutral, as in onboarding.
@Composable
private fun PermissionState(granted: Boolean) {
    StatusRow(
        icon = painterResource(if (granted) R.drawable.ic_check_circle else R.drawable.ic_circle_outline),
        text = stringResource(if (granted) R.string.onboarding_permission_granted else R.string.profile_permission_not_allowed),
        tint = if (granted) ExtendedTheme.colors.success else MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** Shown under the wind-down switches when this phone cannot turn the screen gray; offers the one fix. */
@Composable
fun GrayScreenNotice(onFix: () -> Unit) {
    Column(Modifier.padding(horizontal = PROFILE_INSET)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(INFO_ICON_SIZE))
            Text(stringResource(R.string.profile_gray_unavailable), style = MaterialTheme.typography.bodyMedium)
        }
        TextButton(onClick = onFix, modifier = Modifier.padding(start = INFO_ICON_SIZE)) {
            Text(stringResource(R.string.profile_gray_fix))
        }
    }
}
