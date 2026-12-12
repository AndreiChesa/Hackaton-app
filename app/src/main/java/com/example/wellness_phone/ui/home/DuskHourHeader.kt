package com.example.wellness_phone.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.wellness_phone.R
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.detection.CLOCK_TIME_FORMAT
import com.example.wellness_phone.ui.theme.DuskHeader
import com.example.wellness_phone.winddown.duskHourWindDownOrNull
import java.time.LocalTime

// Shows nothing outside the hour before wind-down.
@Composable
fun DuskHourHeader(modifier: Modifier = Modifier) {
    val container = LocalContext.current.appContainer
    val windDown by produceState<LocalTime?>(null) { value = duskHourWindDownOrNull(container) }
    windDown?.let { DuskHeader(stringResource(R.string.dusk_hour_header, it.format(CLOCK_TIME_FORMAT)), modifier) }
}
