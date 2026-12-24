package id.laukpauk.data.remote;

import androidx.annotation.Nullable;

import id.laukpauk.data.model.product.ProductResponses;
import retrofit2.Call;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Url;

/** Product endpoints (JSON; ApiClient adds the auth and version headers). */
public interface ProductApi {

    /** The first page of products ({@code limit} per page), filtered by {@code q} when not null. */
    @GET("buyer/products")
    Call<ProductResponses.BuyerProducts> buyerProducts(@Query("limit") int limit, @Nullable @Query("q") String q);

    /**
     * The first page of products in an order: {@code sort_by} is {@code orders_30_days:desc} ("Terlaris"),
     * {@code lowest_selling_price:asc} ("Termurah") or {@code id:desc} ("Terbaru"); null is the backend's order
     * (relevance: a search's best matches and the buyer's familiar products first).
     */
    @GET("buyer/products")
    Call<ProductResponses.BuyerProducts> buyerProducts(@Query("limit") int limit, @Nullable @Query("q") String q,
                                                       @Nullable @Query("sort_by") String sortBy);

    /** The first page of one category's products ({@code limit} per page). */
    @GET("buyer/products")
    Call<ProductResponses.BuyerProducts> buyerProductsInCategory(@Query("limit") int limit,
                                                                @Query("product_category_id") String productCategoryId);

    /** One product with its variants; 404 when it does not exist or is not active. */
    @GET("buyer/products/{id}")
    Call<ProductResponses.BuyerProductDetail> buyerProduct(@Path("id") String id);

    /** "Terakhir dilihat": the signed-in buyer's viewed products, last viewed first ({@code data.rows}). */
    @GET("buyer/products/recently_viewed")
    Call<ProductResponses.BuyerProducts> recentlyViewed(@Query("limit") int limit);

    /** Forgets the signed-in buyer's viewed products. */
    @DELETE("buyer/products/recently_viewed")
    Call<Void> clearRecentlyViewed();

    /** "Beli lagi": the products of the signed-in buyer's completed orders, last bought first ({@code data.rows}). */
    @GET("buyer/products/buy_again")
    Call<ProductResponses.BuyerProducts> buyAgain(@Query("limit") int limit);

    /** "Sering dibeli bersamaan" of the cart: products often bought with {@code product_ids} (comma-separated). */
    @GET("buyer/products/bought_together")
    Call<ProductResponses.BuyerProducts> boughtTogether(@Query("product_ids") String productIds);

    /** "Untuk Anda": products for the signed-in buyer from what they bought and viewed ({@code data.rows}). */
    @GET("buyer/products/for_you")
    Call<ProductResponses.BuyerProducts> forYou(@Query("limit") int limit);

    /** Counts a view of a product's detail by the signed-in buyer (204). */
    @POST("buyer/products/{id}/views")
    Call<Void> view(@Path("id") String id);

    /** A next page: {@code data.next} of the previous page, a full URL. */
    @GET
    Call<ProductResponses.BuyerProducts> buyerProductsPage(@Url String next);
}
