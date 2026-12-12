package com.example.wellness_phone.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.wellness_phone.R
import com.example.wellness_phone.viewmodel.MainTab

@get:StringRes
val MainTab.labelRes: Int
    get() = when (this) {
        MainTab.TASKS -> R.string.tab_tasks
        MainTab.MAP -> R.string.tab_map
        MainTab.PROFILE -> R.string.tab_profile
    }

val MainTab.icon: ImageVector
    get() = when (this) {
        MainTab.TASKS -> Icons.AutoMirrored.Filled.List
        MainTab.MAP -> Icons.Filled.Place
        MainTab.PROFILE -> Icons.Filled.Person
    }
