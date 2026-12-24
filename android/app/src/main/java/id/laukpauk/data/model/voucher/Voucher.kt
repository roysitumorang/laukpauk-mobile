package id.laukpauk.data.model.voucher

import androidx.annotation.StringRes
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import id.laukpauk.R
import id.laukpauk.data.model.cart.BuyerCartItem
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

/** A buyer voucher (`GET buyer/vouchers` -> `data[]`). */
@JsonClass(generateAdapter = true)
class Voucher {
    @JvmField var id: String? = null
    @JvmField var name: String? = null
    /** Full URL of the picture (`photo_url`; `photo` is its file name). */
    @Json(name = "photo_url") @JvmField var photo: String? = null
    @Json(name = "minimum_purchase") @JvmField var minimumShopping: Long = 0
    /** The deduction in rupiah. */
    @Json(name = "discount") @JvmField var value: Long = 0
    /** How many times a buyer may use it. */
    @Json(name = "quota_per_buyer") @JvmField var quotaPerBuyer: Long = 0
    @Json(name = "voucher_type") @JvmField var voucherType: Int = 0
    @Json(name = "voucher_type_name") @JvmField var voucherTypeName: String? = null
    @JvmField var code: String? = null
    @JvmField var description: String? = null
    /** e.g. "2026-11-01T00:00:00+07:00". */
    @Json(name = "effective_start_date") @JvmField var effectiveStartDate: String? = null
    @Json(name = "effective_end_date") @JvmField var effectiveEndDate: String? = null
    /** Time of day with its UTC offset, e.g. "0001-01-01T08:00:00+07:00" (the date part is not used). */
    @Json(name = "effective_start_time") @JvmField var effectiveStartTime: String? = null
    @Json(name = "effective_end_time") @JvmField var effectiveEndTime: String? = null
    /**
     * The products the voucher doesn't apply to, with all their variants: their cart items count toward neither the
     * minimum purchase nor the discount. The list (`GET buyer/vouchers`) answers their ids, the detail also
     * their names and photos.
     */
    @Json(name = "excluded_products_count") @JvmField var excludedProductsCount: Long = 0
    @Json(name = "excluded_product_ids") @JvmField var excludedProductIds: List<String?>? = null
    @Json(name = "excluded_products") @JvmField var excludedProducts: List<ExcludedProduct?>? = null

    /** A product the voucher doesn't apply to (`excluded_products[]` of the detail). */
    @JsonClass(generateAdapter = true)
    class ExcludedProduct {
        @Json(name = "product_id") @JvmField var productId: String? = null
        @Json(name = "product_name") @JvmField var productName: String? = null
        @Json(name = "product_photo_url") @JvmField var productPhoto: String? = null
    }

    /** The voucher reduces the delivery cost; otherwise the shopping cost. */
    val isDeliveryCost: Boolean
        get() = voucherType == TYPE_DELIVERY_COST

    /** What the voucher reduces, as the screens name it (R.string.voucher_type_delivery or _shopping). */
    @StringRes
    fun typeLabel(): Int = if (isDeliveryCost) R.string.voucher_type_delivery else R.string.voucher_type_shopping

    /** The zone of the effective times: "WIB" (+07:00), "WITA" (+08:00), "WIT" (+09:00), otherwise "UTC±hh:mm". */
    fun zone(): String {
        val minutes = (offsetMillis(effectiveStartTime) ?: return "") / 60000
        return when (minutes) {
            7 * 60 -> "WIB"
            8 * 60 -> "WITA"
            9 * 60 -> "WIT"
            0 -> "UTC"
            else -> {
                val abs = Math.abs(minutes)
                String.format(Locale.US, "UTC%s%02d:%02d", if (minutes < 0) "-" else "+", abs / 60, abs % 60)
            }
        }
    }

    /** The UTC offset of an RFC 3339 time in milliseconds ("Z" is 0), or null. */
    private fun offsetMillis(value: String?): Int? {
        val v = value?.trim() ?: return null
        if (v.endsWith("Z", ignoreCase = true)) {
            return 0
        }
        val (sign, hours, minutes) = UTC_OFFSET.find(v)?.destructured ?: return null
        val total = hours.toInt() * 60 + minutes.toInt()
        return (if (sign == "-") -total else total) * 60000
    }

    /** The only check the app makes: the shopping cost is at least `minimum_purchase`. */
    fun canUse(shoppingCost: Long): Boolean = shoppingCost >= minimumShopping

    /** Whether a product is excluded from the voucher. */
    fun excludes(productId: String?): Boolean = productId != null && excludedProductIds?.contains(productId) == true

    /**
     * What the cart items the voucher applies to cost: what counts toward `minimum_purchase` and caps a
     * shopping cost discount. Without the items, the whole shopping cost.
     */
    fun eligibleShoppingCost(items: List<BuyerCartItem?>?, shoppingCost: Long): Long {
        if (items == null) {
            return shoppingCost
        }
        return items.filterNotNull().filterNot { excludes(it.productId) }.sumOf { it.lineTotal() }
    }

    /** How many cart items the voucher doesn't apply to. */
    fun excludedItemCount(items: List<BuyerCartItem?>?): Int =
        items.orEmpty().count { it != null && excludes(it.productId) }

    /**
     * The deduction: `discount`, up to the delivery cost when `voucher_type` is 0, otherwise up to the
     * shopping cost (pass the eligible one, [eligibleShoppingCost]).
     */
    fun deduction(shoppingCost: Long, deliveryCost: Long): Long =
        minOf(value, if (isDeliveryCost) deliveryCost else shoppingCost).coerceAtLeast(0)

    /** "08:00" .. "17:00" of the effective times (empty when missing). */
    fun timeFrom(): String = hourMinute(effectiveStartTime)

    fun timeUntil(): String = hourMinute(effectiveEndTime)

    /** "HH:mm:ss" of a Go time ("0000-01-01T08:00:00Z"), or null. */
    private fun hourMinute(value: String?): String {
        val time = value?.substringAfter('T') ?: return ""
        return if (time.length >= 8 && time[2] == ':' && time[5] == ':') time.substring(0, 5) else ""
    }

    /** `effective_start_date` as "1 November 2026" (empty when missing). */
    fun validFrom(): String = longDate(effectiveStartDate)

    /** `effective_end_date` as "30 November 2026" (empty when missing). */
    fun validUntil(): String = longDate(effectiveEndDate)

    /** "2026-11-01T..." as "1 November 2026"; "" when missing. */
    private fun longDate(date: String?): String {
        if (date == null || date.length < 10) {
            return ""
        }
        val day = date.substring(0, 10)
        return try {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            format.isLenient = false
            SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("id-ID")).format(format.parse(day)!!)
        } catch (e: ParseException) {
            day
        }
    }

    companion object {
        /** `voucher_type`: reduces the delivery cost. */
        const val TYPE_DELIVERY_COST = 0
        /** `voucher_type`: reduces the shopping cost. */
        const val TYPE_SHOPPING_COST = 1

        private val UTC_OFFSET = Regex("([+-])(\\d{2}):?(\\d{2})$")
    }
}
