package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import id.laukpauk.data.Resource
import id.laukpauk.data.local.SessionStore
import id.laukpauk.data.model.delivery.DeliveryPlans
import id.laukpauk.data.model.delivery.DeliveryResponses
import id.laukpauk.data.model.delivery.DeliverySchedule
import id.laukpauk.data.model.delivery.DeliverySelection
import id.laukpauk.data.model.delivery.PlaceSuggestion
import id.laukpauk.data.remote.DeliveryApi
import id.laukpauk.util.Json
import java.time.ZonedDateTime

/**
 * The buyer's delivery address + schedule, stored on the device. Observed by the header, the product buy flow, the
 * cart and checkout.
 */
class DeliveryRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: DeliveryApi = api(DeliveryApi::class.java)
    private val selection = MutableLiveData(read())

    /** The current selection; never null ([DeliverySelection.NOT_SET]). Observe it for changes. */
    fun selection(): LiveData<DeliverySelection> = selection

    /** The current selection right now (main thread). */
    fun current(): DeliverySelection = selection.value ?: DeliverySelection.NOT_SET

    /** Re-reads the stored selection and publishes it (main thread). */
    fun reload() {
        selection.value = read()
    }

    /**
     * Moves the saved address/schedule into the "copied*" keys (restorable if the buyer abandons choosing a new one),
     * removes the saved ones and marks the selection unset.
     */
    fun clear() {
        for ((saved, copied) in SAVED_TO_COPIED) {
            setIfAny(copied, prefs.getString(saved))
            prefs.remove(saved)
        }
        prefs.setBool(SessionStore.KEY_DELIVERY_SET, false)
        reload()
    }

    /** Forgets the copied address/schedule. */
    fun clearCopied() {
        SAVED_TO_COPIED.values.forEach { prefs.remove(it) }
    }

    // ------------------------------------------------------------------ schedule / geocoding / places

    /**
     * The schedules the (signed-in) buyer can choose from: the delivery times of the current delivery plan,
     * `GET buyer/delivery_plans/now`; empty when no plan covers now (404).
     */
    fun loadSchedule(callback: ResultCallback<List<DeliverySchedule>>) {
        enqueue(api.deliveryPlanNow(), { DeliveryPlans.toSchedules(it?.data, ZonedDateTime.now()) }) { r ->
            callback.onResult(if (r.code == 404) Resource.success(emptyList()) else r)
        }
    }

    /** The address at the point, "Alamat Tidak diketahui" when there is none; ERROR when the request failed. */
    fun reverseGeocode(latitude: String, longitude: String, callback: ResultCallback<String>) {
        enqueue(
            api.reverseGeocode(latitude, longitude),
            { it?.data?.address.orEmpty().ifEmpty { "Alamat Tidak diketahui" } },
            callback,
        )
    }

    /** The backend's place search (empty list for an empty query). */
    fun searchPlaces(query: String?, callback: ResultCallback<List<PlaceSuggestion>>) {
        if (query.isNullOrEmpty()) {
            callback.onResult(Resource.success(emptyList()))
            return
        }
        enqueue(api.searchPlaces(query), { it?.data.orEmpty().filterNotNull().mapNotNull(::suggestion) }, callback)
    }

    /**
     * The place to move the map to (the saved point is where the buyer leaves the pin); null when its coordinates
     * can't be read.
     */
    private fun suggestion(r: DeliveryResponses.PlaceResult): PlaceSuggestion? {
        val latitude = r.latitude?.toDoubleOrNull() ?: return null
        val longitude = r.longitude?.toDoubleOrNull() ?: return null
        return PlaceSuggestion(r.name.orEmpty(), r.address.orEmpty(), latitude, longitude)
    }

    // ------------------------------------------------------------------ save

    /**
     * [completed] = the buyer chose address + schedule: saves them and marks the selection set. Not completed:
     * restores the copied selection when it is complete, otherwise leaves the selection unset. Calls [reload]; the
     * callback (main thread) gets true when a selection is set afterwards.
     */
    fun save(
        completed: Boolean,
        latitude: String?,
        longitude: String?,
        deliveryScheduleCode: String?,
        address: String?,
        deliveryScheduleMap: Map<String, *>?,
        callback: ResultCallback<Boolean>,
    ) {
        val copied = SAVED_TO_COPIED.mapValues { (_, copiedKey) -> prefs.getString(copiedKey) }
        val chosen = if (completed) {
            mapOf(
                SessionStore.KEY_SAVED_LATITUDE to latitude,
                SessionStore.KEY_SAVED_LONGITUDE to longitude,
                SessionStore.KEY_SAVED_SCHEDULE_CODE to deliveryScheduleCode,
                SessionStore.KEY_SAVED_SCHEDULE to deliveryScheduleMap?.let { Json.toJson(it) },
                SessionStore.KEY_SAVED_ADDRESS to address,
            )
        } else {
            copied
        }
        if (completed || copied.values.none { it == null }) {
            prefs.setBool(SessionStore.KEY_DELIVERY_SET, true)
            chosen.forEach { (key, value) -> setIfAny(key, value) }
        }
        reload()
        callback.onResult(Resource.success(current().isSet))
    }

    private fun setIfAny(key: String, value: String?) {
        if (value != null) {
            prefs.setString(key, value)
        }
    }

    private fun read(): DeliverySelection {
        val isSet = session.isDeliveryAddressAndScheduleSet
        val address = prefs.getString(SessionStore.KEY_SAVED_ADDRESS)
        if (!isSet && address == null) {
            return DeliverySelection.NOT_SET
        }
        return DeliverySelection(
            isSet,
            session.savedLatitude,
            session.savedLongitude,
            address ?: DEFAULT_ADDRESS,
            prefs.getString(SessionStore.KEY_SAVED_SCHEDULE_CODE),
            Json.strOrNull(session.savedDeliveryScheduleMap(), DeliverySchedule.KEY_DAY),
        )
    }

    companion object {
        /** Shown when the address text is unknown. */
        const val DEFAULT_ADDRESS = "Merdeka Walk Medan"

        /** Each stored part of the selection, and where it is kept while the buyer chooses a new one. */
        private val SAVED_TO_COPIED = mapOf(
            SessionStore.KEY_SAVED_LATITUDE to SessionStore.KEY_COPIED_LATITUDE,
            SessionStore.KEY_SAVED_LONGITUDE to SessionStore.KEY_COPIED_LONGITUDE,
            SessionStore.KEY_SAVED_SCHEDULE_CODE to SessionStore.KEY_COPIED_SCHEDULE_CODE,
            SessionStore.KEY_SAVED_SCHEDULE to SessionStore.KEY_COPIED_SCHEDULE,
            SessionStore.KEY_SAVED_ADDRESS to SessionStore.KEY_COPIED_ADDRESS,
        )
    }
}
