package id.laukpauk.data.remote

import id.laukpauk.data.model.promotion.BuyerPromotionResponses
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Path

/** The Promo tab: product promotions (JSON; ApiClient adds the auth and version headers). */
interface PromoApi {

    /** The product promotions running now, each with its items that still have units. */
    @GET("buyer/promotions")
    fun promotions(): Call<BuyerPromotionResponses.Many>

    /** One product promotion with its items. */
    @GET("buyer/promotions/{id}")
    fun promotion(@Path("id") id: String): Call<BuyerPromotionResponses.One>
}
