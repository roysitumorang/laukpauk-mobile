package id.laukpauk.data.model.promotion

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * A promotion: a code (`promotion_type` 0, `GET buyer/promotions/:promo_code`), returned only while it
 * is active, within its dates and under the buyer's quota, whose `discount` comes off the shopping cost; or a
 * product promotion (1, `GET buyer/promotions` and `/:id`) with its [items].
 */
@JsonClass(generateAdapter = true)
class BuyerPromotion {
    @JvmField var id: String? = null
    @Json(name = "promotion_type") @JvmField var promotionType: Int = 0
    @JvmField var name: String? = null
    @JvmField var code: String? = null
    @JvmField var description: String? = null
    /** Flat amount off the shopping cost. */
    @JvmField var discount: Long = 0
    @Json(name = "quota_per_buyer") @JvmField var quotaPerBuyer: Long = 0
    /** How many times this buyer has used it. */
    @JvmField var usages: Long = 0
    @Json(name = "effective_start_date") @JvmField var effectiveStartDate: String? = null
    @Json(name = "effective_end_date") @JvmField var effectiveEndDate: String? = null
    /** A product promotion's items that still have units. */
    @JvmField var items: List<BuyerPromotionItem?>? = null

    companion object {
        const val TYPE_CODE = 0
        const val TYPE_PRODUCT = 1
    }
}
