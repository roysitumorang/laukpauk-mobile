package id.laukpauk.data.model.gift

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * A gift the seller adds to an order (`GET buyer/gifts`, the cart's `gift`): a cart reaching its
 * `minimum_purchase` while it is valid gets it, and the order takes it.
 */
@JsonClass(generateAdapter = true)
class Gift {
    @JvmField var id: String? = null
    @JvmField var name: String? = null
    @JvmField var description: String? = null
    /** Full URL of the picture (`photo_url`); null without one. */
    @Json(name = "photo_url") @JvmField var photo: String? = null
    @Json(name = "minimum_purchase") @JvmField var minimumPurchase: Long = 0
    @Json(name = "valid_from") @JvmField var validFrom: String? = null
    @Json(name = "valid_until") @JvmField var validUntil: String? = null
}
