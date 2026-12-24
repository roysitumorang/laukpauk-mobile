package id.laukpauk.data.model.address

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** One of the buyer's delivery addresses (`buyer/delivery_addresses`). */
@JsonClass(generateAdapter = true)
class BuyerAddress {
    var id: String? = null
    /** Decimal degrees of the delivery point. */
    @Json(name = "destination_longitude") var destinationLongitude: String? = null
    @Json(name = "destination_latitude") var destinationLatitude: String? = null
    /** Road distance from the store, rounded up to whole kilometres (set by the backend). */
    @Json(name = "distance_km") var distanceKm: Long = 0
    @Json(name = "street_address") var streetAddress: String? = null
    /** A note for the courier, e.g. "Pagar hijau". */
    @Json(name = "street_address_note") var streetAddressNote: String? = null
    /** e.g. "Rumah", "Kantor". */
    var label: String? = null
    /** The buyer's main address (listed first). */
    var main: Boolean = false

    fun hasLocation(): Boolean = !destinationLatitude.isNullOrBlank() && !destinationLongitude.isNullOrBlank()
}
