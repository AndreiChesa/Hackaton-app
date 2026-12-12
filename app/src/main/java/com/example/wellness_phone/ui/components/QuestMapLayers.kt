package com.example.wellness_phone.ui.components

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
    private const val PROP_PLACE = "place"

    fun install(style: Style) {
        style.addSource(GeoJsonSource(QUEST_SOURCE))
        style.addSource(GeoJsonSource(USER_SOURCE))
        // The user's position sits below the pins so it never hides the place they are at.
        addUserLayers(style)
        addPinLayer(style)
    }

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

    // Filled clay = to do, hollow clay ring = done, small dark dot = a place from the map search (#38),
    // larger off-white = selected: size and fill tell them apart in gray too.
    private fun addPinLayer(style: Style) {
        val selected = toBool(get(PROP_SELECTED))
        val completedOnly = all(toBool(get(PROP_COMPLETED)), not(selected))
        val placeOnly = all(toBool(get(PROP_PLACE)), not(selected))
        style.addLayer(
            CircleLayer(QUEST_PIN_LAYER, QUEST_SOURCE).withProperties(
                circleRadius(
                    switchCase(
                        selected, literal(MapLook.SELECTED_PIN_RADIUS),
                        placeOnly, literal(MapLook.PLACE_PIN_RADIUS),
                        literal(MapLook.PIN_RADIUS),
                    ),
                ),
                circleColor(pinFill(selected, completedOnly, placeOnly)),
                circleStrokeWidth(switchCase(completedOnly, literal(MapLook.COMPLETED_RING_WIDTH), literal(MapLook.PIN_HALO_WIDTH))),
                circleStrokeColor(switchCase(completedOnly, color(MapLook.pin), color(MapLook.pinHalo))),
            ),
        )
    }

    private fun pinFill(selected: Expression, completedOnly: Expression, placeOnly: Expression): Expression = switchCase(
        selected, color(MapLook.selectedPin),
        completedOnly, color(MapLook.pinHalo),
        placeOnly, color(MapLook.placeFill),
        color(MapLook.pin),
    )

    fun updateQuests(style: Style, quests: List<Quest>, selectedQuestId: String?) {
        // Later features draw on top, so places go first and never hide the user's own tasks.
        val features = quests.sortedBy { it.category == null }.map { quest ->
            Feature.fromGeometry(Point.fromLngLat(quest.longitude, quest.latitude)).apply {
                addStringProperty(PROP_ID, quest.id)
                addBooleanProperty(PROP_COMPLETED, quest.isCompleted)
                addBooleanProperty(PROP_SELECTED, quest.id == selectedQuestId)
                addBooleanProperty(PROP_PLACE, quest.category != null)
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
