package id.laukpauk.data.remote

import id.laukpauk.data.model.gift.GiftResponses
import retrofit2.Response
import retrofit2.http.GET

/** The gifts (buyer JWT required; ApiClient adds the auth and version headers). */
interface GiftApi {

    /** The gifts valid now, the lowest `minimum_purchase` first; [] while gifts are off. */
    @GET("buyer/gifts")
    suspend fun buyerGifts(): Response<GiftResponses.Gifts>
}
