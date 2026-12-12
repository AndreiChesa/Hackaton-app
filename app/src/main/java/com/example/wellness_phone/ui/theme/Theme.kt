package com.example.wellness_phone.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

val DarkColorScheme = darkColorScheme(
    primary = SageDark,
    onPrimary = OnSageDark,
    primaryContainer = SageContainerDark,
    onPrimaryContainer = OnSageContainerDark,
    inversePrimary = SageLight,
    secondary = TaupeDark,
    onSecondary = OnTaupeDark,
    secondaryContainer = TaupeContainerDark,
    onSecondaryContainer = OnTaupeContainerDark,
    tertiary = DuskClayDark,
    onTertiary = OnDuskClayDark,
    tertiaryContainer = DuskClayContainerDark,
    onTertiaryContainer = OnDuskClayContainerDark,
    background = Cocoa,
    onBackground = OnCocoa,
    surface = Cocoa,
    onSurface = OnCocoa,
    surfaceVariant = CocoaVariant,
    onSurfaceVariant = OnCocoaVariant,
    surfaceTint = SageDark,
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
    primary = SageLight,
    onPrimary = OnSageLight,
    primaryContainer = SageContainerLight,
    onPrimaryContainer = OnSageContainerLight,
    inversePrimary = SageDark,
    secondary = TaupeLight,
    onSecondary = OnTaupeLight,
    secondaryContainer = TaupeContainerLight,
    onSecondaryContainer = OnTaupeContainerLight,
    tertiary = DuskClayLight,
    onTertiary = OnDuskClayLight,
    tertiaryContainer = DuskClayContainerLight,
    onTertiaryContainer = OnDuskClayContainerLight,
    background = Sand,
    onBackground = OnSand,
    surface = Sand,
    onSurface = OnSand,
    surfaceVariant = SandVariant,
    onSurfaceVariant = OnSandVariant,
    surfaceTint = SageLight,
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
            content = content
        )
    }
}
