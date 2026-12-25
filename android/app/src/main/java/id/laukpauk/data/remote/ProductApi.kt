package id.laukpauk.data.remote

import id.laukpauk.data.model.product.ProductResponses
import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

/** Product endpoints (JSON; ApiClient adds the auth and version headers). */
interface ProductApi {

    /** The first page of products (`limit` per page), filtered by `q` when not null. */
    @GET("buyer/products")
    suspend fun buyerProducts(@Query("limit") limit: Int, @Query("q") q: String?): Response<ProductResponses.BuyerProducts>

    /**
     * The first page of products in an order: `sort_by` is `orders_30_days:desc` ("Terlaris"),
     * `lowest_selling_price:asc` ("Termurah") or `id:desc` ("Terbaru"); null is the backend's order
     * (relevance: a search's best matches and the buyer's familiar products first).
     */
    @GET("buyer/products")
    suspend fun buyerProducts(
        @Query("limit") limit: Int,
        @Query("q") q: String?,
        @Query("sort_by") sortBy: String?,
    ): Response<ProductResponses.BuyerProducts>

    /** The first page of one category's products (`limit` per page), ordered by `sort_by` (null = relevance). */
    @GET("buyer/products")
    suspend fun buyerProductsInCategory(
        @Query("limit") limit: Int,
        @Query("product_category_id") productCategoryId: String,
        @Query("sort_by") sortBy: String?,
    ): Response<ProductResponses.BuyerProducts>

    /** One product with its variants; 404 when it does not exist or is not active. */
    @GET("buyer/products/{id}")
    suspend fun buyerProduct(@Path("id") id: String): Response<ProductResponses.BuyerProductDetail>

    /** "Terakhir dilihat": the signed-in buyer's viewed products, last viewed first (`data.rows`). */
    @GET("buyer/products/recently_viewed")
    suspend fun recentlyViewed(@Query("limit") limit: Int): Response<ProductResponses.BuyerProducts>

    /** Forgets the signed-in buyer's viewed products. */
    @DELETE("buyer/products/recently_viewed")
    suspend fun clearRecentlyViewed(): Response<Unit>

    /** "Beli lagi": the products of the signed-in buyer's completed orders, last bought first (`data.rows`). */
    @GET("buyer/products/buy_again")
    suspend fun buyAgain(@Query("limit") limit: Int): Response<ProductResponses.BuyerProducts>

    /** "Sering dibeli bersamaan" of the cart: products often bought with `product_ids` (comma-separated). */
    @GET("buyer/products/bought_together")
    suspend fun boughtTogether(@Query("product_ids") productIds: String): Response<ProductResponses.BuyerProducts>

    /** "Untuk Anda": products for the signed-in buyer from what they bought and viewed (`data.rows`). */
    @GET("buyer/products/for_you")
    suspend fun forYou(@Query("limit") limit: Int): Response<ProductResponses.BuyerProducts>

    /** Counts a view of a product's detail by the signed-in buyer (204). */
    @POST("buyer/products/{id}/views")
    suspend fun view(@Path("id") id: String): Response<Unit>

    /** A next page: `data.next` of the previous page, a full URL. */
    @GET
    suspend fun buyerProductsPage(@Url next: String): Response<ProductResponses.BuyerProducts>
}
