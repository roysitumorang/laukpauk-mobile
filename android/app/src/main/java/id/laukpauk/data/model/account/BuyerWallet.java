package id.laukpauk.data.model.account;

import androidx.annotation.Nullable;

import com.squareup.moshi.Json;

import java.util.List;

/** One row of {@code GET buyer/wallets}: a change to the buyer's wallet (signed; the wallet is their sum). */
public class BuyerWallet {
    /** {@code wallet_transfer_type}: spent on a transaction (a negative amount). */
    public static final int TYPE_PAYMENT = 0;
    /** Given back when a transaction is cancelled. */
    public static final int TYPE_CANCELLATION_REFUND = 1;
    /** What the seller's revisions took off a completed transaction. */
    public static final int TYPE_REVISION_REFUND = 2;
    /** Moved to the buyer's bank account (a negative amount). */
    public static final int TYPE_PAYOUT = 3;
    /** A rejected payout given back. */
    public static final int TYPE_PAYOUT_REJECTED = 4;

    public String id;
    @Json(name = "wallet_transfer_type")
    public int walletTransferType;
    public long amount;
    public String description;
    @Json(name = "transaction_reference_number")
    @Nullable public String transactionReferenceNumber;
    @Json(name = "created_at")
    public String createdAt;

    /** {@code GET buyer/wallets}: the backend envelope; {@code data} is a page. */
    public static class Envelope {
        @Nullable public Page data;
    }

    public static class Page {
        @Nullable public Links links;
        @Nullable public List<BuyerWallet> rows;
    }

    /** {@code next} is the full URL of the next page; empty on the last one. */
    public static class Links {
        @Nullable public String next;
    }
}
