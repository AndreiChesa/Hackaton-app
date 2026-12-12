package com.example.wellness_phone.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** The one spacing scale (docs/design.md). Every padding and gap in the app is one of these steps. */
object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 16.dp
    val l = 24.dp
    val xl = 32.dp

    /** Left and right padding of every screen. */
    val screen = l

    /** Gap between the sections of a screen. */
    val section = xl
}

// The one corner radius scale: small for chips and bars, medium for groups and the dusk band, large for sheets.
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(24.dp),
)
