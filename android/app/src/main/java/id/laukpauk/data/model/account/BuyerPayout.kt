package id.laukpauk.data.model.account

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** A payout of `buyer/payouts`: wallet money the buyer asked to move to their bank account. */
@JsonClass(generateAdapter = true)
class BuyerPayout {
    var id: String? = null
    var status: Int = 0
    var amount: Long = 0
    @Json(name = "bank_name") var bankName: String? = null
    @Json(name = "bank_account_number") var bankAccountNumber: String? = null
    @Json(name = "bank_account_holder") var bankAccountHolder: String? = null
    var note: String? = null
    @Json(name = "transfer_reference") var transferReference: String? = null
    @Json(name = "rejection_reason") var rejectionReason: String? = null
    @Json(name = "created_at") var createdAt: String? = null

    /** `POST buyer/payouts`: the backend envelope; the payout is in `data`. */
    @JsonClass(generateAdapter = true)
    class One {
        var data: BuyerPayout? = null
    }

    /** `GET buyer/payouts`: the backend envelope; `data` is a page. */
    @JsonClass(generateAdapter = true)
    class Envelope {
        var data: Page? = null
    }

    @JsonClass(generateAdapter = true)
    class Page {
        var rows: List<BuyerPayout?>? = null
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
