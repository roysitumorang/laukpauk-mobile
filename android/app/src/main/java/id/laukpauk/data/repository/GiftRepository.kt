package id.laukpauk.data.repository

import id.laukpauk.data.model.gift.Gift
import id.laukpauk.data.remote.GiftApi
import kotlinx.coroutines.flow.filterNotNull

/** The gifts valid now (`GET buyer/gifts`), for the home page's gift alert. */
class GiftRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: GiftApi = api(GiftApi::class.java)

    /** The gift alert was due already: it shows at most once per launch of the app. */
    var wasAlerted = false

    /** The gifts valid now; empty when signed out, while gifts are off, or when the request failed. */
    suspend fun getGifts(): List<Gift> {
        if (authToken().isEmpty()) {
            return emptyList()
        }
        return load({ api.buyerGifts() }) { it?.data.orEmpty().filterNotNull() }.data.orEmpty()
    }
}
