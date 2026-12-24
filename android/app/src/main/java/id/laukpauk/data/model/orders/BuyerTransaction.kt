package id.laukpauk.data.model.orders

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** A buyer's transaction of `buyer/transactions` (create, list rows and detail). */
@JsonClass(generateAdapter = true)
class BuyerTransaction {
    var id: String? = null
    @Json(name = "reference_number") var referenceNumber: String? = null
    var status: Int = 0
    @Json(name = "sub_status") var subStatus: Int = 0
    @Json(name = "recipient_name") var recipientName: String? = null
    @Json(name = "recipient_mobile_phone") var recipientMobilePhone: String? = null
    @Json(name = "buyer_note") var buyerNote: String? = null
    /** The gift that came with the order (a copy of its name, description and picture); null without one. */
    @Json(name = "gift_name") var giftName: String? = null
    @Json(name = "gift_description") var giftDescription: String? = null
    @Json(name = "gift_photo_url") var giftPhoto: String? = null
    /** The items' total. */
    @Json(name = "shopping_cost") var shoppingCost: Long = 0
    /** 0 = delivery cost, 1 = shopping cost; null without a voucher. */
    @Json(name = "voucher_type") var voucherType: Int? = null
    @Json(name = "voucher_discount") var voucherDiscount: Long = 0
    @Json(name = "points_discount") var pointsDiscount: Long = 0
    @Json(name = "wallet_discount") var walletDiscount: Long = 0
    @Json(name = "delivery_estimated_cost") var deliveryEstimatedCost: Long = 0
    @Json(name = "delivery_street_address") var deliveryStreetAddress: String? = null
    @Json(name = "delivery_street_address_note") var deliveryStreetAddressNote: String? = null
    /** e.g. "2026-11-26T07:00:00+07:00". */
    @Json(name = "delivery_datetime") var deliveryDatetime: String? = null
    /** What is left to pay after the discounts; 0 when the order is already paid. */
    @Json(name = "payment_amount") var paymentAmount: Long = 0
    /** e.g. "2026-11-26T00:34:00+07:00"; null when nothing is left to pay. */
    @Json(name = "payment_due_date") var paymentDueDate: String? = null
    @Json(name = "payment_channel_id") var paymentChannelId: String? = null
    @Json(name = "payment_channel_name") var paymentChannelName: String? = null
    /** How the buyer pays: [PAYMENT_TYPE_CODE], [PAYMENT_TYPE_QR] or [PAYMENT_TYPE_REDIRECT]. */
    @Json(name = "payment_type") var paymentType: Int? = null
    /** A virtual account number or store payment code to copy, or the QRIS string to draw. */
    @Json(name = "payment_code") var paymentCode: String? = null
    /** A page to pay on (or the gateway's "how to pay" page). */
    @Json(name = "payment_url") var paymentUrl: String? = null
    /** The gateway's steps to pay; null when it gives none. */
    @Json(name = "payment_instructions") var paymentInstructions: PaymentInstructions? = null
    /** The payment gateway: 0 Xendit, 1 Kasera Pay, 2 DOKU; null without a gateway payment. */
    @Json(name = "payment_gateway") var paymentGateway: Int? = null
    /** 0 pending, 1 paid, 2 failed, 3 expired, 4 cancelled; null without a gateway payment. */
    @Json(name = "payment_status") var paymentStatus: Int? = null

    /** `payment_instructions`: a title and the steps, shown as they are. */
    @JsonClass(generateAdapter = true)
    class PaymentInstructions {
        var title: String? = null
        var steps: List<String?>? = null
    }
    @Json(name = "created_at") var createdAt: String? = null
    @Json(name = "cancellation_reason") var cancellationReason: String? = null
    /** The buyer's complaint when confirming the order arrived; null without one. */
    var complaint: String? = null
    /** The amount after the seller's revisions (out-of-stock lines, changed quantities). */
    @Json(name = "revised_payment_amount") var revisedPaymentAmount: Long = 0
    /** What the seller's revisions took off the payment, credited to the wallet when the order completes. */
    @Json(name = "revision_refund") var revisionRefund: Long = 0
    /** What a cancellation gave back to the wallet and points (saved with those history rows); 0 otherwise. */
    @Json(name = "cancellation_refund") var cancellationRefund: Long = 0
    @Json(name = "points_refund") var pointsRefund: Long = 0
    var items: List<BuyerTransactionItem?>? = null

    val isCancelled: Boolean
        get() = status == STATUS_CANCELLED

    /** "Pesan Lagi" (Repeat Order: its items into the cart) for a completed or cancelled order. */
    fun canOrderAgain(): Boolean = status == STATUS_COMPLETED || status == STATUS_CANCELLED

    /** The status to show: the sub-status when it says more (a cancellation request, a receipt, a complaint). */
    fun displayStatus(): Int = when (subStatus) {
        STATUS_CANCELLATION_REQUESTED, STATUS_RECEIVED, STATUS_COMPLAINED -> subStatus
        else -> status
    }

    /** The voucher reduced the delivery cost (else the shopping cost). */
    val isDeliveryVoucher: Boolean
        get() = voucherType == 0

    companion object {
        const val STATUS_PENDING = 0
        const val STATUS_PAID = 1
        /** Sub-status only: the buyer asked to cancel a paid order (the status stays paid). */
        const val STATUS_CANCELLATION_REQUESTED = 2
        const val STATUS_PROCESSED = 3
        const val STATUS_SHIPPED = 4
        /** Sub-status only: the buyer confirmed a shipped order arrived (the status stays shipped). */
        const val STATUS_RECEIVED = 5
        /** Sub-status only: the buyer complained about a shipped order (the status stays shipped). */
        const val STATUS_COMPLAINED = 6
        const val STATUS_COMPLETED = 7
        const val STATUS_CANCELLED = 8
        /** The values `status` takes (the others are only ever a `sub_status`). */
        val STATUSES = intArrayOf(
            STATUS_PENDING, STATUS_PAID, STATUS_PROCESSED, STATUS_SHIPPED, STATUS_COMPLETED, STATUS_CANCELLED,
        )
        const val PAYMENT_TYPE_CODE = 0
        const val PAYMENT_TYPE_QR = 1
        const val PAYMENT_TYPE_REDIRECT = 2
    }
}
