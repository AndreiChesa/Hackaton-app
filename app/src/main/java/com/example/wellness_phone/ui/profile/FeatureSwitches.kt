package com.example.wellness_phone.ui.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.data.SettingsEntity

// Issue #1: every feature has a switch in Profile. The list is the one in #18.
enum class Feature(@get:StringRes val title: Int, @get:StringRes val description: Int) {
    HEADS_UP(R.string.profile_heads_up, R.string.profile_heads_up_text),
    PAUSE_SCREEN(R.string.profile_pause_screen, R.string.profile_pause_screen_text),
    WIND_DOWN(R.string.profile_wind_down, R.string.profile_wind_down_text),
    RISKY_GRAYSCALE(R.string.profile_risky_grayscale, R.string.profile_risky_grayscale_text),
    STREAK(R.string.profile_streak, R.string.profile_streak_text),
}

fun SettingsEntity.isOn(feature: Feature): Boolean = when (feature) {
    Feature.HEADS_UP -> headsUpEnabled
    Feature.PAUSE_SCREEN -> nudgesEnabled
    Feature.WIND_DOWN -> windDownEnabled
    Feature.RISKY_GRAYSCALE -> riskyGrayscaleEnabled
    Feature.STREAK -> streakEnabled
}

fun SettingsEntity.withFeature(feature: Feature, on: Boolean): SettingsEntity = when (feature) {
    Feature.HEADS_UP -> copy(headsUpEnabled = on)
    Feature.PAUSE_SCREEN -> copy(nudgesEnabled = on)
    Feature.WIND_DOWN -> copy(windDownEnabled = on)
    Feature.RISKY_GRAYSCALE -> copy(riskyGrayscaleEnabled = on)
    Feature.STREAK -> copy(streakEnabled = on)
}

// Profile shows the switches grouped by the feature they belong to, so each group gets its own list.
@Composable
fun FeatureSwitches(
    settings: SettingsEntity,
    features: List<Feature>,
    onSwitch: (Feature, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        features.forEach { feature ->
            FeatureSwitchRow(feature, settings.isOn(feature)) { on -> onSwitch(feature, on) }
        }
    }
}

@Composable
private fun FeatureSwitchRow(feature: Feature, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(stringResource(feature.title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(feature.description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // The check in the thumb marks "on" without relying on the track colour.
        Switch(checked = on, onCheckedChange = null, thumbContent = if (on) { { SwitchCheck() } } else null)
    }
}

@Composable
private fun SwitchCheck() {
    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize))
}
