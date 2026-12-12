package com.example.wellness_phone.ui.theme

import androidx.compose.ui.graphics.Color

// "Graphite with dusk hour": neutral graphite, one dusty-teal accent, a muted rose dusk tone. Palette in docs/design.md.

val GraphiteDark = Color(0xFF131417)
val GraphiteDarkContainerLowest = Color(0xFF0E0F11)
val GraphiteDarkContainerLow = Color(0xFF17181B)
val GraphiteDarkContainer = Color(0xFF1C1D21)
val GraphiteDarkContainerHigh = Color(0xFF26272C)
val GraphiteDarkContainerHighest = Color(0xFF303136)
val GraphiteDarkBright = Color(0xFF38393E)
val GraphiteDarkVariant = Color(0xFF2E2F35)
val OnGraphiteDark = Color(0xFFE5E4E8)
val OnGraphiteDarkVariant = Color(0xFFABAAB3)
val OutlineDark = Color(0xFF85848D)
val OutlineVariantDark = Color(0xFF44454B)

val GraphiteLight = Color(0xFFF7F7F8)
val GraphiteLightContainerLowest = Color(0xFFFFFFFF)
val GraphiteLightContainerLow = Color(0xFFF2F2F4)
val GraphiteLightContainer = Color(0xFFEEEEF1)
val GraphiteLightContainerHigh = Color(0xFFE4E4E8)
val GraphiteLightContainerHighest = Color(0xFFDCDCE1)
val GraphiteLightDim = Color(0xFFD8D8DC)
val GraphiteLightVariant = Color(0xFFE1E1E6)
val OnGraphiteLight = Color(0xFF1B1B1E)
val OnGraphiteLightVariant = Color(0xFF4D4D55)
val OutlineLight = Color(0xFF76767E)
val OutlineVariantLight = Color(0xFFC6C6CC)

val TealDark = Color(0xFF8FB7B8)
val OnTealDark = Color(0xFF14181A)
val TealContainerDark = Color(0xFF2C4A4B)
val OnTealContainerDark = Color(0xFFC9E3E3)
val TealLight = Color(0xFF2F6566)
val OnTealLight = Color(0xFFFFFFFF)
val TealContainerLight = Color(0xFFC4E3E3)
val OnTealContainerLight = Color(0xFF0E3536)

// Secondary is a neutral blue-grey; tonal buttons use its container.
val BlueGreyDark = Color(0xFFB4BCC8)
val OnBlueGreyDark = Color(0xFF1E242C)
val BlueGreyContainerDark = Color(0xFF343A44)
val OnBlueGreyContainerDark = Color(0xFFD6DCE6)
val BlueGreyLight = Color(0xFF525B68)
val OnBlueGreyLight = Color(0xFFFFFFFF)
val BlueGreyContainerLight = Color(0xFFDAE0EA)
val OnBlueGreyContainerLight = Color(0xFF1A212B)

val DuskRoseDark = Color(0xFFE2A0AC)
val OnDuskRoseDark = Color(0xFF3A1820)
val DuskRoseContainerDark = Color(0xFF5A3540)
val OnDuskRoseContainerDark = Color(0xFFF6D6DC)
val DuskRoseLight = Color(0xFF93485A)
val OnDuskRoseLight = Color(0xFFFFFFFF)
val DuskRoseContainerLight = Color(0xFFFAD9DF)
val OnDuskRoseContainerLight = Color(0xFF3D0F1B)

// Error is only for real failures: a lost permission, a failed save.
val ErrorDark = Color(0xFFF2B8B5)
val OnErrorDark = Color(0xFF601410)
val ErrorContainerDark = Color(0xFF8C1D18)
val OnErrorContainerDark = Color(0xFFF9DEDC)
val ErrorLight = Color(0xFFB3261E)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFF9DEDC)
val OnErrorContainerLight = Color(0xFF410E0B)

val InverseOnSurfaceDark = Color(0xFF2F3034)
val InverseSurfaceLight = Color(0xFF2F3034)
val InverseOnSurfaceLight = Color(0xFFF1F0F4)

val OverPlanDark = Color(0xFFEBBC83)
val OverPlanLight = Color(0xFF87561A)
val SuccessDark = Color(0xFFADD3A4)
val SuccessLight = Color(0xFF3A6A33)

// Decorative only, drawn at DUSK_GRADIENT_ALPHA over the surface, top to bottom.
val DuskNight = Color(0xFF2B2350)
val DuskViolet = Color(0xFF6E4A7E)
val DuskRose = Color(0xFFC98088)
val DuskApricot = Color(0xFFE9B07C)
val DUSK_GRADIENT_STOPS = listOf(DuskNight, DuskViolet, DuskRose, DuskApricot)
const val DUSK_GRADIENT_ALPHA = 0.35f

// The map stays dark in both app themes because its tiles are dark. Recipe in docs/design.md.
val MapCanvas = Color(0xFF121318)
val MapPinSelected = Color(0xFFF2EDE4)

// Dark/neon palette for the map and tabs
val MapBackground = Color(0xFF0A0A12)
val SheetBackground = Color(0xFF12121A)
val NeonCyan = Color(0xFF00F0FF)
val NeonMagenta = Color(0xFFFF2BD6)
val NeonGreen = Color(0xFF39FF88)
val TextSecondary = Color(0xFFB4B4C8)
