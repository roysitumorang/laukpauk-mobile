package id.laukpauk.data.model.account;

import androidx.annotation.Nullable;

import com.squareup.moshi.Json;

import java.util.List;

/** A payout of {@code buyer/payouts}: wallet money the buyer asked to move to their bank account. */
public class BuyerPayout {
    /** Waiting for the seller, who transfers it. */
    public static final int STATUS_PENDING = 0;
    /** Transferred by the seller ({@code transfer_reference}). */
    public static final int STATUS_APPROVED = 1;
    /** Rejected ({@code rejection_reason}); the amount went back to the wallet. */
    public static final int STATUS_REJECTED = 2;

    public String id;
    public int status;
    public long amount;
    @Json(name = "bank_name")
    public String bankName;
    @Json(name = "bank_account_number")
    public String bankAccountNumber;
    @Json(name = "bank_account_holder")
    public String bankAccountHolder;
    @Nullable public String note;
    @Json(name = "transfer_reference")
    @Nullable public String transferReference;
    @Json(name = "rejection_reason")
    @Nullable public String rejectionReason;
    @Json(name = "created_at")
    public String createdAt;

    /** {@code POST buyer/payouts}: the backend envelope; the payout is in {@code data}. */
    public static class One {
        @Nullable public BuyerPayout data;
    }

    /** {@code GET buyer/payouts}: the backend envelope; {@code data} is a page. */
    public static class Envelope {
        @Nullable public Page data;
    }

    public static class Page {
        @Nullable public List<BuyerPayout> rows;
    }
}
