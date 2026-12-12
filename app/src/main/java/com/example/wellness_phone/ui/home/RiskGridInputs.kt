package com.example.wellness_phone.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.wellness_phone.appContainer
import com.example.wellness_phone.data.TaggedAppEntity

/** What the learned risk grid is built from; a screen showing the grid reloads it whenever this changes. */
data class RiskGridInputs(val chosenApps: List<TaggedAppEntity>?, val historyVersion: Int, val resumes: Int)

// A resume covers a new day of real use; the chosen apps and demo data loaded or cleared change it at once.
@Composable
fun rememberRiskGridInputs(): RiskGridInputs {
    val container = LocalContext.current.appContainer
    val appsFlow = remember { container.settingsRepository.observeTaggedApps() }
    val apps by appsFlow.collectAsState(initial = null)
    val historyVersion by container.usageHistoryChanges.versions.collectAsState()
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose { }
    }
    return RiskGridInputs(apps, historyVersion, resumes)
}
