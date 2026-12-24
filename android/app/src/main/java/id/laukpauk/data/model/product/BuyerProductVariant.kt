package id.laukpauk.data.model.product

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * A variant (selling unit) of a product in `GET buyer/products/:id` (`data.variants`). Only the keys the
 * app uses are declared; `base_price` is hidden from buyers.
 */
@JsonClass(generateAdapter = true)
class BuyerProductVariant {
    @JvmField var id: String? = null
    /** The unit, e.g. "1 kg", "ikat". */
    @Json(name = "stock_unit") @JvmField var stockUnit: String? = null
    @Json(name = "selling_price") @JvmField var sellingPrice: Long = 0
    @Json(name = "discount_type") @JvmField var discountType: Int = 0
    @Json(name = "discount_type_name") @JvmField var discountTypeName: String? = null
    /** Percent (0-99) for a percentage discount, rupiah for a fixed amount. */
    @Json(name = "discount_rate") @JvmField var discountRate: Long = 0
    /** The discount applies from this quantity (0 or 1 = always). */
    @Json(name = "discount_minimum_quantity") @JvmField var discountMinimumQuantity: Long = 0
    /** Rupiah off the selling price. */
    @Json(name = "discount_amount") @JvmField var discountAmount: Long = 0
    /** Selling price minus the discount. */
    @Json(name = "sale_price") @JvmField var salePrice: Long = 0
    @JvmField var description: String? = null

    fun hasDiscount(): Boolean = discountAmount > 0 && discountRate > 0

    /** The price to show: [salePrice], or the selling price when the backend sent no sale price. */
    fun price(): Long = if (salePrice > 0) salePrice else sellingPrice

    companion object {
        /** `discount_type`: a fixed amount ("cash"); [DISCOUNT_PERCENTAGE] is "persentase". */
        const val DISCOUNT_FIXED_AMOUNT = 0
        const val DISCOUNT_PERCENTAGE = 1
    }
}
