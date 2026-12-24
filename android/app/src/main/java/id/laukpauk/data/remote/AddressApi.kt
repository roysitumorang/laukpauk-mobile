package id.laukpauk.data.remote

import id.laukpauk.data.model.address.AddressResponses
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

/** The signed-in buyer's delivery addresses, `buyer/delivery_addresses` (JWT required). */
interface AddressApi {

    /** The addresses, the main one first; `limit` is 10, 25, 50 or 100. */
    @GET("buyer/delivery_addresses")
    suspend fun list(@Query("limit") limit: Int): Response<AddressResponses.AddressList>

    /** A next page: `data.links.next`, a full URL. */
    @GET
    suspend fun page(@Url next: String): Response<AddressResponses.AddressList>

    /**
     * Creates an address. Body: `destination_longitude`, `destination_latitude`,
     * `street_address`, `street_address_note`, `label`, `main`. 422 when the point is out of the delivery area or already saved.
     */
    @POST("buyer/delivery_addresses")
    suspend fun create(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<AddressResponses.Saved>

    /** Updates an address; same body as [create], but the backend keeps the saved coordinates. */
    @PUT("buyer/delivery_addresses/{id}")
    suspend fun update(
        @Path("id") id: String,
        @Body body: Map<String, @JvmSuppressWildcards Any?>,
    ): Response<AddressResponses.Saved>
}
