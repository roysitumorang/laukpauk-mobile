package id.laukpauk.data.repository

import id.laukpauk.data.Resource
import id.laukpauk.data.model.gift.Gift
import id.laukpauk.data.remote.GiftApi

/** The gifts valid now (`GET buyer/gifts`), for the home page's gift alert. */
class GiftRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: GiftApi = api(GiftApi::class.java)

    /** The gift alert was due already: it shows at most once per launch of the app. */
    var wasAlerted = false

    /** The gifts valid now; empty when signed out, while gifts are off, or when the request failed. */
    fun getGifts(callback: ResultCallback<List<Gift>>) {
        if (authToken().isEmpty()) {
            callback.onResult(Resource.success(emptyList()))
            return
        }
        enqueue(api.buyerGifts(), { it?.data.orEmpty().filterNotNull() }) { r ->
            callback.onResult(if (r.isSuccess) r else Resource.success(emptyList()))
        }
    }
}
