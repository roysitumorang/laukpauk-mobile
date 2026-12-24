package id.laukpauk.data.model.home

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** A product category of `GET buyer/product_categories`; `photo` is the full URL (`photo_url`). */
@JsonClass(generateAdapter = true)
class ProductCategory {
    var id: String? = null
    var name: String? = null
    @Json(name = "photo_url") var photo: String? = null
}
