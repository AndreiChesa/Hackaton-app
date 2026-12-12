package com.example.wellness_phone.ui.components

import androidx.compose.ui.graphics.toArgb
import com.example.wellness_phone.data.model.GeoPoint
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
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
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
    private const val PROP_COMPLETED = "completed"
    private const val PROP_SELECTED = "selected"

    fun install(style: Style, recipe: MapRecipe) {
        style.addSource(GeoJsonSource(QUEST_SOURCE))
        style.addSource(GeoJsonSource(USER_SOURCE))
        // The user's position sits below the pins so it never hides the place they are at.
        addUserLayers(style, recipe)
        addPinLayer(style, recipe)
    }

    private fun addUserLayers(style: Style, recipe: MapRecipe) {
        style.addLayer(
            CircleLayer(USER_HALO_LAYER, USER_SOURCE).withProperties(
                circleRadius(MapLook.USER_HALO_RADIUS),
                circleColor(recipe.selectedPin.toArgb()),
                circleOpacity(MapLook.USER_HALO_OPACITY),
            ),
        )
        style.addLayer(
            CircleLayer(USER_DOT_LAYER, USER_SOURCE).withProperties(
                circleRadius(MapLook.USER_DOT_RADIUS),
                circleColor(recipe.selectedPin.toArgb()),
                circleStrokeWidth(MapLook.PIN_HALO_WIDTH),
                circleStrokeColor(recipe.pinHalo.toArgb()),
            ),
        )
    }

    // Filled brick = to do, hollow brick ring = done, larger and in the selected colour = selected: the shape tells them apart in gray too.
    private fun addPinLayer(style: Style, recipe: MapRecipe) {
        val selected = toBool(get(PROP_SELECTED))
        val completedOnly = all(toBool(get(PROP_COMPLETED)), not(selected))
        style.addLayer(
            CircleLayer(QUEST_PIN_LAYER, QUEST_SOURCE).withProperties(
                circleRadius(switchCase(selected, literal(MapLook.SELECTED_PIN_RADIUS), literal(MapLook.PIN_RADIUS))),
                circleColor(pinFill(selected, completedOnly, recipe)),
                circleStrokeWidth(switchCase(completedOnly, literal(MapLook.COMPLETED_RING_WIDTH), literal(MapLook.PIN_HALO_WIDTH))),
                circleStrokeColor(switchCase(completedOnly, color(recipe.pin.toArgb()), color(recipe.pinHalo.toArgb()))),
            ),
        )
    }

    private fun pinFill(selected: Expression, completedOnly: Expression, recipe: MapRecipe): Expression = switchCase(
        selected, color(recipe.selectedPin.toArgb()),
        completedOnly, color(recipe.pinHalo.toArgb()),
        color(recipe.pin.toArgb()),
    )

    fun updateQuests(style: Style, quests: List<Quest>, selectedQuestId: String?) {
        val features = quests.map { quest ->
            Feature.fromGeometry(Point.fromLngLat(quest.longitude, quest.latitude)).apply {
                addStringProperty(PROP_ID, quest.id)
                addBooleanProperty(PROP_COMPLETED, quest.isCompleted)
                addBooleanProperty(PROP_SELECTED, quest.id == selectedQuestId)
            }
        }
        style.getSourceAs<GeoJsonSource>(QUEST_SOURCE)?.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    fun updateUserLocation(style: Style, location: GeoPoint?) {
        val features = listOfNotNull(
            location?.let { Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude)) },
        )
        style.getSourceAs<GeoJsonSource>(USER_SOURCE)?.setGeoJson(FeatureCollection.fromFeatures(features))
    }
}
