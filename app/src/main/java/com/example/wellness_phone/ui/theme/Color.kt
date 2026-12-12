package com.example.wellness_phone.ui.theme

import androidx.compose.ui.graphics.Color

// "Oat and brick, with a dusk hour": quiet oat surfaces, one muted brick accent, a soft violet dusk tone.
// Palette in docs/design.md.

val Cocoa = Color(0xFF1A1715)
val CocoaContainerLowest = Color(0xFF141210)
val CocoaContainerLow = Color(0xFF1F1C19)
val CocoaContainer = Color(0xFF24201D)
val CocoaContainerHigh = Color(0xFF2E2925)
val CocoaContainerHighest = Color(0xFF38322D)
val CocoaBright = Color(0xFF403934)
val CocoaVariant = Color(0xFF3B342F)
val OnCocoa = Color(0xFFEEE7DE)
val OnCocoaVariant = Color(0xFFB8ADA1)
val OutlineDark = Color(0xFF8F8479)
val OutlineVariantDark = Color(0xFF4B433C)

val Sand = Color(0xFFF6F2EC)
val SandContainerLowest = Color(0xFFFFFDF9)
val SandContainerLow = Color(0xFFF3EEE7)
val SandContainer = Color(0xFFEFE9E0)
val SandContainerHigh = Color(0xFFEAE3D8)
val SandContainerHighest = Color(0xFFE4DCCF)
val SandDim = Color(0xFFDDD4C6)
val SandVariant = Color(0xFFECE5DA)
val OnSand = Color(0xFF27211C)
val OnSandVariant = Color(0xFF63594F)
val OutlineLight = Color(0xFF857A6E)
val OutlineVariantLight = Color(0xFFE5DDD1)

val ClayDark = Color(0xFFE9A78E)
val OnClayDark = Color(0xFF4A1F10)
val ClayContainerDark = Color(0xFF6E3724)
val OnClayContainerDark = Color(0xFFF9DDD2)
val ClayLight = Color(0xFF964B32)
val OnClayLight = Color(0xFFFFFFFF)
val ClayContainerLight = Color(0xFFF6DDD3)
val OnClayContainerLight = Color(0xFF3A160A)

// Secondary is a warm brown; tonal buttons and the badges use its container.
val TaupeDark = Color(0xFFD6C6B7)
val OnTaupeDark = Color(0xFF30261E)
val TaupeContainerDark = Color(0xFF473C33)
val OnTaupeContainerDark = Color(0xFFEFE2D5)
val TaupeLight = Color(0xFF6A5D52)
val OnTaupeLight = Color(0xFFFFFFFF)
val TaupeContainerLight = Color(0xFFEADFD2)
val OnTaupeContainerLight = Color(0xFF2A2019)

val DuskMauveDark = Color(0xFFC9BCEB)
val OnDuskMauveDark = Color(0xFF2F2553)
val DuskMauveContainerDark = Color(0xFF473C6B)
val OnDuskMauveContainerDark = Color(0xFFE7E0F5)
val DuskMauveLight = Color(0xFF62538C)
val OnDuskMauveLight = Color(0xFFFFFFFF)
val DuskMauveContainerLight = Color(0xFFE7E0F5)
val OnDuskMauveContainerLight = Color(0xFF21183D)

// Error is only for real failures: a lost permission, a failed save.
val ErrorDark = Color(0xFFF2B8B5)
val OnErrorDark = Color(0xFF601410)
val ErrorContainerDark = Color(0xFF8C1D18)
val OnErrorContainerDark = Color(0xFFF9DEDC)
val ErrorLight = Color(0xFFB3261E)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFF9DEDC)
val OnErrorContainerLight = Color(0xFF410E0B)

val InverseOnSurfaceDark = Color(0xFF322B26)
val InverseSurfaceLight = Color(0xFF342D27)

val OverPlanDark = Color(0xFFE6BE84)
val OverPlanLight = Color(0xFF7A5410)
val SuccessDark = Color(0xFFB4D3A6)
val SuccessLight = Color(0xFF3F6340)

// Decorative only, drawn at DUSK_GRADIENT_ALPHA over the surface, top to bottom.
val DuskPlum = Color(0xFF3A2A3A)
val DuskRose = Color(0xFFB9807F)
val DuskApricot = Color(0xFFE6B585)
val DUSK_GRADIENT_STOPS = listOf(DuskPlum, DuskRose, DuskApricot)
const val DUSK_GRADIENT_ALPHA = 0.35f

// The map follows the app theme: tiles are laid thinly over the page colour. Recipe in docs/design.md.
val MapCanvas = Cocoa
val MapCanvasLight = Sand
val MapPinSelected = Color(0xFFF6F2EC)
