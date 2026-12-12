package com.example.wellness_phone.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** Runs [onReselect] each time [reselects] (taps on the tab while it is shown) goes up. */
@Composable
fun ReselectEffect(reselects: Int, onReselect: suspend () -> Unit) {
    // Saved, so a rotation (which keeps the count) is not mistaken for a new tap.
    var handled by rememberSaveable { mutableIntStateOf(reselects) }
    LaunchedEffect(reselects) {
        if (reselects == handled) return@LaunchedEffect
        handled = reselects
        onReselect()
    }
}
