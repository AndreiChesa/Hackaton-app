package com.example.wellness_phone.ui.theme

import androidx.compose.ui.graphics.Color

// "Warm peach and clay, with a dusk hour": peach-tinted surfaces, one baked-clay accent, a soft mauve dusk tone.
// Palette in docs/design.md.

val Cocoa = Color(0xFF1C1512)
val CocoaContainerLowest = Color(0xFF16100D)
val CocoaContainerLow = Color(0xFF221A16)
val CocoaContainer = Color(0xFF271E19)
val CocoaContainerHigh = Color(0xFF322721)
val CocoaContainerHighest = Color(0xFF3D3029)
val CocoaBright = Color(0xFF453730)
val CocoaVariant = Color(0xFF40332B)
val OnCocoa = Color(0xFFF1E4D9)
val OnCocoaVariant = Color(0xFFBCA899)
val OutlineDark = Color(0xFF937F71)
val OutlineVariantDark = Color(0xFF51423A)

val Sand = Color(0xFFFBEDDF)
val SandContainerLowest = Color(0xFFFFF8F1)
val SandContainerLow = Color(0xFFF8E7D7)
val SandContainer = Color(0xFFF5E1CF)
val SandContainerHigh = Color(0xFFEFD8C3)
val SandContainerHighest = Color(0xFFE9CFB8)
val SandDim = Color(0xFFE2C8B1)
val SandVariant = Color(0xFFF1DCC9)
val OnSand = Color(0xFF2E1F17)
val OnSandVariant = Color(0xFF5F4B3E)
val OutlineLight = Color(0xFF8B7262)
val OutlineVariantLight = Color(0xFFDBC3AE)

val ClayDark = Color(0xFFF2B594)
val OnClayDark = Color(0xFF4A2310)
val ClayContainerDark = Color(0xFF6C3A20)
val OnClayContainerDark = Color(0xFFFFDCC9)
val ClayLight = Color(0xFF8F4A2B)
val OnClayLight = Color(0xFFFFFFFF)
val ClayContainerLight = Color(0xFFFFDCC9)
val OnClayContainerLight = Color(0xFF351204)

// Secondary is a warm brown; tonal buttons and the badges use its container.
val TaupeDark = Color(0xFFDCC3AE)
val OnTaupeDark = Color(0xFF33251B)
val TaupeContainerDark = Color(0xFF4B3A2F)
val OnTaupeContainerDark = Color(0xFFF6DCC6)
val TaupeLight = Color(0xFF6F5846)
val OnTaupeLight = Color(0xFFFFFFFF)
val TaupeContainerLight = Color(0xFFF6DCC6)
val OnTaupeContainerLight = Color(0xFF2B1A0E)

val DuskMauveDark = Color(0xFFE5B3CA)
val OnDuskMauveDark = Color(0xFF452236)
val DuskMauveContainerDark = Color(0xFF5F394D)
val OnDuskMauveContainerDark = Color(0xFFFBD9E7)
val DuskMauveLight = Color(0xFF7A4763)
val OnDuskMauveLight = Color(0xFFFFFFFF)
val DuskMauveContainerLight = Color(0xFFF8D9E6)
val OnDuskMauveContainerLight = Color(0xFF311024)

// Error is only for real failures: a lost permission, a failed save.
val ErrorDark = Color(0xFFF2B8B5)
val OnErrorDark = Color(0xFF601410)
val ErrorContainerDark = Color(0xFF8C1D18)
val OnErrorContainerDark = Color(0xFFF9DEDC)
val ErrorLight = Color(0xFFB3261E)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFF9DEDC)
val OnErrorContainerLight = Color(0xFF410E0B)

val InverseOnSurfaceDark = Color(0xFF33261F)
val InverseSurfaceLight = Color(0xFF3A2B22)

val OverPlanDark = Color(0xFFE9BE7F)
val OverPlanLight = Color(0xFF7D5200)
val SuccessDark = Color(0xFFB4D3A6)
val SuccessLight = Color(0xFF35602F)

// Decorative only, drawn at DUSK_GRADIENT_ALPHA over the surface, top to bottom.
val DuskPlum = Color(0xFF3A2A3A)
val DuskRose = Color(0xFFB9807F)
val DuskApricot = Color(0xFFE6B585)
val DUSK_GRADIENT_STOPS = listOf(DuskPlum, DuskRose, DuskApricot)
const val DUSK_GRADIENT_ALPHA = 0.35f

// The map stays dark in both app themes because its tiles are dark. Recipe in docs/design.md.
val MapCanvas = Cocoa
val MapPinSelected = Color(0xFFFBEDDF)
