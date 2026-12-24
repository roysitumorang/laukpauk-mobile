package id.laukpauk.data.repository

import id.laukpauk.data.Resource
import id.laukpauk.data.model.address.AddressResponses
import id.laukpauk.data.model.address.BuyerAddress
import id.laukpauk.data.remote.AddressApi

/** The signed-in buyer's delivery addresses (`buyer/delivery_addresses`). */
class AddressRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: AddressApi = api(AddressApi::class.java)

    /** True when a buyer is signed in (the address book needs the JWT). */
    val isSignedIn: Boolean
        get() = authToken().isNotEmpty()

    /** All the buyer's addresses, the main one first (`data.links.next` pages are followed). */
    fun list(callback: ResultCallback<List<BuyerAddress>>) {
        val all = ArrayList<BuyerAddress>()
        enqueue(api.list(LIMIT), { it?.data }) { collect(it, all, 1, callback) }
    }

    private fun collect(
        r: Resource<AddressResponses.Page>,
        all: MutableList<BuyerAddress>,
        pages: Int,
        callback: ResultCallback<List<BuyerAddress>>,
    ) {
        if (!r.isSuccess) {
            callback.onResult(Resource.error(r.message, r.code))
            return
        }
        val rows = r.data?.rows.orEmpty()
        all += rows.filterNotNull().filter { it.id != null }
        val next = r.data?.links?.next
        if (next.isNullOrBlank() || pages >= MAX_PAGES || rows.size < LIMIT) {
            callback.onResult(Resource.success(all))
            return
        }
        enqueue(api.page(next), { it?.data }) { collect(it, all, pages + 1, callback) }
    }

    /** Creates (`address.id` null) or updates the address; answers the saved one. */
    fun save(address: BuyerAddress, callback: ResultCallback<BuyerAddress>) {
        val id = address.id
        val body = requestBody(address)
        enqueue(if (id.isNullOrEmpty()) api.create(body) else api.update(id, body), { it?.data }, callback)
    }

    companion object {
        /** Addresses per request (the largest page the backend allows). */
        private const val LIMIT = 100

        /** Pages followed at most (safety net against a looping `next`). */
        private const val MAX_PAGES = 10

        /**
         * The address at this point (`destination_latitude` / `destination_longitude`), or null. The backend keeps
         * one address per point, and the saved delivery point is copied from an address.
         */
        @JvmStatic
        fun at(addresses: List<BuyerAddress?>?, latitude: String?, longitude: String?): BuyerAddress? {
            val lat = number(latitude) ?: return null
            val lng = number(longitude) ?: return null
            return addresses?.firstOrNull {
                same(number(it?.destinationLatitude), lat) && same(number(it?.destinationLongitude), lng)
            }
        }

        private fun same(a: Double?, b: Double): Boolean = a != null && Math.abs(a - b) < 1e-7

        private fun number(s: String?): Double? = s?.trim()?.toDoubleOrNull()

        internal fun requestBody(a: BuyerAddress): Map<String, Any?> = linkedMapOf(
            "destination_longitude" to a.destinationLongitude.orEmpty().trim(),
            "destination_latitude" to a.destinationLatitude.orEmpty().trim(),
            "street_address" to a.streetAddress.orEmpty().trim(),
            "street_address_note" to a.streetAddressNote.orEmpty().trim(),
            "label" to a.label.orEmpty().trim(),
            "main" to a.main,
        )
    }
}
