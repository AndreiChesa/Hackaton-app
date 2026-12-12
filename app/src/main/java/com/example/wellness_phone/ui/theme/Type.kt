package com.example.wellness_phone.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

private val defaults = Typography()

// Headings use the phone's serif face at a calm medium weight; body text stays the system sans-serif.
private fun TextStyle.asHeading(): TextStyle = copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium)

val Typography = Typography(
    displaySmall = defaults.displaySmall.asHeading(),
    headlineLarge = defaults.headlineLarge.asHeading(),
    headlineMedium = defaults.headlineMedium.asHeading(),
    headlineSmall = defaults.headlineSmall.asHeading(),
    titleLarge = defaults.titleLarge.asHeading(),
)
