package com.example.wellness_phone.ui.demo

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R
import com.example.wellness_phone.ui.theme.Spacing

/** Null when there is nothing to flag: real data on real time. */
@StringRes
fun demoBadgeText(demoDataLoaded: Boolean, timeTravelling: Boolean): Int? = when {
    demoDataLoaded && timeTravelling -> R.string.demo_badge_data_and_time_travel
    demoDataLoaded -> R.string.demo_badge_data
    timeTravelling -> R.string.demo_badge_time_travel
    else -> null
}

/** Tells the audience on stage that what they see is seeded or time-shifted (#20). A quiet outlined tag, not a colour. */
@Composable
fun DemoDataBadge(@StringRes textRes: Int, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    // An opaque strip with a line under it, so the tab content scrolling below never seems to slide under the tag.
    Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxWidth().padding(vertical = Spacing.xs), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(textRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                    .padding(horizontal = Spacing.m, vertical = Spacing.xs),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
