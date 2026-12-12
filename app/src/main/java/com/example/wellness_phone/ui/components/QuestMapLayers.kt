package com.example.wellness_phone.ui.components

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.wellness_phone.R
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.PlaceCategory
import com.example.wellness_phone.data.model.Quest
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.expressions.Expression.all
import org.maplibre.android.style.expressions.Expression.color
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.style.expressions.Expression.not
import org.maplibre.android.style.expressions.Expression.switchCase
import org.maplibre.android.style.expressions.Expression.toBool
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/** MapLibre layers for the place pins and the user's position. Colours and sizes come from [MapLook]. */
internal object QuestMapLayers {

    const val QUEST_PIN_LAYER = "quest-pin"
    const val PROP_ID = "id"

    private const val QUEST_SOURCE = "quests"
    private const val USER_SOURCE = "user-location"
    private const val USER_HALO_LAYER = "user-halo"
    private const val USER_DOT_LAYER = "user-dot"
    private const val PICTOGRAM_LAYER = "quest-pictogram"
    private const val DONE_ON_RING_IMAGE = "pictogram-done-ring"
    private const val DONE_ON_SELECTED_IMAGE = "pictogram-done-selected"
    private const val PROP_COMPLETED = "completed"
    private const val PROP_SELECTED = "selected"
    private const val PROP_PICTOGRAM = "pictogram"

    fun install(style: Style, context: Context) {
        style.addSource(GeoJsonSource(QUEST_SOURCE))
        style.addSource(GeoJsonSource(USER_SOURCE))
        addPictogramImages(style, context)
        // The user's position sits below the pins so it never hides the place they are at.
        addUserLayers(style)
        addPinLayer(style)
        addPictogramLayer(style)
    }

    // Tinted once here for contrast on the pin fill: dark on the soft pin, light on the dark fill of a done ring.
    private fun addPictogramImages(style: Style, context: Context) {
        PlaceCategory.entries.forEach { style.addImage(pictogramImage(it), pictogramBitmap(context, it.pictogram(), MapLook.pinHalo)) }
        style.addImage(DONE_ON_RING_IMAGE, pictogramBitmap(context, R.drawable.ic_place_done, MapLook.pin))
        style.addImage(DONE_ON_SELECTED_IMAGE, pictogramBitmap(context, R.drawable.ic_place_done, MapLook.pinHalo))
    }

    private fun pictogramBitmap(context: Context, @DrawableRes drawableRes: Int, tint: Int): Bitmap {
        val sizePx = (MapLook.PICTOGRAM_SIZE * context.resources.displayMetrics.density).toInt()
        val drawable = checkNotNull(ContextCompat.getDrawable(context, drawableRes)).mutate()
        drawable.setTint(tint)
        return drawable.toBitmap(sizePx, sizePx)
    }

    private fun pictogramImage(category: PlaceCategory) = "pictogram-${category.name.lowercase()}"

    private fun addUserLayers(style: Style) {
        style.addLayer(
            CircleLayer(USER_HALO_LAYER, USER_SOURCE).withProperties(
                circleRadius(MapLook.USER_HALO_RADIUS),
                circleColor(MapLook.selectedPin),
                circleOpacity(MapLook.USER_HALO_OPACITY),
            ),
        )
        style.addLayer(
            CircleLayer(USER_DOT_LAYER, USER_SOURCE).withProperties(
                circleRadius(MapLook.USER_DOT_RADIUS),
                circleColor(MapLook.selectedPin),
                circleStrokeWidth(MapLook.PIN_HALO_WIDTH),
                circleStrokeColor(MapLook.pinHalo),
            ),
        )
    }

    // Filled sage = to do, hollow sage ring = done, larger off-white = selected: the shape tells them apart in gray too.
    private fun addPinLayer(style: Style) {
        val selected = toBool(get(PROP_SELECTED))
        val completedOnly = all(toBool(get(PROP_COMPLETED)), not(selected))
        style.addLayer(
            CircleLayer(QUEST_PIN_LAYER, QUEST_SOURCE).withProperties(
                circleRadius(switchCase(selected, literal(MapLook.SELECTED_PIN_RADIUS), literal(MapLook.PIN_RADIUS))),
                circleColor(pinFill(selected, completedOnly)),
                circleStrokeWidth(switchCase(completedOnly, literal(MapLook.COMPLETED_RING_WIDTH), literal(MapLook.PIN_HALO_WIDTH))),
                circleStrokeColor(switchCase(completedOnly, color(MapLook.pin), color(MapLook.pinHalo))),
            ),
        )
    }

    // A done place shows a check instead of its pictogram, on top of the hollow ring: shape again, not only colour.
    private fun addPictogramLayer(style: Style) {
        val selected = toBool(get(PROP_SELECTED))
        style.addLayer(
            SymbolLayer(PICTOGRAM_LAYER, QUEST_SOURCE).withProperties(
                iconImage(get(PROP_PICTOGRAM)),
                iconSize(switchCase(selected, literal(MapLook.SELECTED_PIN_RADIUS / MapLook.PIN_RADIUS), literal(1f))),
                iconAllowOverlap(true),
                iconIgnorePlacement(true),
            ),
        )
    }

    private fun pinFill(selected: Expression, completedOnly: Expression): Expression = switchCase(
        selected, color(MapLook.selectedPin),
        completedOnly, color(MapLook.pinHalo),
        color(MapLook.pin),
    )

    fun updateQuests(style: Style, quests: List<Quest>, selectedQuestId: String?) {
        val features = quests.map { quest ->
            Feature.fromGeometry(Point.fromLngLat(quest.longitude, quest.latitude)).apply {
                addStringProperty(PROP_ID, quest.id)
                addBooleanProperty(PROP_COMPLETED, quest.isCompleted)
                addBooleanProperty(PROP_SELECTED, quest.id == selectedQuestId)
                addStringProperty(PROP_PICTOGRAM, pictogramImageFor(quest, selected = quest.id == selectedQuestId))
            }
        }
        style.getSourceAs<GeoJsonSource>(QUEST_SOURCE)?.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    private fun pictogramImageFor(quest: Quest, selected: Boolean): String = when {
        !quest.isCompleted -> pictogramImage(quest.category)
        selected -> DONE_ON_SELECTED_IMAGE
        else -> DONE_ON_RING_IMAGE
    }

    fun updateUserLocation(style: Style, location: GeoPoint?) {
        val features = listOfNotNull(
            location?.let { Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude)) },
        )
        style.getSourceAs<GeoJsonSource>(USER_SOURCE)?.setGeoJson(FeatureCollection.fromFeatures(features))
    }
}
