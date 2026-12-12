package com.example.wellness_phone.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.ui.theme.NeonCyan
import com.example.wellness_phone.ui.theme.NeonGreen
import com.example.wellness_phone.ui.theme.NeonMagenta
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.color
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.style.expressions.Expression.switchCase
import org.maplibre.android.style.expressions.Expression.toBool
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleBlur
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/** Straturile MapLibre pentru pin-urile de quest și poziția utilizatorului (stil neon). */
internal object QuestMapLayers {

    const val QUEST_PIN_LAYER = "quest-pin"
    const val QUEST_GLOW_LAYER = "quest-glow"
    const val PROP_ID = "id"

    private const val QUEST_SOURCE = "quests"
    private const val USER_SOURCE = "user-location"
    private const val USER_GLOW_LAYER = "user-glow"
    private const val USER_DOT_LAYER = "user-dot"
    private const val PROP_COMPLETED = "completed"
    private const val PROP_SELECTED = "selected"

    fun install(style: Style) {
        style.addSource(GeoJsonSource(QUEST_SOURCE))
        style.addSource(GeoJsonSource(USER_SOURCE))

        val completed = toBool(get(PROP_COMPLETED))
        val selected = toBool(get(PROP_SELECTED))
        // Cyan pentru quest-urile active, verde stins pentru cele completate.
        val questColor = switchCase(completed, color(NeonGreen.argb), color(NeonCyan.argb))

        // Poziția utilizatorului stă sub pin-uri, ca să nu ascundă quest-ul la care se află.
        style.addLayer(
            CircleLayer(USER_GLOW_LAYER, USER_SOURCE).withProperties(
                circleRadius(22f),
                circleColor(NeonMagenta.argb),
                circleOpacity(0.3f),
                circleBlur(1f),
            ),
        )
        style.addLayer(
            CircleLayer(USER_DOT_LAYER, USER_SOURCE).withProperties(
                circleRadius(7f),
                circleColor(NeonMagenta.argb),
                circleStrokeWidth(2.5f),
                circleStrokeColor(Color.White.argb),
            ),
        )
        style.addLayer(
            CircleLayer(QUEST_GLOW_LAYER, QUEST_SOURCE).withProperties(
                circleRadius(switchCase(selected, literal(30f), literal(20f))),
                circleColor(questColor),
                circleOpacity(switchCase(completed, literal(0.12f), literal(0.35f))),
                circleBlur(0.9f),
            ),
        )
        style.addLayer(
            CircleLayer(QUEST_PIN_LAYER, QUEST_SOURCE).withProperties(
                circleRadius(switchCase(selected, literal(11f), literal(8f))),
                circleColor(questColor),
                circleOpacity(switchCase(completed, literal(0.5f), literal(1f))),
                circleStrokeWidth(2f),
                circleStrokeColor(switchCase(selected, color(NeonMagenta.argb), color(Color.White.argb))),
            ),
        )
    }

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

    private val Color.argb: Int get() = toArgb()
}
