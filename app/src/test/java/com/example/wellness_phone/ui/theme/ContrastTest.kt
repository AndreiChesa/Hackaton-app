package com.example.wellness_phone.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

// WCAG AA for body text.
private const val MIN_TEXT_CONTRAST = 4.5
// WCAG relative-luminance contrast adds this flare term to both sides.
private const val FLARE = 0.05

class ContrastTest {

    @Test
    fun darkTextPairsReachBodyTextContrast() {
        assertAllReadable(textPairs(DarkColorScheme, DarkExtendedColors))
    }

    @Test
    fun lightTextPairsReachBodyTextContrast() {
        assertAllReadable(textPairs(LightColorScheme, LightExtendedColors))
    }

    @Test
    fun textOnTheDuskGradientStaysReadable() {
        listOf(DarkColorScheme, LightColorScheme).forEach { scheme ->
            val stops = DUSK_GRADIENT_STOPS.map { it.copy(alpha = DUSK_GRADIENT_ALPHA).compositeOver(scheme.surface) }
            assertAllReadable(stops.mapIndexed { index, stop -> "onSurface on dusk stop $index" to (scheme.onSurface to stop) })
        }
    }

    private fun textPairs(scheme: ColorScheme, extended: ExtendedColors): List<Pair<String, Pair<Color, Color>>> = listOf(
        "onSurface/surface" to (scheme.onSurface to scheme.surface),
        "onSurface/surfaceContainer" to (scheme.onSurface to scheme.surfaceContainer),
        "onSurface/surfaceContainerHighest" to (scheme.onSurface to scheme.surfaceContainerHighest),
        "onSurfaceVariant/surface" to (scheme.onSurfaceVariant to scheme.surface),
        "onSurfaceVariant/surfaceContainer" to (scheme.onSurfaceVariant to scheme.surfaceContainer),
        "onSurfaceVariant/surfaceContainerHighest" to (scheme.onSurfaceVariant to scheme.surfaceContainerHighest),
        "onPrimary/primary" to (scheme.onPrimary to scheme.primary),
        "primary/surface" to (scheme.primary to scheme.surface),
        "primary/surfaceContainerHigh" to (scheme.primary to scheme.surfaceContainerHigh),
        "onPrimaryContainer/primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
        "onSecondaryContainer/secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
        "onSecondary/secondary" to (scheme.onSecondary to scheme.secondary),
        "tertiary/surfaceContainer" to (scheme.tertiary to scheme.surfaceContainer),
        "onTertiary/tertiary" to (scheme.onTertiary to scheme.tertiary),
        "onTertiaryContainer/tertiaryContainer" to (scheme.onTertiaryContainer to scheme.tertiaryContainer),
        "error/surface" to (scheme.error to scheme.surface),
        "onError/error" to (scheme.onError to scheme.error),
        "onErrorContainer/errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
        "inverseOnSurface/inverseSurface" to (scheme.inverseOnSurface to scheme.inverseSurface),
        "overPlan/surfaceContainer" to (extended.overPlan to scheme.surfaceContainer),
        "success/surfaceContainerHighest" to (extended.success to scheme.surfaceContainerHighest),
        "success/surfaceContainer" to (extended.success to scheme.surfaceContainer),
        "primary/surfaceContainer" to (scheme.primary to scheme.surfaceContainer),
        "tertiary/surface" to (scheme.tertiary to scheme.surface),
        "onSurfaceVariant/surfaceContainerHigh" to (scheme.onSurfaceVariant to scheme.surfaceContainerHigh),
    )

    private fun assertAllReadable(pairs: List<Pair<String, Pair<Color, Color>>>) {
        pairs.forEach { (name, colors) ->
            val ratio = contrastRatio(colors.first, colors.second)
            assertTrue("$name is $ratio:1", ratio >= MIN_TEXT_CONTRAST)
        }
    }

    private fun contrastRatio(a: Color, b: Color): Double {
        val lighter = maxOf(a.luminance(), b.luminance())
        val darker = minOf(a.luminance(), b.luminance())
        return (lighter + FLARE) / (darker + FLARE)
    }
}
