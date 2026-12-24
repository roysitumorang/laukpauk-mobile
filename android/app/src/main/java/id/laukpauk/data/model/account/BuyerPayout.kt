package id.laukpauk.data.model.account

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** A payout of `buyer/payouts`: wallet money the buyer asked to move to their bank account. */
@JsonClass(generateAdapter = true)
class BuyerPayout {
    @JvmField var id: String? = null
    @JvmField var status: Int = 0
    @JvmField var amount: Long = 0
    @Json(name = "bank_name") @JvmField var bankName: String? = null
    @Json(name = "bank_account_number") @JvmField var bankAccountNumber: String? = null
    @Json(name = "bank_account_holder") @JvmField var bankAccountHolder: String? = null
    @JvmField var note: String? = null
    @Json(name = "transfer_reference") @JvmField var transferReference: String? = null
    @Json(name = "rejection_reason") @JvmField var rejectionReason: String? = null
    @Json(name = "created_at") @JvmField var createdAt: String? = null

    /** `POST buyer/payouts`: the backend envelope; the payout is in `data`. */
    @JsonClass(generateAdapter = true)
    class One {
        @JvmField var data: BuyerPayout? = null
    }

    /** `GET buyer/payouts`: the backend envelope; `data` is a page. */
    @JsonClass(generateAdapter = true)
    class Envelope {
        @JvmField var data: Page? = null
    }

    @JsonClass(generateAdapter = true)
    class Page {
        @JvmField var rows: List<BuyerPayout?>? = null
    }

    companion object {
        /** Waiting for the seller, who transfers it. */
        const val STATUS_PENDING = 0
        /** Transferred by the seller (`transfer_reference`). */
        const val STATUS_APPROVED = 1
        /** Rejected (`rejection_reason`); the amount went back to the wallet. */
        const val STATUS_REJECTED = 2
    }
}
