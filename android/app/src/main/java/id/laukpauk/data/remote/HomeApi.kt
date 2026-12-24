package id.laukpauk.data.remote

import id.laukpauk.data.model.home.HomeResponses
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

/** Home page / product list / content sections / category endpoints (JSON; ApiClient adds the auth and version headers). */
interface HomeApi {

    /** Hero banners; the list is in `data`. */
    @GET("buyer/banners")
    fun getBanner(): Call<HomeResponses.Banners>

    /** A screen's visible sections (0 home, 1 search) with their newest `limit` items (8 when null). */
    @GET("buyer/contents")
    fun getContents(@Query("screen") screen: Int, @Query("limit") limit: Int?): Call<HomeResponses.ContentList>

    /** A section with all its items ("Lihat Semua"). */
    @GET("buyer/contents/{id}")
    fun getContent(@Path("id") contentId: String): Call<HomeResponses.ContentOne>

    /** The active product categories, `limit` per page; `data.links.next` is the next page. */
    @GET("buyer/product_categories")
    fun getProductCategories(@Query("limit") limit: Int): Call<HomeResponses.CategoryList>

    /** A next page of product categories: `data.links.next` of the previous page, a full URL. */
    @GET
    fun getProductCategoriesPage(@Url next: String): Call<HomeResponses.CategoryList>
}
