package id.laukpauk.data.model.home;

import com.squareup.moshi.Json;

/** A product category of {@code GET buyer/product_categories}; {@code photo} is the full URL ({@code photo_url}). */
public class ProductCategory {
    public String id;
    public String name;
    @Json(name = "photo_url")
    public String photo;
}
