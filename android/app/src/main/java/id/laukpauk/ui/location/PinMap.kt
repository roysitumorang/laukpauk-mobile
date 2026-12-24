package id.laukpauk.ui.location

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
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

private const val ZOOM = 16f

/** The map with a marker at [position], where the camera goes; [start] until there is one. */
@Composable
fun PinMap(
    position: PinnedPosition?,
    start: LatLng,
    onLongClick: (LatLng) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = rememberMapView()
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    var map by remember { mutableStateOf<GoogleMap?>(null) }
    LaunchedEffect(view) {
        view.getMapAsync {
            it.setOnMapLongClickListener { point -> currentOnLongClick(point) }
            map = it
        }
    }
    LaunchedEffect(map, position) {
        val shown = map ?: return@LaunchedEffect
        val point = position?.let { LatLng(it.latitude, it.longitude) }
        shown.clear()
        shown.addMarker(MarkerOptions().position(point ?: start))
        if (point != null) {
            shown.animateCamera(CameraUpdateFactory.newLatLngZoom(point, ZOOM))
        }
    }
    AndroidView({ view }, modifier)
}

/** A MapView that follows the screen's lifecycle, as it asks for. */
@Composable
private fun rememberMapView(): MapView {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val view = remember { MapView(context).apply { onCreate(null) } }
    DisposableEffect(view, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> view.onStart()
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                Lifecycle.Event.ON_STOP -> view.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                view.onPause()
            }
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                view.onStop()
            }
            view.onDestroy()
        }
    }
    return view
}
