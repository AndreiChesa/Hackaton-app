package com.example.wellness_phone.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

val DarkColorScheme = darkColorScheme(
    primary = ClayDark,
    onPrimary = OnClayDark,
    primaryContainer = ClayContainerDark,
    onPrimaryContainer = OnClayContainerDark,
    inversePrimary = ClayLight,
    secondary = TaupeDark,
    onSecondary = OnTaupeDark,
    secondaryContainer = TaupeContainerDark,
    onSecondaryContainer = OnTaupeContainerDark,
    tertiary = DuskMauveDark,
    onTertiary = OnDuskMauveDark,
    tertiaryContainer = DuskMauveContainerDark,
    onTertiaryContainer = OnDuskMauveContainerDark,
    background = Cocoa,
    onBackground = OnCocoa,
    surface = Cocoa,
    onSurface = OnCocoa,
    surfaceVariant = CocoaVariant,
    onSurfaceVariant = OnCocoaVariant,
    surfaceTint = ClayDark,
    inverseSurface = OnCocoa,
    inverseOnSurface = InverseOnSurfaceDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    surfaceBright = CocoaBright,
    surfaceDim = Cocoa,
    surfaceContainerLowest = CocoaContainerLowest,
    surfaceContainerLow = CocoaContainerLow,
    surfaceContainer = CocoaContainer,
    surfaceContainerHigh = CocoaContainerHigh,
    surfaceContainerHighest = CocoaContainerHighest,
)

val LightColorScheme = lightColorScheme(
    primary = ClayLight,
    onPrimary = OnClayLight,
    primaryContainer = ClayContainerLight,
    onPrimaryContainer = OnClayContainerLight,
    inversePrimary = ClayDark,
    secondary = TaupeLight,
    onSecondary = OnTaupeLight,
    secondaryContainer = TaupeContainerLight,
    onSecondaryContainer = OnTaupeContainerLight,
    tertiary = DuskMauveLight,
    onTertiary = OnDuskMauveLight,
    tertiaryContainer = DuskMauveContainerLight,
    onTertiaryContainer = OnDuskMauveContainerLight,
    background = Sand,
    onBackground = OnSand,
    surface = Sand,
    onSurface = OnSand,
    surfaceVariant = SandVariant,
    onSurfaceVariant = OnSandVariant,
    surfaceTint = ClayLight,
    inverseSurface = InverseSurfaceLight,
    inverseOnSurface = Sand,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    surfaceBright = Sand,
    surfaceDim = SandDim,
    surfaceContainerLowest = SandContainerLowest,
    surfaceContainerLow = SandContainerLow,
    surfaceContainer = SandContainer,
    surfaceContainerHigh = SandContainerHigh,
    surfaceContainerHighest = SandContainerHighest,
)

// A fixed brand scheme, no wallpaper-based dynamic colour, so a loud wallpaper cannot make the app loud.
// Light (warm sand) and dark (cocoa) follow the system setting.
@Composable
fun WellnessphoneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
