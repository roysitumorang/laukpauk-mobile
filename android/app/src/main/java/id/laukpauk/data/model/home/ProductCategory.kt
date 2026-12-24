package id.laukpauk.data.model.home

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** A product category of `GET buyer/product_categories`; `photo` is the full URL (`photo_url`). */
@JsonClass(generateAdapter = true)
class ProductCategory {
    @JvmField var id: String? = null
    @JvmField var name: String? = null
    @Json(name = "photo_url") @JvmField var photo: String? = null
}
