package id.laukpauk.data.model.recipe

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** A recipe of `GET buyer/recipes` (`data.rows[]`) and `GET buyer/recipes/:id` (with guides and items). */
@JsonClass(generateAdapter = true)
class BuyerRecipe {
    @JvmField var id: String? = null
    @JvmField var name: String? = null
    /** Full URL of the picture (`photo_url`). */
    @Json(name = "photo_url") @JvmField var photo: String? = null
    @JvmField var description: String? = null
    @Json(name = "instagram_link") @JvmField var instagramLink: String? = null
    @Json(name = "facebook_link") @JvmField var facebookLink: String? = null
    /** The cooking steps, in order (detail only). */
    @JvmField var guides: List<Guide?>? = null
    /** The ingredients, in order (detail only). */
    @JvmField var items: List<Item?>? = null

    /** One cooking step. */
    @JsonClass(generateAdapter = true)
    class Guide {
        @JvmField var id: String? = null
        @JvmField var instruction: String? = null
    }

    /** One ingredient: a product variant and how much of it the recipe needs. */
    @JsonClass(generateAdapter = true)
    class Item {
        @JvmField var id: String? = null
        @Json(name = "product_id") @JvmField var productId: String? = null
        @Json(name = "product_name") @JvmField var productName: String? = null
        @Json(name = "product_photo_url") @JvmField var productPhoto: String? = null
        @Json(name = "product_ready_stock") @JvmField var productReadyStock: Boolean = false
        @Json(name = "product_variant_id") @JvmField var productVariantId: String? = null
        @Json(name = "product_variant_stock_unit") @JvmField var productVariantStockUnit: String? = null
        @JvmField var quantity: Long = 0
        @JvmField var note: String? = null
    }
}
