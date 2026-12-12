package com.example.wellness_phone.ui.components

import androidx.compose.ui.graphics.toArgb
import com.example.wellness_phone.data.remote.AzureMapsConfig
import com.example.wellness_phone.ui.theme.MapCanvas
import com.example.wellness_phone.ui.theme.MapPinSelected
import com.example.wellness_phone.ui.theme.OnCocoaVariant
import com.example.wellness_phone.ui.theme.OnClayDark
import com.example.wellness_phone.ui.theme.ClayDark
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.PropertyFactory.rasterBrightnessMax
import org.maplibre.android.style.layers.PropertyFactory.rasterContrast
import org.maplibre.android.style.layers.PropertyFactory.rasterOpacity
import org.maplibre.android.style.layers.PropertyFactory.rasterSaturation
import org.maplibre.android.style.layers.RasterLayer

/**
 * The map recipe from docs/design.md in one place: muted grayscale tiles over a warm cocoa canvas and calm sage pins.
 * The map stays dark in both app themes because the tiles are dark; only the sheet and chips follow the theme.
 */
internal object MapLook {
    const val MIN_ZOOM = 12.0

    const val RASTER_SATURATION = -1f
    const val RASTER_CONTRAST = -0.25f
    const val RASTER_BRIGHTNESS_MAX = 0.75f
    const val RASTER_OPACITY = 0.85f

    // Circle radii are in dp. 11 dp gives the 22 dp pin; taps are caught 24 dp around it (a 48 dp target).
    const val PIN_RADIUS = 11f
    const val SELECTED_PIN_RADIUS = PIN_RADIUS * 1.3f
    const val PIN_HALO_WIDTH = 2.5f
    const val COMPLETED_RING_WIDTH = 3f
    // The pictogram inside a pin, in dp: it leaves a ring of pin colour around it.
    const val PICTOGRAM_SIZE = 14f
    const val USER_DOT_RADIUS = 6f
    const val USER_HALO_RADIUS = 16f
    const val USER_HALO_OPACITY = 0.2f

    val pin = ClayDark.toArgb()
    val pinHalo = OnClayDark.toArgb()
    val selectedPin = MapPinSelected.toArgb()
    val attributionTint = OnCocoaVariant.toArgb()

    // The style JSON takes the canvas as a CSS hex colour.
    val canvasHex: String = "#%06X".format(MapCanvas.toArgb() and 0xFFFFFF)

    fun applyBaseLook(style: Style) {
        style.getLayerAs<RasterLayer>(AzureMapsConfig.BASE_LAYER_ID)?.setProperties(
            rasterSaturation(RASTER_SATURATION),
            rasterContrast(RASTER_CONTRAST),
            rasterBrightnessMax(RASTER_BRIGHTNESS_MAX),
            rasterOpacity(RASTER_OPACITY),
        )
    }
}
