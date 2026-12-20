package id.laukpauk.data.remote;

import retrofit2.Call;
import id.laukpauk.data.model.promotion.BuyerPromotionResponses;
import retrofit2.http.GET;
import retrofit2.http.Path;

/** Checkout endpoints (JSON; ApiClient adds the auth and version headers). */
public interface CheckoutApi {

    /** The promotion with this code while the buyer can use it; 404 when the code is not valid for them. */
    @GET("buyer/promotions/{promo_code}")
    Call<BuyerPromotionResponses.One> buyerPromotion(@Path("promo_code") String promoCode);
}
