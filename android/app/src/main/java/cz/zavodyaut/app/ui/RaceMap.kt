package cz.zavodyaut.app.ui

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cz.zavodyaut.app.model.RaceEvent
import cz.zavodyaut.app.model.hex
import cz.zavodyaut.app.model.showsPlaceName
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/**
 * Vector map with OpenFreeMap tiles (OpenStreetMap data, free, no key) like the web
 * (web/src/basemap.ts): Liberty in light mode, Dark in dark mode.
 */
object Basemap {
    fun style(dark: Boolean) =
        if (dark) "https://tiles.openfreemap.org/styles/dark" else "https://tiles.openfreemap.org/styles/liberty"

    /** Centre of Czechia. */
    val czechia = LatLng(49.8, 15.47)
}

private const val SOURCE = "races"
private const val LAYER = "race-dots"
private const val SELECTED_LAYER = "race-selected"

private fun features(events: List<RaceEvent>): FeatureCollection =
    FeatureCollection.fromFeatures(
        events.mapNotNull { e ->
            val lat = e.lat ?: return@mapNotNull null
            val lng = e.lng ?: return@mapNotNull null
            Feature.fromGeometry(Point.fromLngLat(lng, lat)).apply {
                addStringProperty("id", e.id)
                addStringProperty("color", e.discipline.hex)
            }
        },
    )

/**
 * Races as coloured dots (discipline colour), drawn by MapLibre as one layer.
 * Tapping a dot reports its race id (null = tapped beside the dots).
 * `interactive = false`: a small preview in the detail, no gestures, centred on the one race.
 */
@SuppressLint("MissingPermission")
@Composable
fun RaceMap(
    events: List<RaceEvent>,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    selected: String? = null,
    onSelect: (String?) -> Unit = {},
) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val select by rememberUpdatedState(onSelect)
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    val view = remember {
        MapLibre.getInstance(context)
        MapView(context).apply { onCreate(Bundle()) }
    }

    DisposableEffect(lifecycle, view) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> view.onStart()
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                Lifecycle.Event.ON_STOP -> view.onStop()
                else -> {}
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) view.onStart()
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) view.onResume()
        onDispose {
            lifecycle.removeObserver(observer)
            view.onPause()
            view.onStop()
            view.onDestroy()
        }
    }

    LaunchedEffect(view) {
        view.getMapAsync { m ->
            m.uiSettings.isRotateGesturesEnabled = false
            m.uiSettings.isTiltGesturesEnabled = false
            m.uiSettings.isCompassEnabled = false
            if (!interactive) {
                m.uiSettings.setAllGesturesEnabled(false)
                m.uiSettings.isLogoEnabled = false
                m.uiSettings.isAttributionEnabled = false
            }
            m.cameraPosition = CameraPosition.Builder().target(Basemap.czechia).zoom(5.9).build()
            m.addOnMapClickListener { point ->
                val screen = m.projection.toScreenLocation(point)
                val hit = m.queryRenderedFeatures(screen, LAYER).firstOrNull()
                    // A finger is wider than a dot: look around the tap too.
                    ?: m.queryRenderedFeatures(
                        android.graphics.RectF(screen.x - 24, screen.y - 24, screen.x + 24, screen.y + 24), LAYER,
                    ).firstOrNull()
                select(hit?.getStringProperty("id"))
                hit != null
            }
            map = m
        }
    }

    // Style follows light/dark mode.
    LaunchedEffect(map, dark) {
        val m = map ?: return@LaunchedEffect
        style = null
        m.setStyle(Style.Builder().fromUri(Basemap.style(dark))) { s ->
            czechLabels(s)
            s.addSource(GeoJsonSource(SOURCE, features(events)))
            s.addLayer(
                CircleLayer(SELECTED_LAYER, SOURCE).withProperties(
                    PropertyFactory.circleRadius(19f),
                    PropertyFactory.circleColor(Expression.get("color")),
                    PropertyFactory.circleOpacity(0.3f),
                ).withFilter(Expression.eq(Expression.get("id"), Expression.literal(selected ?: ""))),
            )
            s.addLayer(
                CircleLayer(LAYER, SOURCE).withProperties(
                    PropertyFactory.circleRadius(if (interactive) 9f else 11f),
                    PropertyFactory.circleColor(Expression.get("color")),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                    PropertyFactory.circleStrokeWidth(3f),
                ),
            )
            style = s
        }
    }

    // New data or a new selection: update the source, keep the camera.
    LaunchedEffect(style, events, selected) {
        val s = style ?: return@LaunchedEffect
        (s.getSource(SOURCE) as? GeoJsonSource)?.setGeoJson(features(events))
        (s.getLayer(SELECTED_LAYER) as? CircleLayer)?.setFilter(Expression.eq(Expression.get("id"), Expression.literal(selected ?: "")))
        if (!interactive) {
            events.firstOrNull { it.lat != null && it.lng != null }?.let { e ->
                map?.cameraPosition = CameraPosition.Builder().target(LatLng(e.lat!!, e.lng!!)).zoom(11.0).build()
            }
        }
    }

    // A selected race is brought into view.
    LaunchedEffect(map, selected) {
        val m = map ?: return@LaunchedEffect
        val e = events.firstOrNull { it.id == selected && it.lat != null && it.lng != null } ?: return@LaunchedEffect
        if (interactive) m.animateCamera(CameraUpdateFactory.newLatLng(LatLng(e.lat!!, e.lng!!)), 450)
    }

    AndroidView(factory = { view }, modifier = modifier)
}

/** Place names in Czech ("Praha", "Česko"), the local name where no Czech one exists. */
private fun czechLabels(style: Style) {
    val czech = Expression.coalesce(Expression.get("name:cs"), Expression.get("name:latin"), Expression.get("name"))
    for (layer in style.layers) {
        if (layer !is SymbolLayer) continue
        if (!showsPlaceName(layer.textField.expression?.toString())) continue
        layer.setProperties(PropertyFactory.textField(czech))
    }
}
