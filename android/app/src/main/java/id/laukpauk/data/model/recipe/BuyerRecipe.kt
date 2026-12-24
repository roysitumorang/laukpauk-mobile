package id.laukpauk.data.model.recipe

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** A recipe of `GET buyer/recipes` (`data.rows[]`) and `GET buyer/recipes/:id` (with guides and items). */
@JsonClass(generateAdapter = true)
class BuyerRecipe {
    var id: String? = null
    var name: String? = null
    /** Full URL of the picture (`photo_url`). */
    @Json(name = "photo_url") var photo: String? = null
    var description: String? = null
    @Json(name = "instagram_link") var instagramLink: String? = null
    @Json(name = "facebook_link") var facebookLink: String? = null
    /** The cooking steps, in order (detail only). */
    var guides: List<Guide?>? = null
    /** The ingredients, in order (detail only). */
    var items: List<Item?>? = null

    /** One cooking step. */
    @JsonClass(generateAdapter = true)
    class Guide {
        var id: String? = null
        var instruction: String? = null
    }

    /** One ingredient: a product variant and how much of it the recipe needs. */
    @JsonClass(generateAdapter = true)
    class Item {
        var id: String? = null
        @Json(name = "product_id") var productId: String? = null
        @Json(name = "product_name") var productName: String? = null
        @Json(name = "product_photo_url") var productPhoto: String? = null
        @Json(name = "product_ready_stock") var productReadyStock: Boolean = false
        @Json(name = "product_variant_id") var productVariantId: String? = null
        @Json(name = "product_variant_stock_unit") var productVariantStockUnit: String? = null
        var quantity: Long = 0
        var note: String? = null
    }
}
