package com.example.wellness_phone.ui.components

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.wellness_phone.R
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.PlaceCategory
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.viewmodel.USER_TASK_PIN_PREFIX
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
    private const val PROP_PLACE = "place"

    // The images live in the style, so they are added again whenever a style is installed (a theme change recreates the map).
    fun install(style: Style, recipe: MapRecipe, context: Context) {
        style.addSource(GeoJsonSource(QUEST_SOURCE))
        style.addSource(GeoJsonSource(USER_SOURCE))
        addPictogramImages(style, recipe, context)
        // The user's position sits below the pins so it never hides the place they are at.
        addUserLayers(style, recipe)
        addPinLayer(style, recipe)
        addPictogramLayer(style)
    }

    // Tinted once per recipe for contrast on the pin fill. In both themes the halo colour contrasts with the to-do and
    // selected fills, and the pin colour with the halo-coloured fill of a done ring.
    private fun addPictogramImages(style: Style, recipe: MapRecipe, context: Context) {
        val onFill = recipe.pinHalo.toArgb()
        PlaceCategory.entries.forEach { style.addImage(pictogramImage(it), pictogramBitmap(context, it.pictogram(), onFill)) }
        style.addImage(DONE_ON_RING_IMAGE, pictogramBitmap(context, R.drawable.ic_place_done, recipe.pin.toArgb()))
        style.addImage(DONE_ON_SELECTED_IMAGE, pictogramBitmap(context, R.drawable.ic_place_done, onFill))
    }

    private fun pictogramBitmap(context: Context, @DrawableRes drawableRes: Int, tint: Int): Bitmap {
        val sizePx = (MapLook.PICTOGRAM_SIZE * context.resources.displayMetrics.density).toInt()
        val drawable = checkNotNull(ContextCompat.getDrawable(context, drawableRes)).mutate()
        drawable.setTint(tint)
        return drawable.toBitmap(sizePx, sizePx)
    }

    private fun pictogramImage(category: PlaceCategory) = "pictogram-${category.name.lowercase()}"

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
                circleColor(pinFill(selected, completedOnly, recipe)),
                circleStrokeWidth(switchCase(completedOnly, literal(MapLook.COMPLETED_RING_WIDTH), literal(MapLook.PIN_HALO_WIDTH))),
                circleStrokeColor(switchCase(completedOnly, color(recipe.pin.toArgb()), color(recipe.pinHalo.toArgb()))),
            ),
        )
    }

    // A done place shows a check instead of its pictogram, on top of the hollow ring: shape again, not only colour.
    private fun addPictogramLayer(style: Style) {
        val selected = toBool(get(PROP_SELECTED))
        val placeOnly = all(toBool(get(PROP_PLACE)), not(selected))
        style.addLayer(
            SymbolLayer(PICTOGRAM_LAYER, QUEST_SOURCE).withProperties(
                iconImage(get(PROP_PICTOGRAM)),
                iconSize(
                    switchCase(
                        selected, literal(MapLook.SELECTED_PIN_RADIUS / MapLook.PIN_RADIUS),
                        placeOnly, literal(MapLook.PLACE_PIN_RADIUS / MapLook.PIN_RADIUS),
                        literal(1f),
                    ),
                ),
                iconAllowOverlap(true),
                iconIgnorePlacement(true),
            ),
        )
    }

    private fun pinFill(selected: Expression, completedOnly: Expression, recipe: MapRecipe): Expression = switchCase(
        selected, color(recipe.selectedPin.toArgb()),
        completedOnly, color(recipe.pinHalo.toArgb()),
        color(recipe.pin.toArgb()),
    )

    fun updateQuests(style: Style, quests: List<Quest>, selectedQuestId: String?) {
        // Later features draw on top, so places go first and never hide the user's own tasks.
        val features = quests.sortedBy { it.id.startsWith(USER_TASK_PIN_PREFIX) }.map { quest ->
            Feature.fromGeometry(Point.fromLngLat(quest.longitude, quest.latitude)).apply {
                addStringProperty(PROP_ID, quest.id)
                addBooleanProperty(PROP_COMPLETED, quest.isCompleted)
                addBooleanProperty(PROP_SELECTED, quest.id == selectedQuestId)
                addBooleanProperty(PROP_PLACE, !quest.id.startsWith(USER_TASK_PIN_PREFIX))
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
