package id.laukpauk.data.model.orders

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** One line of a buyer transaction (`items[]` of `buyer/transactions`). */
@JsonClass(generateAdapter = true)
class BuyerTransactionItem {
    var id: String? = null
    /** The variant bought; Repeat Order adds it to the cart again. */
    @Json(name = "product_variant_id") var productVariantId: String? = null
    @Json(name = "product_name") var productName: String? = null
    @Json(name = "product_photo_url") var productPhoto: String? = null
    @Json(name = "stock_unit") var stockUnit: String? = null
    @Json(name = "selling_price") var sellingPrice: Long = 0
    var quantity: Long = 0
    var subtotal: Long = 0
    @Json(name = "buyer_note") var buyerNote: String? = null
    @Json(name = "revised_quantity") var revisedQuantity: Long = 0
    @Json(name = "revised_subtotal") var revisedSubtotal: Long = 0
    @Json(name = "revision_note") var revisionNote: String? = null
    @Json(name = "out_of_stock") var outOfStock: Boolean = false
}
