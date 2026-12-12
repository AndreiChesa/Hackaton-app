package com.example.wellness_phone.ui.components

import android.graphics.RectF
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import org.maplibre.android.module.http.HttpRequestUtil

/** Centrul implicit, până se încarcă sălile: centrul Clujului. */
val ClujCenter = GeoPoint(46.7660, 23.5900)

// Zoom-ul MapLibre e calculat pe tile-uri de 512 px: 12.4 aici ≈ zoom 13.4 pe grila clasică de 256 px.
private const val DEFAULT_ZOOM = 12.4
private const val RECENTER_ZOOM = 15.5
private const val SINGLE_QUEST_ZOOM = 14.5
private const val CAMERA_ANIMATION_MS = 800

/**
 * Permite UI-ului să miște camera (ex: butonul Recenter, un task din listă) fără să țină referința
 * la hartă. O cerere venită înainte ca harta să fie gata e aplicată imediat ce harta se încarcă.
 */
@Stable
class QuestMapState {
    private var pendingTarget: Pair<GeoPoint, Double>? = null

    /** Camera a fost deja potrivită pe săli sau mutată explicit: nu o mai mutăm automat. */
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
     * La prima încărcare a sălilor, încadrează-le pe toate în ecran. Nu se repetă la schimbarea
     * tab-ului sau la completarea unei săli, ca să nu „fure” camera utilizatorului.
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

/** Marginile (în pixeli) lăsate libere când camera încadrează sălile. */
internal data class Padding(val left: Int, val top: Int, val right: Int, val bottom: Int)

@Composable
fun rememberQuestMapState(): QuestMapState = remember { QuestMapState() }

/** Harta MapLibre cu tile-uri Azure Maps dark, pin-uri de quest și poziția utilizatorului. */
@Composable
fun QuestMap(
    quests: List<Quest>,
    selectedQuestId: String?,
    userLocation: GeoPoint?,
    subscriptionKey: String,
    mapState: QuestMapState,
    onQuestClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mapView = rememberMapViewWithLifecycle(subscriptionKey)
    val density = LocalDensity.current
    val safeInsets = WindowInsets.safeDrawing
    val currentOnQuestClick by rememberUpdatedState(onQuestClick)
    var style by remember(mapView) { mutableStateOf<Style?>(null) }

    DisposableEffect(mapView) {
        val margin = with(density) { 16.dp.roundToPx() }
        val touchRadius = with(density) { 24.dp.toPx() }
        val topInset = safeInsets.getTop(density)

        mapView.getMapAsync { map ->
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(ClujCenter.latitude, ClujCenter.longitude))
                .zoom(DEFAULT_ZOOM)
                .build()
            mapState.map = map // după centrarea pe Cluj, ca o cerere în așteptare să aibă prioritate
            map.uiSettings.apply {
                isLogoEnabled = false
                isTiltGesturesEnabled = false
                // Harta se termină deasupra barei de tab-uri, deci jos e nevoie doar de marginea normală.
                setAttributionMargins(margin, 0, 0, margin)
                setCompassMargins(0, topInset + margin * 4, margin, 0)
            }
            map.setStyle(Style.Builder().fromJson(AzureMapsConfig.darkStyleJson())) { loaded ->
                QuestMapLayers.install(loaded)
                style = loaded
            }
            map.addOnMapClickListener { latLng ->
                val point = map.projection.toScreenLocation(latLng)
                val box = RectF(point.x - touchRadius, point.y - touchRadius, point.x + touchRadius, point.y + touchRadius)
                val questId = map
                    .queryRenderedFeatures(box, QuestMapLayers.QUEST_PIN_LAYER, QuestMapLayers.QUEST_GLOW_LAYER)
                    .firstOrNull { it.hasProperty(QuestMapLayers.PROP_ID) }
                    ?.getStringProperty(QuestMapLayers.PROP_ID)
                questId?.let(currentOnQuestClick)
                questId != null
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
                // Sus: insetul de status + badge-ul și banner-ul; jos: butonul Recenter.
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
    LaunchedEffect(style, userLocation) {
        style?.let { QuestMapLayers.updateUserLocation(it, userLocation) }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

/**
 * Creează MapView-ul și îi transmite evenimentele de lifecycle (onCreate/onStart/onResume/
 * onPause/onStop/onDestroy). La ieșirea din compoziție, MapView-ul e oprit și distrus o singură dată.
 */
@Composable
private fun rememberMapViewWithLifecycle(subscriptionKey: String): MapView {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        HttpRequestUtil.setOkHttpClient(AzureMapsConfig.createHttpClient(subscriptionKey))
        MapView(context)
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
                else -> Unit // ON_DESTROY e tratat în onDispose, ca să nu fie apelat de două ori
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
