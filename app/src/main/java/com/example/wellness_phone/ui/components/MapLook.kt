package com.example.wellness_phone.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.wellness_phone.data.remote.AzureMapsConfig
import com.example.wellness_phone.ui.theme.ClayDark
import com.example.wellness_phone.ui.theme.ClayLight
import com.example.wellness_phone.ui.theme.MapCanvas
import com.example.wellness_phone.ui.theme.MapCanvasLight
import com.example.wellness_phone.ui.theme.MapPinSelected
import com.example.wellness_phone.ui.theme.OnClayContainerLight
import com.example.wellness_phone.ui.theme.OnClayDark
import com.example.wellness_phone.ui.theme.OnCocoaVariant
import com.example.wellness_phone.ui.theme.OnSandVariant
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.PropertyFactory.rasterBrightnessMax
import org.maplibre.android.style.layers.PropertyFactory.rasterBrightnessMin
import org.maplibre.android.style.layers.PropertyFactory.rasterContrast
import org.maplibre.android.style.layers.PropertyFactory.rasterOpacity
import org.maplibre.android.style.layers.PropertyFactory.rasterSaturation
import org.maplibre.android.style.layers.RasterLayer

/**
 * One map look per app theme, from docs/design.md: gray, low-contrast tiles laid thinly over the page colour,
 * so the map reads as oat in the light theme and cocoa in the dark one, with brick pins on top.
 * [darkest] and [lightest] are the brightness range the tiles are squeezed into.
 */
internal data class MapRecipe(
    val canvas: Color,
    val darkest: Float,
    val lightest: Float,
    val contrast: Float,
    val opacity: Float,
    val isDark: Boolean,
    val pin: Color,
    val pinHalo: Color,
    val selectedPin: Color,
    val attributionTint: Color,
) {
    // The style JSON takes the canvas as a CSS hex colour.
    val canvasHex: String get() = "#%06X".format(canvas.toArgb() and 0xFFFFFF)
}

internal object MapLook {
    const val MIN_ZOOM = 12.0

    private const val RASTER_SATURATION = -1f

    // Circle radii are in dp. 11 dp gives the 22 dp pin; taps are caught 24 dp around it (a 48 dp target).
    const val PIN_RADIUS = 11f
    const val SELECTED_PIN_RADIUS = PIN_RADIUS * 1.3f
    // Places from the map search are a size smaller than the user's own tasks (#38), so size tells them apart in gray too.
    const val PLACE_PIN_RADIUS = PIN_RADIUS * 0.8f
    const val PIN_HALO_WIDTH = 2.5f
    const val COMPLETED_RING_WIDTH = 3f
    // The pictogram inside a pin, in dp: it leaves a ring of pin colour around it.
    const val PICTOGRAM_SIZE = 14f
    const val USER_DOT_RADIUS = 6f
    const val USER_HALO_RADIUS = 16f
    const val USER_HALO_OPACITY = 0.2f

    // Light: streets as faint gray lines on oat; the deep brick pin with an oat halo stands out on it.
    val light = MapRecipe(
        canvas = MapCanvasLight,
        darkest = 0.45f,
        lightest = 1f,
        contrast = -0.2f,
        opacity = 0.6f,
        isDark = false,
        pin = ClayLight,
        pinHalo = MapCanvasLight,
        selectedPin = OnClayContainerLight,
        attributionTint = OnSandVariant,
    )

    // Dark: the same map, its light and dark swapped, on cocoa; the soft brick pin glows on it.
    val dark = MapRecipe(
        canvas = MapCanvas,
        darkest = 0.08f,
        lightest = 0.6f,
        contrast = -0.2f,
        opacity = 0.8f,
        isDark = true,
        pin = ClayDark,
        pinHalo = OnClayDark,
        selectedPin = MapPinSelected,
        attributionTint = OnCocoaVariant,
    )

    fun recipe(darkTheme: Boolean): MapRecipe = if (darkTheme) dark else light

    /**
     * OpenStreetMap tiles are light and Azure's are dark, so when the tiles and the theme differ the brightness
     * range is flipped (min above max inverts the image). The same recipe then fits both sources.
     */
    fun applyBaseLook(style: Style, recipe: MapRecipe, source: AzureMapsConfig.TileSource) {
        val tilesAreDark = source == AzureMapsConfig.TileSource.AZURE
        val invert = tilesAreDark != recipe.isDark
        val min = if (invert) recipe.lightest else recipe.darkest
        val max = if (invert) recipe.darkest else recipe.lightest
        style.getLayerAs<RasterLayer>(AzureMapsConfig.BASE_LAYER_ID)?.setProperties(
            rasterSaturation(RASTER_SATURATION),
            rasterContrast(recipe.contrast),
            rasterBrightnessMin(min),
            rasterBrightnessMax(max),
            rasterOpacity(recipe.opacity),
        )
    }
}
