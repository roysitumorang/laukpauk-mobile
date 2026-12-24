package id.laukpauk.data.model.promotion

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * An item of a product promotion (`GET buyer/promotions`): a product variant at `promo_price`, its
 * `sale_price` less `promotion_discount`, at most `max_quantity_per_buyer` units in one order per
 * buyer. Checkout applies the price by itself to that variant in the cart; `bought`: this buyer already did.
 */
@JsonClass(generateAdapter = true)
class BuyerPromotionItem {
    @JvmField var id: String? = null
    @Json(name = "promotion_id") @JvmField var promotionId: String? = null
    @Json(name = "product_id") @JvmField var productId: String? = null
    @Json(name = "product_name") @JvmField var productName: String? = null
    /** Full URL of the product photo. */
    @Json(name = "product_photo_url") @JvmField var productPhoto: String? = null
    @Json(name = "product_category_name") @JvmField var productCategoryName: String? = null
    @Json(name = "product_variant_id") @JvmField var productVariantId: String? = null
    @Json(name = "stock_unit") @JvmField var stockUnit: String? = null
    @Json(name = "selling_price") @JvmField var sellingPrice: Long = 0
    @Json(name = "sale_price") @JvmField var salePrice: Long = 0
    @Json(name = "promotion_discount") @JvmField var promotionDiscount: Long = 0
    @Json(name = "promo_price") @JvmField var promoPrice: Long = 0
    @JvmField var description: String? = null
    @Json(name = "max_quantity_per_buyer") @JvmField var maxQuantityPerBuyer: Long = 0
    @Json(name = "total_quantity") @JvmField var totalQuantity: Long = 0
    @Json(name = "sold_quantity") @JvmField var soldQuantity: Long = 0
    @JvmField var bought: Boolean? = null

    /** Not sent: the name of its promotion, set by the repository for the Promo grid. */
    @Transient @JvmField var promotionName: String? = null

    val isBought: Boolean
        get() = bought == true

    /** The saving against the selling price, in percent. */
    fun savingPercent(): Double =
        if (sellingPrice > 0) (sellingPrice - promoPrice).toDouble() / sellingPrice * 100 else 0.0
}
