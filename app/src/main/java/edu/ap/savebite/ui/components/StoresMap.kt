package edu.ap.savebite.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import edu.ap.savebite.R
import edu.ap.savebite.ui.map.StoreMarker
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

/**
 * OSMDroid map with the customer's location and one marker per store (K4).
 * Separate from [OsmMap], which has one draggable pin for Mijn winkel.
 *
 * @param onStoreClick called with the storeId of the tapped marker
 * @param onMapClick called on a tap next to the markers, e.g. to close the store card
 */
@Composable
fun StoresMap(
    myLocation: GeoPoint,
    stores: List<StoreMarker>,
    onStoreClick: (String) -> Unit,
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val myLocationTitle = stringResource(R.string.map_my_location)
    // The listeners are created once, so always call the latest callbacks
    val currentOnStoreClick by rememberUpdatedState(onStoreClick)
    val currentOnMapClick by rememberUpdatedState(onMapClick)

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(14.0)
            controller.setCenter(myLocation)
            // © OpenStreetMap contributors, required by the OSM tile usage policy
            overlays.add(CopyrightOverlay(context))
            overlays.add(MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                    currentOnMapClick()
                    return true
                }

                override fun longPressHelper(p: GeoPoint) = false
            }))
        }
    }
    val myMarker = remember {
        Marker(mapView).apply {
            title = myLocationTitle
            icon = ContextCompat.getDrawable(context, org.osmdroid.library.R.drawable.person)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            // No info bubble: nothing to do with your own location
            setOnMarkerClickListener { _, _ -> true }
            mapView.overlays.add(this)
        }
    }
    val storeMarkers = remember { mutableListOf<Marker>() }
    // Zoom to the customer and all stores once; later realtime updates keep the zoom the customer chose
    var zoomedToStores by remember { mutableStateOf(false) }

    // Lifecycle of the MapView, as in OsmMap
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        // Runs again on every new list of stores (realtime, K5) and when the chosen location changes
        update = { map ->
            if (myMarker.position != myLocation) {
                myMarker.position = myLocation
                map.controller.setCenter(myLocation)
            }
            map.overlays.removeAll(storeMarkers)
            storeMarkers.clear()
            stores.forEach { store ->
                storeMarkers += Marker(map).apply {
                    position = store.position
                    title = store.storeName
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    // Our own store card instead of the OSMDroid info bubble
                    setOnMarkerClickListener { _, _ ->
                        currentOnStoreClick(store.storeId)
                        true
                    }
                }
            }
            map.overlays.addAll(storeMarkers)
            if (!zoomedToStores && stores.isNotEmpty()) {
                zoomedToStores = true
                val box = BoundingBox.fromGeoPoints(stores.map { it.position } + myLocation)
                // post: the map must have its size before it can fit the box
                map.post {
                    map.zoomToBoundingBox(box, false, 150)
                    // One store next to the customer: do not zoom in to street level
                    if (map.zoomLevelDouble > 16.0) map.controller.setZoom(16.0)
                }
            }
            map.invalidate()
        },
        modifier = modifier
    )
}
