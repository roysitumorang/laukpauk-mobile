package id.laukpauk.data.model.account

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** One row of `GET buyer/wallets`: a change to the buyer's wallet (signed; the wallet is their sum). */
@JsonClass(generateAdapter = true)
class BuyerWallet {
    @JvmField var id: String? = null
    @Json(name = "wallet_transfer_type") @JvmField var walletTransferType: Int = 0
    @JvmField var amount: Long = 0
    @JvmField var description: String? = null
    @Json(name = "transaction_reference_number") @JvmField var transactionReferenceNumber: String? = null
    @Json(name = "created_at") @JvmField var createdAt: String? = null

    /** `GET buyer/wallets`: the backend envelope; `data` is a page. */
    @JsonClass(generateAdapter = true)
    class Envelope {
        @JvmField var data: Page? = null
    }

    @JsonClass(generateAdapter = true)
    class Page {
        @JvmField var links: Links? = null
        @JvmField var rows: List<BuyerWallet?>? = null
    }

    /** `next` is the full URL of the next page; empty on the last one. */
    @JsonClass(generateAdapter = true)
    class Links {
        @JvmField var next: String? = null
    }

    companion object {
        /** `wallet_transfer_type`: spent on a transaction (a negative amount). */
        const val TYPE_PAYMENT = 0
        /** Given back when a transaction is cancelled. */
        const val TYPE_CANCELLATION_REFUND = 1
        /** What the seller's revisions took off a completed transaction. */
        const val TYPE_REVISION_REFUND = 2
        /** Moved to the buyer's bank account (a negative amount). */
        const val TYPE_PAYOUT = 3
        /** A rejected payout given back. */
        const val TYPE_PAYOUT_REJECTED = 4
    }
}
