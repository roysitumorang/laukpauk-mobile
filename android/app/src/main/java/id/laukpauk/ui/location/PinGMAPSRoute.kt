package id.laukpauk.ui.location

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.maps.model.LatLng
import id.laukpauk.R
import id.laukpauk.ui.delivery.Place
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

private val MERDEKA_WALK = LatLng(3.5889242, 98.6790958)

/**
 * Pick a delivery address on a map (long-press, search box or the given start position). The answer goes to
 * [onPicked]; none when the buyer just goes back.
 */
@Composable
fun ScreenHost.PinGMAPSRoute(screen: Screen.PickOnMap, onPicked: (Place) -> Unit) {
    val viewModel = viewModel {
        val latitude = screen.latitude ?: MERDEKA_WALK.latitude.toString()
        val longitude = screen.longitude ?: MERDEKA_WALK.longitude.toString()
        PinGMAPSViewModel(container.deliveryRepository, latitude, longitude)
    }
    val position by viewModel.position.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    PinGMAPSScreen(
        stringResource(R.string.delivery_pin_title_default),
        suggestions,
        canSet = position != null,
        onSearch = viewModel::search,
        onSearchNow = viewModel::searchNow,
        onHideSuggestions = viewModel::hideSuggestions,
        onSelect = viewModel::select,
        onSet = {
            position?.let {
                onPicked(Place(it.latitude.toString(), it.longitude.toString(), it.address))
                nav.popBackStack()
            }
        },
        onBack = this::back,
    ) {
        PinMap(position, MERDEKA_WALK, { viewModel.moveTo(it.latitude, it.longitude) }, Modifier.fillMaxSize())
    }
}
