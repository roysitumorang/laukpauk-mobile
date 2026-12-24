package id.laukpauk.data.model.orders

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** One line of a buyer transaction (`items[]` of `buyer/transactions`). */
@JsonClass(generateAdapter = true)
class BuyerTransactionItem {
    @JvmField var id: String? = null
    /** The variant bought; Repeat Order adds it to the cart again. */
    @Json(name = "product_variant_id") @JvmField var productVariantId: String? = null
    @Json(name = "product_name") @JvmField var productName: String? = null
    @Json(name = "product_photo_url") @JvmField var productPhoto: String? = null
    @Json(name = "stock_unit") @JvmField var stockUnit: String? = null
    @Json(name = "selling_price") @JvmField var sellingPrice: Long = 0
    @JvmField var quantity: Long = 0
    @JvmField var subtotal: Long = 0
    @Json(name = "buyer_note") @JvmField var buyerNote: String? = null
    @Json(name = "revised_quantity") @JvmField var revisedQuantity: Long = 0
    @Json(name = "revised_subtotal") @JvmField var revisedSubtotal: Long = 0
    @Json(name = "revision_note") @JvmField var revisionNote: String? = null
    @Json(name = "out_of_stock") @JvmField var outOfStock: Boolean = false
}
