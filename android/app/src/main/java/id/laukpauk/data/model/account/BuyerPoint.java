package id.laukpauk.data.model.account;

import androidx.annotation.Nullable;

import com.squareup.moshi.Json;

import java.util.List;

/** One row of {@code GET buyer/points}: points the buyer gained (referral, shopping) or spent on a transaction. */
public class BuyerPoint {
    /** {@code point_type}: a referral code's points (the owner's or the user's). */
    public static final int TYPE_REFERRAL = 0;
    /** Shopping points of a period. */
    public static final int TYPE_SHOPPING = 1;
    /** Points spent on a transaction (a negative amount). */
    public static final int TYPE_SPENT = 2;
    /** Points given back when the transaction they were spent on is cancelled. */
    public static final int TYPE_REFUND = 3;

    public String id;
    @Json(name = "point_type")
    public int pointType;
    public long amount;
    public String description;
    @Json(name = "transaction_reference_number")
    @Nullable public String transactionReferenceNumber;
    @Json(name = "created_at")
    public String createdAt;

    /** {@code GET buyer/points}: the backend envelope; {@code data} is a page. */
    public static class Envelope {
        @Nullable public Page data;
    }

    public static class Page {
        @Nullable public Links links;
        @Nullable public List<BuyerPoint> rows;
    }

    /** {@code next} is the full URL of the next page; empty on the last one. */
    public static class Links {
        @Nullable public String next;
    }
}
