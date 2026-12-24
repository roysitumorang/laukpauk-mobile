package id.laukpauk.ui.location

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.model.delivery.PlaceSuggestion
import id.laukpauk.data.repository.DeliveryRepository
import kotlinx.coroutines.Job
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

    /** Bumped by every search and when the suggestions are hidden, so that a late answer is dropped. */
    private var searches = 0
    private var pendingSearch: Job? = null

    init {
        val latitude = startLatitude.trim().toDoubleOrNull()
        val longitude = startLongitude.trim().toDoubleOrNull()
        if (latitude != null && longitude != null) {
            moveTo(latitude, longitude)
        }
    }

    /** A long press on the map, or the start position: looks up its address, then selects it. */
    fun moveTo(latitude: Double, longitude: Double) {
        repository.reverseGeocode(latitude.toString(), longitude.toString()) {
            _position.value = PinnedPosition(it.data ?: UNKNOWN_ADDRESS, latitude, longitude)
        }
    }

    fun select(place: PlaceSuggestion) {
        hideSuggestions()
        _position.value = PinnedPosition(place.formattedAddress, place.lat, place.lng)
    }

    /** Searches places a moment after the last letter. */
    fun search(text: String) {
        pendingSearch?.cancel()
        pendingSearch = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            searchNow(text)
        }
    }

    fun searchNow(text: String) {
        val mine = ++searches
        repository.searchPlaces(text) {
            if (mine == searches) {
                _suggestions.value = it.data.orEmpty()
            }
        }
    }

    fun hideSuggestions() {
        searches++
        pendingSearch?.cancel()
        _suggestions.value = null
    }

    private companion object {
        const val DEBOUNCE_MS = 300L
        const val UNKNOWN_ADDRESS = "Alamat Tidak Diketahui"
    }
}
