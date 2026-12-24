package id.laukpauk.data.repository

import id.laukpauk.data.Resource
import id.laukpauk.data.model.address.BuyerAddress
import id.laukpauk.data.remote.AddressApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update

/** The signed-in buyer's delivery addresses (`buyer/delivery_addresses`). */
class AddressRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: AddressApi = api(AddressApi::class.java)

    /** True when a buyer is signed in (the address book needs the JWT). */
    val isSignedIn: Boolean
        get() = authToken().isNotEmpty()

    /** All the buyer's addresses, the main one first (`data.links.next` pages are followed). */
    suspend fun list(): Resource<List<BuyerAddress>> {
        val all = mutableListOf<BuyerAddress>()
        var next: String? = null
        for (page in 1..MAX_PAGES) {
            val at = next
            val answer = load({ if (at == null) api.list(LIMIT) else api.page(at) }) { it?.data }
            if (!answer.isSuccess) {
                return Resource.error(answer.message, answer.code)
            }
            val rows = answer.data?.rows.orEmpty()
            all += rows.filterNotNull().filter { it.id != null }
            next = answer.data?.links?.next
            if (next.isNullOrBlank() || rows.size < LIMIT) {
                break
            }
        }
        return Resource.success(all)
    }

    /** Creates (`address.id` null) or updates the address; answers the saved one. */
    suspend fun save(address: BuyerAddress): Resource<BuyerAddress> {
        val id = address.id
        val body = requestBody(address)
        return send({ if (id.isNullOrEmpty()) api.create(body) else api.update(id, body) }) { it?.data }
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
