package com.example.wellness_phone.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Colours Material 3 has no role for. Read them through ExtendedTheme.colors, never as hex values in a screen.
@Immutable
data class ExtendedColors(
    val overPlan: Color,
    val success: Color,
    val duskGradient: List<Color>,
)

val DarkExtendedColors = ExtendedColors(overPlan = OverPlanDark, success = SuccessDark, duskGradient = DUSK_GRADIENT_STOPS)
val LightExtendedColors = ExtendedColors(overPlan = OverPlanLight, success = SuccessLight, duskGradient = DUSK_GRADIENT_STOPS)

val LocalExtendedColors = staticCompositionLocalOf { DarkExtendedColors }

object ExtendedTheme {
    val colors: ExtendedColors
        @Composable get() = LocalExtendedColors.current
}
