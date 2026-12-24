package id.laukpauk.data.remote

import id.laukpauk.data.model.promotion.BuyerPromotionResponses
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

/** Checkout endpoints (JSON; ApiClient adds the auth and version headers). */
interface CheckoutApi {

    /** The promotion with this code while the buyer can use it; 404 when the code is not valid for them. */
    @GET("buyer/promotions/{promo_code}")
    suspend fun buyerPromotion(@Path("promo_code") promoCode: String): Response<BuyerPromotionResponses.One>
}
