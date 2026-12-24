package id.laukpauk.ui.location

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.model.delivery.PlaceSuggestion
import id.laukpauk.data.repository.DeliveryRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** A chosen place. */
data class PinnedPosition(val address: String, val latitude: Double, val longitude: Double)

/** State of the map picker: the selected position and the address search suggestions. */
class PinGMAPSViewModel(
    private val repository: DeliveryRepository,
    startLatitude: String,
    startLongitude: String,
) : ViewModel() {

    private val _position = MutableStateFlow<PinnedPosition?>(null)
    val position: StateFlow<PinnedPosition?> = _position.asStateFlow()

    private val _suggestions = MutableStateFlow<List<PlaceSuggestion>?>(null)

    /** Null while the suggestions are hidden. */
    val suggestions: StateFlow<List<PlaceSuggestion>?> = _suggestions.asStateFlow()

    /** The search being typed or answered; hiding the suggestions drops it. */
    private var search: Job? = null

    private var lookUp: Job? = null

    init {
        val latitude = startLatitude.trim().toDoubleOrNull()
        val longitude = startLongitude.trim().toDoubleOrNull()
        if (latitude != null && longitude != null) {
            moveTo(latitude, longitude)
        }
    }

    /** A long press on the map, or the start position: looks up its address, then selects it. */
    fun moveTo(latitude: Double, longitude: Double) {
        lookUp?.cancel()
        lookUp = viewModelScope.launch {
            val address = repository.reverseGeocode(latitude.toString(), longitude.toString()).data ?: UNKNOWN_ADDRESS
            _position.value = PinnedPosition(address, latitude, longitude)
        }
    }

    fun select(place: PlaceSuggestion) {
        lookUp?.cancel()
        hideSuggestions()
        _position.value = PinnedPosition(place.formattedAddress, place.lat, place.lng)
    }

    /** Searches places a moment after the last letter. */
    fun search(text: String) = search(text, DEBOUNCE_MS)

    fun searchNow(text: String) = search(text, pause = 0)

    private fun search(text: String, pause: Long) {
        search?.cancel()
        search = viewModelScope.launch {
            delay(pause)
            _suggestions.value = repository.searchPlaces(text).data.orEmpty()
        }
    }

    fun hideSuggestions() {
        search?.cancel()
        _suggestions.value = null
    }

    private companion object {
        const val DEBOUNCE_MS = 300L
        const val UNKNOWN_ADDRESS = "Alamat Tidak Diketahui"
    }
}
