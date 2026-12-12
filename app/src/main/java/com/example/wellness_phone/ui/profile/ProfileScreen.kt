package com.example.wellness_phone.ui.profile

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.example.wellness_phone.R
import com.example.wellness_phone.data.SettingsEntity
import com.example.wellness_phone.detection.CLOCK_TIME_FORMAT
import com.example.wellness_phone.detection.RiskGrid
import com.example.wellness_phone.detection.RiskyWindow
import com.example.wellness_phone.detection.topRiskyWindows
import com.example.wellness_phone.ui.components.Hairline
import com.example.wellness_phone.ui.components.StatusRow
import com.example.wellness_phone.ui.onboarding.PermissionKind
import com.example.wellness_phone.ui.theme.ExtendedTheme
import com.example.wellness_phone.ui.theme.Spacing
import com.example.wellness_phone.ui.theme.WellnessphoneTheme
import com.example.wellness_phone.winddown.StillOn
import com.example.wellness_phone.winddown.stillOnAction
import com.example.wellness_phone.winddown.stillOnBody
import java.time.DayOfWeek
import java.time.LocalTime

private val PAUSE_FEATURES = listOf(Feature.PAUSE_SCREEN, Feature.HEADS_UP)
private const val APPS_NAMED_IN_SUMMARY = 2

enum class ProfilePage { WEEKLY_REVIEW, INTERESTS, CHOSEN_APPS, BEDTIME, PERMISSIONS, ABOUT }

data class ProfileState(
    val settings: SettingsEntity,
    val grid: RiskGrid,
    val windows: List<RiskyWindow>,
    val windDownTime: LocalTime,
    val weeklyCheckInDone: Boolean,
    val chosenApps: List<String>,
    val grantedPermissions: Set<PermissionKind>,
    val windDownReach: WindDownReach,
    val stillOn: StillOn?,
    val versionName: String,
)

class ProfileActions(
    val onSwitch: (Feature, Boolean) -> Unit,
    val onOpen: (ProfilePage) -> Unit,
    val onOpenPermission: (PermissionKind) -> Unit,
    val onFixStillOn: (StillOn) -> Unit,
    val onDeleteAll: () -> Unit,
)

// Stateless: ProfileRoute loads and saves it, and opens its sub-screens.
// The order tells the app's story: the learned hours, the evening wind-down, the pause; then the rest.
// Each section is a heading, at most one short sentence and its rows; hairlines and space set them apart.
@Composable
fun ProfileScreen(
    state: ProfileState,
    actions: ProfileActions,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
) {
    Column(
        modifier.verticalScroll(scrollState).padding(vertical = Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(
            stringResource(R.string.tab_profile),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = PROFILE_INSET).semantics { heading() },
        )
        ProfileSection(stringResource(R.string.profile_grid_title)) {
            RiskHeatGrid(state.grid, state.windows, Modifier.padding(horizontal = PROFILE_INSET, vertical = Spacing.s))
        }
        SectionDivider()
        WindDownSection(state, actions)
        SectionDivider()
        ProfileSection(stringResource(R.string.profile_pause_title), stringResource(R.string.profile_pause_why)) {
            FeatureSwitches(state.settings, PAUSE_FEATURES, actions.onSwitch)
        }
        SectionDivider()
        SetupSection(state, actions)
        SectionDivider()
        ProfileSection(stringResource(R.string.profile_review_title)) {
            WeeklyReviewRow(state.weeklyCheckInDone) { actions.onOpen(ProfilePage.WEEKLY_REVIEW) }
            FeatureSwitches(state.settings, listOf(Feature.STREAK), actions.onSwitch)
        }
        SectionDivider()
        AppRows(state, actions)
    }
}

@Composable
private fun SectionDivider() {
    Hairline(Modifier.padding(horizontal = PROFILE_INSET))
}

@Composable
private fun WindDownSection(state: ProfileState, actions: ProfileActions) {
    val time = state.windDownTime.format(CLOCK_TIME_FORMAT)
    ProfileSection(stringResource(R.string.profile_wind_down_title), stringResource(R.string.profile_wind_down_time, time)) {
        FeatureSwitches(state.settings, WIND_DOWN_FEATURES, actions.onSwitch) { feature ->
            if (feature == Feature.WIND_DOWN) state.windDownReach.description else feature.description
        }
        WindDownNotice(state, actions)
    }
}

// Something left on comes first: it is what the user sees on the phone right now.
@Composable
private fun WindDownNotice(state: ProfileState, actions: ProfileActions) {
    val stillOn = state.stillOn
    if (stillOn != null) {
        FixNotice(stringResource(stillOnBody(stillOn)), stringResource(stillOnAction(stillOn))) { actions.onFixStillOn(stillOn) }
        return
    }
    val settings = state.settings
    val missing = missingAccessNotice(state.windDownReach, settings.windDownEnabled, settings.riskyGrayscaleEnabled) ?: return
    FixNotice(stringResource(missing), stringResource(R.string.profile_gray_fix)) {
        actions.onOpenPermission(PermissionKind.DO_NOT_DISTURB)
    }
}

@Composable
private fun SetupSection(state: ProfileState, actions: ProfileActions) {
    ProfileSection(stringResource(R.string.profile_setup_title)) {
        NavigationRow(
            headline = stringResource(R.string.profile_setup_apps),
            supporting = { Text(chosenAppsSummary(state.chosenApps)) },
            onClick = { actions.onOpen(ProfilePage.CHOSEN_APPS) },
        )
        NavigationRow(
            headline = stringResource(R.string.profile_setup_bedtime),
            supporting = {
                Text(
                    stringResource(
                        R.string.profile_setup_bedtime_summary,
                        bedtimeFor(state.windDownTime).format(CLOCK_TIME_FORMAT),
                        state.windDownTime.format(CLOCK_TIME_FORMAT),
                    ),
                )
            },
            onClick = { actions.onOpen(ProfilePage.BEDTIME) },
        )
        NavigationRow(
            headline = stringResource(R.string.profile_interests_title),
            supporting = { Text(stringResource(R.string.profile_interests_text)) },
            onClick = { actions.onOpen(ProfilePage.INTERESTS) },
        )
        FeatureSwitches(state.settings, listOf(Feature.PLACES), actions.onSwitch)
    }
}

// Permissions and privacy each open their own screen, so Profile ends with two quiet rows.
@Composable
private fun AppRows(state: ProfileState, actions: ProfileActions) {
    Column {
        NavigationRow(
            headline = stringResource(R.string.profile_permissions_title),
            supporting = {
                Text(stringResource(R.string.profile_permissions_summary, allowedPermissionCount(state.grantedPermissions), PERMISSION_COUNT))
            },
            onClick = { actions.onOpen(ProfilePage.PERMISSIONS) },
        )
        NavigationRow(
            headline = stringResource(R.string.profile_about_title),
            supporting = { Text(stringResource(R.string.profile_about_summary)) },
            onClick = { actions.onOpen(ProfilePage.ABOUT) },
        )
    }
}

@Composable
private fun chosenAppsSummary(labels: List<String>): String {
    if (labels.isEmpty()) return stringResource(R.string.profile_setup_apps_none)
    if (labels.size <= APPS_NAMED_IN_SUMMARY) return joinWithAnd(labels)
    val named = labels.take(APPS_NAMED_IN_SUMMARY).joinToString()
    val others = labels.size - APPS_NAMED_IN_SUMMARY
    return pluralStringResource(R.plurals.profile_setup_apps_more, others, named, others)
}

@Composable
private fun WeeklyReviewRow(done: Boolean, onOpen: () -> Unit) {
    NavigationRow(
        headline = stringResource(if (done) R.string.profile_review_see else R.string.profile_review_open),
        supporting = { ReviewStatus(done) },
        onClick = onOpen,
    )
}

@Composable
private fun ReviewStatus(done: Boolean) {
    StatusRow(
        icon = painterResource(if (done) R.drawable.ic_check_circle else R.drawable.ic_circle_outline),
        text = stringResource(if (done) R.string.profile_review_done else R.string.profile_review_not_yet),
        tint = if (done) ExtendedTheme.colors.success else MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Preview(showBackground = true, heightDp = 2600)
@Composable
private fun ProfileScreenPreview() {
    val grid = RiskGrid(
        mapOf(
            (DayOfWeek.MONDAY to 21) to 34.0,
            (DayOfWeek.TUESDAY to 21) to 25.0,
            (DayOfWeek.FRIDAY to 23) to 40.0,
        ),
    )
    WellnessphoneTheme {
        ProfileScreen(
            state = ProfileState(
                settings = SettingsEntity(installId = "preview"),
                grid = grid,
                windows = topRiskyWindows(grid),
                windDownTime = LocalTime.of(22, 30),
                weeklyCheckInDone = false,
                chosenApps = listOf("Video", "Photos", "Chat"),
                grantedPermissions = setOf(PermissionKind.USAGE_ACCESS),
                windDownReach = WindDownReach.NOTHING,
                stillOn = null,
                versionName = "1.0",
            ),
            actions = ProfileActions({ _, _ -> }, {}, {}, {}, {}),
        )
    }
}
