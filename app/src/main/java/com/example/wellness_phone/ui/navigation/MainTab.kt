package com.example.wellness_phone.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.wellness_phone.viewmodel.MainTab

/** Textul și iconița fiecărui tab din bara de jos. */
val MainTab.label: String
    get() = when (this) {
        MainTab.TASKS -> "Task-uri"
        MainTab.MAP -> "Hartă"
        MainTab.PROFILE -> "Profil"
    }

val MainTab.icon: ImageVector
    get() = when (this) {
        MainTab.TASKS -> Icons.AutoMirrored.Filled.List
        MainTab.MAP -> Icons.Filled.Place
        MainTab.PROFILE -> Icons.Filled.Person
    }
