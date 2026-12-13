package com.example.wellness_phone.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.InstalledApp
import com.example.wellness_phone.data.installedLauncherApps
import com.example.wellness_phone.detection.CLOCK_TIME_FORMAT
import com.example.wellness_phone.detection.DetectionThresholds
import com.example.wellness_phone.detection.bedtimeChoices
import com.example.wellness_phone.detection.bedtimeListStart
import com.example.wellness_phone.detection.windDownFor
import com.example.wellness_phone.ui.onboarding.AppsStep
import com.example.wellness_phone.ui.onboarding.OnboardingUiState
import com.example.wellness_phone.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime

// The onboarding apps step, saved on every tap through the same call onboarding uses.
@Composable
fun ChosenAppsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val container = context.appContainer
    val savedFlow = remember { container.settingsRepository.observeTaggedApps() }
    val saved by savedFlow.collectAsState(initial = null)
    var installed by remember { mutableStateOf<List<InstalledApp>?>(null) }
    var keepOneShown by rememberSaveable { mutableStateOf(false) }
    val chosen = saved.orEmpty().map { it.packageName }.toSet()
    val state = OnboardingUiState(installedApps = installed.orEmpty(), appsLoaded = installed != null, taggedPackages = chosen)
    val onToggle = { packageName: String ->
        val next = toggledApps(chosen, packageName)
        keepOneShown = next == null
        if (next != null) {
            val rows = taggedAppRows(next, installed.orEmpty(), saved.orEmpty())
            container.appScope.launch { container.settingsRepository.setTaggedApps(rows) }
        }
    }
    ProfileSubScreen(stringResource(R.string.profile_setup_apps), onBack, modifier) {
        Column(Modifier.fillMaxSize().padding(horizontal = Spacing.screen), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (keepOneShown) KeepOneNote()
            // The top bar already names the screen, so the onboarding title and text are left out.
            AppsStep(
                state = state,
                onLoad = { installed = withContext(Dispatchers.IO) { installedLauncherApps(context.applicationContext) } },
                onToggle = onToggle,
                showIntro = false,
            )
        }
    }
}

@Composable
private fun KeepOneNote() {
    Text(
        stringResource(R.string.profile_setup_apps_keep_one),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

// The onboarding bedtime picker also carries the daily budget, which is being removed, so the choices are listed here.
@Composable
fun BedtimeScreen(windDown: LocalTime, onPick: (LocalTime) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val bedtime = bedtimeFor(windDown)
    val choices = remember { bedtimeChoices() }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = bedtimeListStart(bedtime))
    ProfileSubScreen(stringResource(R.string.profile_setup_bedtime), onBack, modifier) {
        Column(Modifier.fillMaxSize()) {
            Text(
                stringResource(R.string.onboarding_wind_down_line, windDown.format(CLOCK_TIME_FORMAT)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = Spacing.screen, vertical = Spacing.s)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
            LazyColumn(Modifier.selectableGroup(), state = listState) {
                items(choices, key = { it.toString() }) { choice ->
                    BedtimeRow(choice, selected = choice == bedtime) { onPick(windDownFor(choice)) }
                }
            }
        }
    }
}

@Composable
private fun BedtimeRow(choice: LocalTime, selected: Boolean, onSelect: () -> Unit) {
    val time = choice.format(CLOCK_TIME_FORMAT)
    val label = if (choice == DetectionThresholds.DEFAULT_BEDTIME) stringResource(R.string.onboarding_bedtime_suggested, time) else time
    ListItem(
        headlineContent = { Text(label) },
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        colors = profileRowColors(),
        modifier = Modifier.padding(horizontal = ROW_OUTSET).selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
    )
}
