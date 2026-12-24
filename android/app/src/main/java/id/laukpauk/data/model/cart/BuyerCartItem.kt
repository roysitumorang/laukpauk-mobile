package id.laukpauk.data.model.cart

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * One row of [BuyerCart]: a product variant, its quantity and the variant's product and price attributes
 * (`GET/POST buyer/cart`, `data.items`). Only the keys the app uses are declared.
 */
@JsonClass(generateAdapter = true)
class BuyerCartItem {
    @JvmField var id: String? = null
    @Json(name = "product_variant_id") @JvmField var productVariantId: String? = null
    @JvmField var quantity: Long = 0
    /** The buyer's note for this item ("Catatan Tambahan"); empty when none. */
    @JvmField var note: String? = null

    @Json(name = "product_id") @JvmField var productId: String? = null
    @Json(name = "product_name") @JvmField var productName: String? = null
    /** Full image URL. */
    @Json(name = "product_photo_url") @JvmField var productPhoto: String? = null
    @Json(name = "product_category_name") @JvmField var productCategoryName: String? = null
    @Json(name = "product_ready_stock") @JvmField var productReadyStock: Boolean = true
    @Json(name = "stock_unit") @JvmField var stockUnit: String? = null
    @Json(name = "selling_price") @JvmField var sellingPrice: Long = 0
    @Json(name = "discount_type") @JvmField var discountType: Int = 0
    @Json(name = "discount_rate") @JvmField var discountRate: Long = 0
    /** The discount applies from this quantity (0 or 1 = always). */
    @Json(name = "discount_minimum_quantity") @JvmField var discountMinimumQuantity: Long = 0
    @Json(name = "discount_amount") @JvmField var discountAmount: Long = 0
    @Json(name = "sale_price") @JvmField var salePrice: Long = 0
    @JvmField var description: String? = null

    /** True when the variant's discount applies at this quantity. */
    fun discounted(): Boolean = discountAmount > 0 && salePrice > 0 && salePrice < sellingPrice &&
        quantity >= maxOf(1, discountMinimumQuantity)

    /** Price of one unit at this quantity: the sale price when discounted, otherwise the selling price. */
    fun unitPrice(): Long = if (discounted()) salePrice else sellingPrice

    /** [unitPrice] × quantity. */
    fun lineTotal(): Long = unitPrice() * quantity
}
