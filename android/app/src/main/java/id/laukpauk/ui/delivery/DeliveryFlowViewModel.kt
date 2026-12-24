package id.laukpauk.ui.delivery

import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import id.laukpauk.data.Resource
import id.laukpauk.data.model.address.BuyerAddress
import id.laukpauk.data.model.delivery.DeliverySchedule
import id.laukpauk.data.repository.AddressRepository
import id.laukpauk.data.repository.CartRepository
import id.laukpauk.data.repository.DeliveryRepository
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.util.Json
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class DeliveryStep {
    IDLE, ADDRESS_LOADING, ADDRESSES, ADDRESS_FAILED,

    /** The buyer's position is asked for: [DeliveryState.isDetecting] once the buyer agreed. */
    DETECT,
    GEOCODE, GPS_OFF, GEOCODE_FAILED, CONFIRM,

    /** Picking the place on the map screen. */
    PIN,
    FORM, FORM_SAVING, SCHEDULE, SAVING,
}

/** The delivery point; [address] is its text once it is known. */
data class Place(val latitude: String?, val longitude: String?, val address: String? = null)

data class DeliveryState(
    val step: DeliveryStep = DeliveryStep.IDLE,
    /** The buyer's addresses (main first); empty until loaded or when there are none. */
    val addresses: List<BuyerAddress> = emptyList(),
    /** The address being edited, null when adding a new one. */
    val editing: BuyerAddress? = null,
    val place: Place? = null,
    val isDetecting: Boolean = false,
    /** What was typed in the form when saving it failed. */
    val draft: BuyerAddress? = null,
    /** The backend's reason of the last failed address load or save; null when none. */
    val error: String? = null,
    val schedules: Resource<List<DeliverySchedule>> = Resource.loading(),
    val selected: DeliverySchedule? = null,
)

/** State machine of [DeliveryFlow.ask], the activity's, so it survives rotation; [DeliveryFlowDialogs] shows it. */
class DeliveryFlowViewModel(
    private val delivery: DeliveryRepository,
    private val cart: CartRepository,
    private val addresses: AddressRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DeliveryState())
    val state: StateFlow<DeliveryState> = _state.asStateFlow()

    private val step get() = state.value.step
    private val callbacks = mutableListOf<(Boolean) -> Unit>()

    /** The map screen was opened for this PIN step, and seen on top since. */
    private var isPinOpened = false
    private var isPinSeen = false

    /** Starts the flow (or joins the running one); [onDone] gets whether a selection was saved in this run. */
    fun begin(onDone: (Boolean) -> Unit) {
        callbacks += onDone
        if (step == DeliveryStep.IDLE) {
            loadAddresses()
        }
    }

    /** Only a selection saved in this run counts: closing the list must not open checkout. */
    private fun finish(isSaved: Boolean = false) {
        _state.value = DeliveryState()
        val toCall = callbacks.toList()
        callbacks.clear()
        toCall.forEach { it(isSaved) }
    }

    private fun goTo(step: DeliveryStep) = _state.update { it.copy(step = step) }

    // ------------------------------------------------------------------ address book

    /** `GET buyer/delivery_addresses`: the list, or straight to adding one when there is none. */
    private fun loadAddresses() {
        _state.value = DeliveryState(DeliveryStep.ADDRESS_LOADING)
        addresses.list { r ->
            if (step != DeliveryStep.ADDRESS_LOADING) {
                return@list
            }
            val rows = r.data.orEmpty()
            when {
                !r.isSuccess -> _state.update { it.copy(step = DeliveryStep.ADDRESS_FAILED, error = r.message) }
                rows.isEmpty() -> addNewAddress()
                else -> _state.update { it.copy(step = DeliveryStep.ADDRESSES, addresses = rows) }
            }
        }
    }

    /** An address of the list was chosen: it is the delivery address; the schedule comes next. */
    fun chooseAddress(address: BuyerAddress) = askSchedule(address.place())

    private fun BuyerAddress.place() = Place(destinationLatitude, destinationLongitude, streetAddress)

    /** "Tambah Alamat Baru" (or no address yet): detects the location, then the form. */
    fun addNewAddress() = detect(null)

    /** "Ubah" of an address: detects the location again, then the form with the address's details. */
    fun editAddress(address: BuyerAddress) = detect(address)

    private fun detect(editing: BuyerAddress?) = _state.update {
        it.copy(
            step = DeliveryStep.DETECT, editing = editing, place = null, isDetecting = false, draft = null, error = null,
        )
    }

    /** Closing the list (or the failure notice): no address, checkout does not open. */
    fun closeAddresses() = finish()

    /** "Simpan" of the form: creates or updates the address, then it is the delivery address. */
    fun saveForm(address: BuyerAddress) {
        val place = state.value.place
        address.id = state.value.editing?.id
        address.destinationLatitude = place?.latitude
        address.destinationLongitude = place?.longitude
        _state.update { it.copy(step = DeliveryStep.FORM_SAVING, draft = address, error = null) }
        addresses.save(address) { r ->
            if (step != DeliveryStep.FORM_SAVING) {
                return@save
            }
            if (!r.isSuccess) {
                _state.update { it.copy(step = DeliveryStep.FORM, error = r.message) }
                return@save
            }
            val saved = r.data
            askSchedule(
                Place(
                    saved?.destinationLatitude ?: place?.latitude,
                    saved?.destinationLongitude ?: place?.longitude,
                    saved?.streetAddress ?: address.streetAddress,
                ),
            )
        }
    }

    /** "Batal" of the form: back to the list, or the flow ends when there is no address. */
    fun cancelForm() {
        if (state.value.addresses.isEmpty()) {
            finish()
        } else {
            _state.update { it.copy(step = DeliveryStep.ADDRESSES, draft = null, error = null) }
        }
    }

    // ------------------------------------------------------------------ location

    /** The permission, the GPS or the position is being asked for. */
    fun detecting() = _state.update { it.copy(isDetecting = true) }

    /** Result of the location detection; both null when it failed (no permission, GPS off, no fix). */
    fun onLocation(latitude: String?, longitude: String?) {
        if (step != DeliveryStep.DETECT) {
            return
        }
        if (latitude == null || longitude == null) {
            goTo(DeliveryStep.GPS_OFF)
            return
        }
        _state.update { it.copy(step = DeliveryStep.GEOCODE, place = Place(latitude, longitude)) }
        delivery.reverseGeocode(latitude, longitude) { r ->
            val address = r.data
            if (r.isSuccess && address != null) {
                _state.update { it.copy(step = DeliveryStep.CONFIRM, place = Place(latitude, longitude, address)) }
            } else {
                goTo(DeliveryStep.GEOCODE_FAILED)
            }
        }
    }

    /** The detected address is right: on to the address form. */
    fun openForm() = _state.update { it.copy(step = DeliveryStep.FORM, draft = null, error = null) }

    /** "Alamat Lain", or the detected place has no known address: pick it on the map. */
    fun pickOnMap() {
        isPinOpened = false
        isPinSeen = false
        goTo(DeliveryStep.PIN)
    }

    /** True once for each [pickOnMap]: the map screen is opened then, not again after rotation. */
    fun takePinOpening(): Boolean = !isPinOpened.also { isPinOpened = true }

    /** Which screen is on top during the PIN step; [result] takes what the map screen left on it. */
    fun onScreen(isMap: Boolean, result: () -> String?) {
        if (isMap) {
            isPinSeen = true
        } else if (isPinSeen) {
            isPinSeen = false
            onPinned(result())
        }
    }

    /** The map screen closed: [json] = {formattedAddress, lat, lng}, or null when the buyer just went back. */
    private fun onPinned(json: String?) {
        if (json != null) {
            val place = Json.parseObject(json)
            _state.update {
                it.copy(
                    place = Place(
                        Json.strOrNull(place, "lat"), Json.strOrNull(place, "lng"), Json.strOrNull(place, "formattedAddress"),
                    ),
                )
            }
        }
        val place = state.value.place
        if (place?.latitude == null || place.longitude == null) {
            cancelForm() // nothing detected or picked
        } else {
            openForm()
        }
    }

    // ------------------------------------------------------------------ schedule

    private fun askSchedule(place: Place) {
        _state.update {
            it.copy(step = DeliveryStep.SCHEDULE, place = place, schedules = Resource.loading(), selected = null)
        }
        delivery.loadSchedule { r -> _state.update { it.copy(schedules = r) } }
    }

    fun select(schedule: DeliverySchedule) {
        if (schedule.isSelectable) {
            _state.update { it.copy(selected = schedule) }
        }
    }

    /** "OK" saves the address and the selected schedule; "Nanti Saja" ([isChosen] false) neither. */
    fun closeSchedule(isChosen: Boolean) {
        val schedule = state.value.selected
        val place = state.value.place
        val isComplete = isChosen && schedule?.code != null
        goTo(DeliveryStep.SAVING)
        delivery.save(isComplete, place?.latitude, place?.longitude, schedule?.code, place?.address, schedule?.raw) { r ->
            if (isComplete) {
                cart.refreshCartCount()
            }
            finish(isComplete && r.isSuccess)
        }
    }

    companion object {
        fun of(activity: ComponentActivity): DeliveryFlowViewModel {
            val c = AppContainer.from(activity)
            val factory = ViewModelFactory.of {
                DeliveryFlowViewModel(c.deliveryRepository, c.cartRepository, c.addressRepository)
            }
            return ViewModelProvider(activity, factory)[DeliveryFlowViewModel::class.java]
        }
    }
}
