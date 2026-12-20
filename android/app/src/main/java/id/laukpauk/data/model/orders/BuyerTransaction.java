package id.laukpauk.data.model.orders;

import androidx.annotation.Nullable;

import com.squareup.moshi.Json;

import java.util.List;

/** A buyer's transaction of {@code buyer/transactions} (create, list rows and detail). */
public class BuyerTransaction {
    public static final int STATUS_PENDING = 0;
    public static final int STATUS_PAID = 1;
    /** Sub-status only: the buyer asked to cancel a paid order (the status stays paid). */
    public static final int STATUS_CANCELLATION_REQUESTED = 2;
    public static final int STATUS_PROCESSED = 3;
    public static final int STATUS_SHIPPED = 4;
    /** Sub-status only: the buyer confirmed a shipped order arrived (the status stays shipped). */
    public static final int STATUS_RECEIVED = 5;
    /** Sub-status only: the buyer complained about a shipped order (the status stays shipped). */
    public static final int STATUS_COMPLAINED = 6;
    public static final int STATUS_COMPLETED = 7;
    public static final int STATUS_CANCELLED = 8;
    /** The values {@code status} takes (the others are only ever a {@code sub_status}). */
    public static final int[] STATUSES = {STATUS_PENDING, STATUS_PAID, STATUS_PROCESSED, STATUS_SHIPPED,
            STATUS_COMPLETED, STATUS_CANCELLED};

    @Nullable public String id;
    @Json(name = "reference_number")
    @Nullable public String referenceNumber;
    public int status;
    @Json(name = "sub_status")
    public int subStatus;
    @Json(name = "recipient_name")
    @Nullable public String recipientName;
    @Json(name = "recipient_mobile_phone")
    @Nullable public String recipientMobilePhone;
    @Json(name = "buyer_note")
    @Nullable public String buyerNote;
    /** The gift that came with the order (a copy of its name, description and picture); null without one. */
    @Json(name = "gift_name")
    @Nullable public String giftName;
    @Json(name = "gift_description")
    @Nullable public String giftDescription;
    @Json(name = "gift_photo_url")
    @Nullable public String giftPhoto;
    /** The items' total. */
    @Json(name = "shopping_cost")
    public long shoppingCost;
    /** 0 = delivery cost, 1 = shopping cost; null without a voucher. */
    @Json(name = "voucher_type")
    @Nullable public Integer voucherType;
    @Json(name = "voucher_discount")
    public long voucherDiscount;
    @Json(name = "points_discount")
    public long pointsDiscount;
    @Json(name = "wallet_discount")
    public long walletDiscount;
    @Json(name = "delivery_estimated_cost")
    public long deliveryEstimatedCost;
    @Json(name = "delivery_street_address")
    @Nullable public String deliveryStreetAddress;
    @Json(name = "delivery_street_address_note")
    @Nullable public String deliveryStreetAddressNote;
    /** e.g. "2026-11-26T07:00:00+07:00". */
    @Json(name = "delivery_datetime")
    @Nullable public String deliveryDatetime;
    /** What is left to pay after the discounts; 0 when the order is already paid. */
    @Json(name = "payment_amount")
    public long paymentAmount;
    /** e.g. "2026-11-26T00:34:00+07:00"; null when nothing is left to pay. */
    @Json(name = "payment_due_date")
    @Nullable public String paymentDueDate;
    @Json(name = "payment_channel_id")
    @Nullable public String paymentChannelId;
    @Json(name = "payment_channel_name")
    @Nullable public String paymentChannelName;
    /** How the buyer pays: {@link #PAYMENT_TYPE_CODE}, {@link #PAYMENT_TYPE_QR} or {@link #PAYMENT_TYPE_REDIRECT}. */
    @Json(name = "payment_type")
    @Nullable public Integer paymentType;
    /** A virtual account number or store payment code to copy, or the QRIS string to draw. */
    @Json(name = "payment_code")
    @Nullable public String paymentCode;
    /** A page to pay on (or the gateway's "how to pay" page). */
    @Json(name = "payment_url")
    @Nullable public String paymentUrl;
    /** The gateway's steps to pay; null when it gives none. */
    @Json(name = "payment_instructions")
    @Nullable public PaymentInstructions paymentInstructions;
    /** The payment gateway: 0 Xendit, 1 Kasera Pay, 2 DOKU; null without a gateway payment. */
    @Json(name = "payment_gateway")
    @Nullable public Integer paymentGateway;
    /** 0 pending, 1 paid, 2 failed, 3 expired, 4 cancelled; null without a gateway payment. */
    @Json(name = "payment_status")
    @Nullable public Integer paymentStatus;

    public static final int PAYMENT_TYPE_CODE = 0;
    public static final int PAYMENT_TYPE_QR = 1;
    public static final int PAYMENT_TYPE_REDIRECT = 2;

    /** {@code payment_instructions}: a title and the steps, shown as they are. */
    public static class PaymentInstructions {
        @Nullable public String title;
        @Nullable public java.util.List<String> steps;
    }
    @Json(name = "created_at")
    @Nullable public String createdAt;
    @Json(name = "cancellation_reason")
    @Nullable public String cancellationReason;
    /** The buyer's complaint when confirming the order arrived; null without one. */
    @Nullable public String complaint;
    /** The amount after the seller's revisions (out-of-stock lines, changed quantities). */
    @Json(name = "revised_payment_amount")
    public long revisedPaymentAmount;
    /** What the seller's revisions took off the payment, credited to the wallet when the order completes. */
    @Json(name = "revision_refund")
    public long revisionRefund;
    /** What a cancellation gave back to the wallet and points (saved with those history rows); 0 otherwise. */
    @Json(name = "cancellation_refund")
    public long cancellationRefund;
    @Json(name = "points_refund")
    public long pointsRefund;
    @Nullable public List<BuyerTransactionItem> items;

    public boolean isCancelled() {
        return status == STATUS_CANCELLED;
    }

    /** "Pesan Lagi" (Repeat Order: its items into the cart) for a completed or cancelled order. */
    public boolean canOrderAgain() {
        return status == STATUS_COMPLETED || status == STATUS_CANCELLED;
    }

    /** The status to show: the sub-status when it says more (a cancellation request, a receipt, a complaint). */
    public int displayStatus() {
        return subStatus == STATUS_CANCELLATION_REQUESTED || subStatus == STATUS_RECEIVED
                || subStatus == STATUS_COMPLAINED ? subStatus : status;
    }

    /** The voucher reduced the delivery cost (else the shopping cost). */
    public boolean isDeliveryVoucher() {
        return voucherType != null && voucherType == 0;
    }
}
