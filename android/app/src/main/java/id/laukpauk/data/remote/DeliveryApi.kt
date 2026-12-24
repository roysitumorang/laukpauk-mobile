package id.laukpauk.data.remote

import id.laukpauk.data.model.delivery.DeliveryResponses
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Delivery plan (schedule options), and the address at a pinned point and the place search of the location screen,
 * answered by the backend from Google Maps with its own key (JSON; ApiClient adds the auth and version headers).
 */
interface DeliveryApi {

    /**
     * The delivery plan of the current transaction window (buyer JWT required): its `delivery_times` are the
     * schedule options. 404 when no plan covers now.
     */
    @GET("buyer/delivery_plans/now")
    suspend fun deliveryPlanNow(): Response<DeliveryResponses.PlanNow>

    /** The address at a point: `data.address`, "" when unknown (buyer JWT required); 400 for a bad coordinate. */
    @GET("buyer/geocode")
    suspend fun reverseGeocode(
        @Query("latitude") latitude: String,
        @Query("longitude") longitude: String,
    ): Response<DeliveryResponses.Geocode>

    /** Up to 10 places matching `q`: `data[]` of name, address, latitude, longitude (buyer JWT required). */
    @GET("buyer/places")
    suspend fun searchPlaces(@Query("q") query: String): Response<DeliveryResponses.PlaceSearch>
}
