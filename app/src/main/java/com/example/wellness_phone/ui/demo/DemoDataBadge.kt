package com.example.wellness_phone.ui.demo

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.wellness_phone.R

/** Null when there is nothing to flag: real data on real time. */
@StringRes
fun demoBadgeText(demoDataLoaded: Boolean, timeTravelling: Boolean): Int? = when {
    demoDataLoaded && timeTravelling -> R.string.demo_badge_data_and_time_travel
    demoDataLoaded -> R.string.demo_badge_data
    timeTravelling -> R.string.demo_badge_time_travel
    else -> null
}

/** Tells the audience on stage that what they see is seeded or time-shifted (#20). */
@Composable
fun DemoDataBadge(@StringRes textRes: Int, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ) {
            Text(
                text = stringResource(textRes),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}
