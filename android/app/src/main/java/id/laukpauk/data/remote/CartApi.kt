package id.laukpauk.data.remote

import id.laukpauk.data.model.cart.CartResponses
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Cart endpoints (JSON; ApiClient adds the auth and version headers). */
interface CartApi {

    /** The signed-in buyer's cart (JWT required); an empty cart when there is none yet. */
    @GET("buyer/cart")
    suspend fun buyerCart(): Response<CartResponses.BuyerCartEnvelope>

    /**
     * Saves the buyer's whole cart: {@code {"id": <cart id, optional>, "items": [{"product_variant_id", "quantity"}]}}.
     * The items replace the cart's items (a variant missing from the list is removed); answers the saved cart.
     */
    @POST("buyer/cart")
    suspend fun saveBuyerCart(
        @Body body: Map<String, @JvmSuppressWildcards Any?>,
    ): Response<CartResponses.BuyerCartEnvelope>
}
