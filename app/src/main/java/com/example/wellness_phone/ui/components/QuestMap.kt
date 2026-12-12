package com.example.wellness_phone.ui.components

import android.content.Context
import android.graphics.RectF
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.wellness_phone.data.model.GeoPoint
import com.example.wellness_phone.data.model.Quest
import com.example.wellness_phone.data.remote.AzureMapsConfig
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.maps.UiSettings
import org.maplibre.android.module.http.HttpRequestUtil

/** Default centre until the places load: central Cluj. */
val ClujCenter = GeoPoint(46.7660, 23.5900)

// MapLibre zoom is based on 512 px tiles: 12.4 here is about zoom 13.4 on the classic 256 px grid.
private const val DEFAULT_ZOOM = 12.4
private const val RECENTER_ZOOM = 15.5
private const val SINGLE_QUEST_ZOOM = 14.5
private const val CAMERA_ANIMATION_MS = 800
private val ATTRIBUTION_TOP = 72.dp

/**
 * Lets the UI move the camera (the My location button, a task from the list) without holding the map.
 * A request made before the map is ready is applied as soon as the map loads.
 */
@Stable
class QuestMapState {
    private var pendingTarget: Pair<GeoPoint, Double>? = null

    /** The camera was already fitted to the places or moved on purpose: don't move it automatically again. */
    private var hasPositionedCamera = false

    internal var map: MapLibreMap? = null
        set(value) {
            field = value
            val pending = pendingTarget
            if (value != null && pending != null) {
                value.cameraPosition = CameraPosition.Builder()
                    .target(LatLng(pending.first.latitude, pending.first.longitude))
                    .zoom(pending.second)
                    .build()
                pendingTarget = null
            }
        }

    /**
     * Fits all places on screen the first time they load. It does not repeat on a tab change or a
     * completion, so it never takes the camera away from the user.
     */
    internal fun fitToQuestsOnce(quests: List<Quest>, paddingPx: Padding) {
        val current = map ?: return
        if (hasPositionedCamera || quests.isEmpty()) return
        hasPositionedCamera = true

        val points = quests.map { LatLng(it.latitude, it.longitude) }
        val update = if (points.distinct().size == 1) {
            CameraUpdateFactory.newLatLngZoom(points.first(), SINGLE_QUEST_ZOOM)
        } else {
            val bounds = LatLngBounds.Builder().includes(points).build()
            CameraUpdateFactory.newLatLngBounds(bounds, paddingPx.left, paddingPx.top, paddingPx.right, paddingPx.bottom)
        }
        current.animateCamera(update, CAMERA_ANIMATION_MS)
    }

    fun animateTo(point: GeoPoint, zoom: Double = RECENTER_ZOOM) {
        hasPositionedCamera = true
        val current = map
        if (current == null) {
            pendingTarget = point to zoom
            return
        }
        current.animateCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(point.latitude, point.longitude), zoom),
            CAMERA_ANIMATION_MS,
        )
    }
}

/** Padding in pixels kept free when the camera fits the places. */
internal data class Padding(val left: Int, val top: Int, val right: Int, val bottom: Int)

@Composable
fun rememberQuestMapState(): QuestMapState = remember { QuestMapState() }

/** MapLibre map in the app theme's look (Azure Maps, or OpenStreetMap without a key), place pins and the user's position. */
@Composable
fun QuestMap(
    quests: List<Quest>,
    selectedQuestId: String?,
    userLocation: GeoPoint?,
    subscriptionKey: String,
    mapState: QuestMapState,
    onQuestClick: (String) -> Unit,
    onMapLongPress: (GeoPoint) -> Unit,
    onCameraIdle: (center: GeoPoint) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mapView = rememberMapViewWithLifecycle(subscriptionKey)
    // Read once with the map: a theme change recreates the activity, and with it the map.
    val recipe = MapLook.recipe(isSystemInDarkTheme())
    val density = LocalDensity.current
    val safeInsets = WindowInsets.safeDrawing
    val currentOnQuestClick by rememberUpdatedState(onQuestClick)
    val currentOnMapLongPress by rememberUpdatedState(onMapLongPress)
    val currentOnCameraIdle by rememberUpdatedState(onCameraIdle)
    var style by remember(mapView) { mutableStateOf<Style?>(null) }

    DisposableEffect(mapView) {
        val touchRadius = with(density) { 24.dp.toPx() }

        mapView.getMapAsync { map ->
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(ClujCenter.latitude, ClujCenter.longitude))
                .zoom(DEFAULT_ZOOM)
                .build()
            mapState.map = map // after centring on Cluj, so a pending request wins
            map.setMinZoomPreference(MapLook.MIN_ZOOM)
            map.uiSettings.apply {
                isLogoEnabled = false
                isTiltGesturesEnabled = false
                attributionGravity = Gravity.TOP or Gravity.END
                setAttributionTintColor(recipe.attributionTint.toArgb())
            }
            val source = AzureMapsConfig.tileSourceFor(subscriptionKey)
            map.setStyle(Style.Builder().fromJson(AzureMapsConfig.darkStyleJson(recipe.canvasHex, source))) { loaded ->
                MapLook.applyBaseLook(loaded, recipe, source)
                QuestMapLayers.install(loaded, recipe, mapView.context)
                style = loaded
            }
            map.addOnMapClickListener { latLng ->
                val point = map.projection.toScreenLocation(latLng)
                val box = RectF(point.x - touchRadius, point.y - touchRadius, point.x + touchRadius, point.y + touchRadius)
                val questId = map
                    .queryRenderedFeatures(box, QuestMapLayers.QUEST_PIN_LAYER)
                    .firstOrNull { it.hasProperty(QuestMapLayers.PROP_ID) }
                    ?.getStringProperty(QuestMapLayers.PROP_ID)
                questId?.let(currentOnQuestClick)
                questId != null
            }
            map.addOnCameraIdleListener {
                map.cameraPosition.target?.let { currentOnCameraIdle(GeoPoint(it.latitude, it.longitude)) }
            }
            map.addOnMapLongClickListener { latLng ->
                currentOnMapLongPress(GeoPoint(latLng.latitude, latLng.longitude))
                true
            }
        }
        onDispose { mapState.map = null }
    }

    LaunchedEffect(style, quests, selectedQuestId) {
        style?.let { QuestMapLayers.updateQuests(it, quests, selectedQuestId) }
    }
    LaunchedEffect(style, quests.isNotEmpty()) {
        if (style != null) {
            val padding = with(density) {
                // Top: status bar inset plus the badge and banner; bottom: the My location button.
                Padding(
                    left = 48.dp.roundToPx(),
                    top = safeInsets.getTop(density) + 150.dp.roundToPx(),
                    right = 48.dp.roundToPx(),
                    bottom = 110.dp.roundToPx(),
                )
            }
            mapState.fitToQuestsOnce(quests, padding)
        }
    }
    // The top inset is often still 0 when the map is created, so the top controls are placed again once it is known.
    val topInset = safeInsets.getTop(density)
    LaunchedEffect(style, topInset) {
        mapState.map?.uiSettings?.let { placeTopControls(it, topInset, density) }
    }
    LaunchedEffect(style, userLocation) {
        style?.let { QuestMapLayers.updateUserLocation(it, userLocation) }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

// Attribution sits top right under the chip row, so the place sheet and the My location button never cover it.
private fun placeTopControls(settings: UiSettings, topInset: Int, density: Density) {
    val margin = with(density) { 16.dp.roundToPx() }
    val attributionTop = topInset + with(density) { ATTRIBUTION_TOP.roundToPx() }
    settings.setAttributionMargins(0, attributionTop, margin, 0)
    settings.setCompassMargins(0, attributionTop + margin * 3, margin, 0)
}

// The map sits in the swipeable tab pager: a drag that starts on the map pans the map, so the pager is asked to let go.
private class PagerSafeMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : MapView(context, attrs) {
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) parent?.requestDisallowInterceptTouchEvent(true)
        return super.dispatchTouchEvent(event)
    }
}

/**
 * Creates the MapView and forwards lifecycle events to it (onCreate/onStart/onResume/onPause/
 * onStop/onDestroy). When it leaves the composition, the MapView is stopped and destroyed exactly once.
 */
@Composable
private fun rememberMapViewWithLifecycle(subscriptionKey: String): MapView {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        HttpRequestUtil.setOkHttpClient(AzureMapsConfig.createHttpClient(subscriptionKey))
        PagerSafeMapView(context)
    }

    DisposableEffect(mapView) {
        var created = false
        var started = false
        var resumed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> if (!created) { mapView.onCreate(null); created = true }
                Lifecycle.Event.ON_START -> { mapView.onStart(); started = true }
                Lifecycle.Event.ON_RESUME -> { mapView.onResume(); resumed = true }
                Lifecycle.Event.ON_PAUSE -> { mapView.onPause(); resumed = false }
                Lifecycle.Event.ON_STOP -> { mapView.onStop(); started = false }
                else -> Unit // ON_DESTROY is handled in onDispose so it never runs twice
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (resumed) mapView.onPause()
            if (started) mapView.onStop()
            if (created) mapView.onDestroy()
        }
    }
    return mapView
}
