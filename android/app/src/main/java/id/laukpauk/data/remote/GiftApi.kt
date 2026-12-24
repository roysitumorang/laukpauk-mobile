package id.laukpauk.data.remote;

import id.laukpauk.data.model.gift.GiftResponses;
import retrofit2.Call;
import retrofit2.http.GET;

/** The gifts (buyer JWT required; ApiClient adds the auth and version headers). */
public interface GiftApi {

    /** The gifts valid now, the lowest {@code minimum_purchase} first; [] while gifts are off. */
    @GET("buyer/gifts")
    Call<GiftResponses.Gifts> buyerGifts();
}
