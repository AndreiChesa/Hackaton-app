package com.example.wellness_phone.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

val DarkColorScheme = darkColorScheme(
    primary = TealDark,
    onPrimary = OnTealDark,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = OnTealContainerDark,
    inversePrimary = TealLight,
    secondary = BlueGreyDark,
    onSecondary = OnBlueGreyDark,
    secondaryContainer = BlueGreyContainerDark,
    onSecondaryContainer = OnBlueGreyContainerDark,
    tertiary = DuskRoseDark,
    onTertiary = OnDuskRoseDark,
    tertiaryContainer = DuskRoseContainerDark,
    onTertiaryContainer = OnDuskRoseContainerDark,
    background = GraphiteDark,
    onBackground = OnGraphiteDark,
    surface = GraphiteDark,
    onSurface = OnGraphiteDark,
    surfaceVariant = GraphiteDarkVariant,
    onSurfaceVariant = OnGraphiteDarkVariant,
    surfaceTint = TealDark,
    inverseSurface = OnGraphiteDark,
    inverseOnSurface = InverseOnSurfaceDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    surfaceBright = GraphiteDarkBright,
    surfaceDim = GraphiteDark,
    surfaceContainerLowest = GraphiteDarkContainerLowest,
    surfaceContainerLow = GraphiteDarkContainerLow,
    surfaceContainer = GraphiteDarkContainer,
    surfaceContainerHigh = GraphiteDarkContainerHigh,
    surfaceContainerHighest = GraphiteDarkContainerHighest,
)

val LightColorScheme = lightColorScheme(
    primary = TealLight,
    onPrimary = OnTealLight,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = OnTealContainerLight,
    inversePrimary = TealDark,
    secondary = BlueGreyLight,
    onSecondary = OnBlueGreyLight,
    secondaryContainer = BlueGreyContainerLight,
    onSecondaryContainer = OnBlueGreyContainerLight,
    tertiary = DuskRoseLight,
    onTertiary = OnDuskRoseLight,
    tertiaryContainer = DuskRoseContainerLight,
    onTertiaryContainer = OnDuskRoseContainerLight,
    background = GraphiteLight,
    onBackground = OnGraphiteLight,
    surface = GraphiteLight,
    onSurface = OnGraphiteLight,
    surfaceVariant = GraphiteLightVariant,
    onSurfaceVariant = OnGraphiteLightVariant,
    surfaceTint = TealLight,
    inverseSurface = InverseSurfaceLight,
    inverseOnSurface = InverseOnSurfaceLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    surfaceBright = GraphiteLight,
    surfaceDim = GraphiteLightDim,
    surfaceContainerLowest = GraphiteLightContainerLowest,
    surfaceContainerLow = GraphiteLightContainerLow,
    surfaceContainer = GraphiteLightContainer,
    surfaceContainerHigh = GraphiteLightContainerHigh,
    surfaceContainerHighest = GraphiteLightContainerHighest,
)

// A fixed brand scheme, no wallpaper-based dynamic colour, so a loud wallpaper cannot make the app loud.
// The app is dark-only (dark is the primary theme and the map tiles are dark); the light scheme is kept for previews.
@Composable
fun WellnessphoneTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
