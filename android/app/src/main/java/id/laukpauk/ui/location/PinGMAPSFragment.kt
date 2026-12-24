package id.laukpauk.ui.location

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.gms.maps.model.LatLng
import id.laukpauk.R
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.NavResults
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.util.Json

/**
 * Pick a delivery address on a map (long-press, search box or the given start position).
 * Arguments: `currentLatitude`, `currentLongitude` (default Merdeka Walk Medan), `appBarText`.
 * Result: [RESULT_KEY] = JSON text {formattedAddress, lat, lng} (strings) via NavResults on the previous screen; no
 * result when the buyer just goes back.
 */
class PinGMAPSFragment : Fragment() {

    private val viewModel: PinGMAPSViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        val latitude = arguments?.getString("currentLatitude") ?: DEFAULT.latitude.toString()
        val longitude = arguments?.getString("currentLongitude") ?: DEFAULT.longitude.toString()
        ViewModelFactory.of { PinGMAPSViewModel(c.deliveryRepository, latitude, longitude) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val position by viewModel.position.collectAsStateWithLifecycle()
            val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
            PinGMAPSScreen(
                arguments?.getString("appBarText") ?: stringResource(R.string.delivery_pin_title_default),
                suggestions,
                canSet = position != null,
                onSearch = viewModel::search,
                onSearchNow = viewModel::searchNow,
                onHideSuggestions = viewModel::hideSuggestions,
                onSelect = viewModel::select,
                onSet = ::answer,
                onBack = { findNavController().navigateUp() },
            ) {
                PinMap(position, DEFAULT, { viewModel.moveTo(it.latitude, it.longitude) }, Modifier.fillMaxSize())
            }
        }

    private fun answer() {
        val position = viewModel.position.value ?: return
        val result = Json.of(
            "formattedAddress", position.address,
            "lat", position.latitude.toString(),
            "lng", position.longitude.toString(),
        )
        NavResults.setResult(this, RESULT_KEY, Json.toJson(result))
        findNavController().popBackStack()
    }

    companion object {
        const val RESULT_KEY = "pin_gmaps_result"
        private val DEFAULT = LatLng(3.5889242, 98.6790958)
    }
}
