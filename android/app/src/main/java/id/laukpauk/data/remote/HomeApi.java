package id.laukpauk.data.remote;

import androidx.annotation.Nullable;

import id.laukpauk.data.model.home.HomeResponses;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Url;

/** Home page / product list / content sections / category endpoints (JSON; ApiClient adds the auth and version headers). */
public interface HomeApi {

    /** Hero banners; the list is in {@code data}. */
    @GET("buyer/banners")
    Call<HomeResponses.Banners> getBanner();

    /** A screen's visible sections (0 home, 1 search) with their newest {@code limit} items (8 when null). */
    @GET("buyer/contents")
    Call<HomeResponses.ContentList> getContents(@Query("screen") int screen, @Nullable @Query("limit") Integer limit);

    /** A section with all its items ("Lihat Semua"). */
    @GET("buyer/contents/{id}")
    Call<HomeResponses.ContentOne> getContent(@Path("id") String contentId);

    /** The active product categories, {@code limit} per page; {@code data.links.next} is the next page. */
    @GET("buyer/product_categories")
    Call<HomeResponses.CategoryList> getProductCategories(@Query("limit") int limit);

    /** A next page of product categories: {@code data.links.next} of the previous page, a full URL. */
    @GET
    Call<HomeResponses.CategoryList> getProductCategoriesPage(@Url String next);
}
