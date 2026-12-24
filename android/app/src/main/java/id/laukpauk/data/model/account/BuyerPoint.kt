package id.laukpauk.data.model.account

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** One row of `GET buyer/points`: points the buyer gained (referral, shopping) or spent on a transaction. */
@JsonClass(generateAdapter = true)
class BuyerPoint {
    @JvmField var id: String? = null
    @Json(name = "point_type") @JvmField var pointType: Int = 0
    @JvmField var amount: Long = 0
    @JvmField var description: String? = null
    @Json(name = "transaction_reference_number") @JvmField var transactionReferenceNumber: String? = null
    @Json(name = "created_at") @JvmField var createdAt: String? = null

    /** `GET buyer/points`: the backend envelope; `data` is a page. */
    @JsonClass(generateAdapter = true)
    class Envelope {
        @JvmField var data: Page? = null
    }

    @JsonClass(generateAdapter = true)
    class Page {
        @JvmField var links: Links? = null
        @JvmField var rows: List<BuyerPoint?>? = null
    }

    /** `next` is the full URL of the next page; empty on the last one. */
    @JsonClass(generateAdapter = true)
    class Links {
        @JvmField var next: String? = null
    }

    companion object {
        /** `point_type`: a referral code's points (the owner's or the user's). */
        const val TYPE_REFERRAL = 0
        /** Shopping points of a period. */
        const val TYPE_SHOPPING = 1
        /** Points spent on a transaction (a negative amount). */
        const val TYPE_SPENT = 2
        /** Points given back when the transaction they were spent on is cancelled. */
        const val TYPE_REFUND = 3
    }
}
