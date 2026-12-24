package id.laukpauk.data.model.cart

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import id.laukpauk.data.model.gift.Gift

/** The signed-in buyer's cart of `GET/POST buyer/cart` (`data`): one row per product variant. */
@JsonClass(generateAdapter = true)
class BuyerCart {
    /** All zeros while the buyer has no cart yet. */
    @JvmField var id: String? = null
    @Json(name = "user_id") @JvmField var userId: String? = null
    /** Total quantity of all items. */
    @JvmField var quantity: Long = 0
    @JvmField var items: List<BuyerCartItem?>? = null
    /** The gift the cart reached (it goes with the order); null without one or while gifts are off. */
    @JvmField var gift: Gift? = null
    /** The variants a save with `skip_unavailable` left out (gone or out of stock); null otherwise. */
    @Json(name = "skipped_product_variant_ids") @JvmField var skippedProductVariantIds: List<String?>? = null

    /** The cart's value: the sum of the items' [BuyerCartItem.lineTotal]. */
    fun total(): Long = items.orEmpty().sumOf { it?.lineTotal() ?: 0 }
}
