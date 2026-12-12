package com.example.wellness_phone.ui.theme

import androidx.compose.ui.graphics.Color

// "Warm sand and sage, with a dusk hour": warm surfaces, one calm sage accent, a muted rose-clay dusk tone.
// Palette in docs/design.md.

val Cocoa = Color(0xFF1A1614)
val CocoaContainerLowest = Color(0xFF14110F)
val CocoaContainerLow = Color(0xFF1F1A18)
val CocoaContainer = Color(0xFF231E1B)
val CocoaContainerHigh = Color(0xFF2D2723)
val CocoaContainerHighest = Color(0xFF37302B)
val CocoaBright = Color(0xFF3E3631)
val CocoaVariant = Color(0xFF3A332E)
val OnCocoa = Color(0xFFEDE6DF)
val OnCocoaVariant = Color(0xFFB5AAA0)
val OutlineDark = Color(0xFF8C8178)
val OutlineVariantDark = Color(0xFF4A423C)

val Sand = Color(0xFFF6EEE3)
val SandContainerLowest = Color(0xFFFBF7F1)
val SandContainerLow = Color(0xFFF2E9DD)
val SandContainer = Color(0xFFEFE5D7)
val SandContainerHigh = Color(0xFFE7DCCB)
val SandContainerHighest = Color(0xFFE1D5C3)
val SandDim = Color(0xFFDDD1C0)
val SandVariant = Color(0xFFE9DED0)
val OnSand = Color(0xFF2A2420)
val OnSandVariant = Color(0xFF5E554D)
val OutlineLight = Color(0xFF85796E)
val OutlineVariantLight = Color(0xFFCFC3B4)

val SageDark = Color(0xFFAFC4A6)
val OnSageDark = Color(0xFF1B2A1C)
val SageContainerDark = Color(0xFF354836)
val OnSageContainerDark = Color(0xFFD3E6C9)
val SageLight = Color(0xFF48634B)
val OnSageLight = Color(0xFFFFFFFF)
val SageContainerLight = Color(0xFFD3E4C9)
val OnSageContainerLight = Color(0xFF142516)

// Secondary is a warm taupe; tonal buttons and the badges use its container.
val TaupeDark = Color(0xFFD4C4B5)
val OnTaupeDark = Color(0xFF2F2620)
val TaupeContainerDark = Color(0xFF463C35)
val OnTaupeContainerDark = Color(0xFFEFE2D5)
val TaupeLight = Color(0xFF6B5E53)
val OnTaupeLight = Color(0xFFFFFFFF)
val TaupeContainerLight = Color(0xFFE8D9C8)
val OnTaupeContainerLight = Color(0xFF2A2018)

val DuskClayDark = Color(0xFFE0A99B)
val OnDuskClayDark = Color(0xFF3D1F18)
val DuskClayContainerDark = Color(0xFF5A3B33)
val OnDuskClayContainerDark = Color(0xFFF7DBD3)
val DuskClayLight = Color(0xFF91524A)
val OnDuskClayLight = Color(0xFFFFFFFF)
val DuskClayContainerLight = Color(0xFFF6D9D1)
val OnDuskClayContainerLight = Color(0xFF3B1810)

// Error is only for real failures: a lost permission, a failed save.
val ErrorDark = Color(0xFFF2B8B5)
val OnErrorDark = Color(0xFF601410)
val ErrorContainerDark = Color(0xFF8C1D18)
val OnErrorContainerDark = Color(0xFFF9DEDC)
val ErrorLight = Color(0xFFB3261E)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFF9DEDC)
val OnErrorContainerLight = Color(0xFF410E0B)

val InverseOnSurfaceDark = Color(0xFF322B27)
val InverseSurfaceLight = Color(0xFF362F2A)

val OverPlanDark = Color(0xFFE6BE84)
val OverPlanLight = Color(0xFF8A5A14)
val SuccessDark = Color(0xFFB4D3A6)
val SuccessLight = Color(0xFF3A6235)

// Decorative only, drawn at DUSK_GRADIENT_ALPHA over the surface, top to bottom.
val DuskPlum = Color(0xFF3A2A3A)
val DuskRose = Color(0xFFB9807F)
val DuskApricot = Color(0xFFE6B585)
val DUSK_GRADIENT_STOPS = listOf(DuskPlum, DuskRose, DuskApricot)
const val DUSK_GRADIENT_ALPHA = 0.35f

// The map stays dark in both app themes because its tiles are dark. Recipe in docs/design.md.
val MapCanvas = Cocoa
val MapPinSelected = Color(0xFFF2EDE4)
