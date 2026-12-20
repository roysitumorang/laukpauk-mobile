package id.laukpauk.data.model.promotion;

import androidx.annotation.Nullable;

import com.squareup.moshi.Json;

/**
 * A promotion: a code ({@code promotion_type} 0, {@code GET buyer/promotions/:promo_code}), returned only while it
 * is active, within its dates and under the buyer's quota, whose {@code discount} comes off the shopping cost; or a
 * product promotion (1, {@code GET buyer/promotions} and {@code /:id}) with its {@link #items}.
 */
public class BuyerPromotion {
    public static final int TYPE_CODE = 0;
    public static final int TYPE_PRODUCT = 1;

    @Nullable public String id;
    @Json(name = "promotion_type")
    public int promotionType;
    @Nullable public String name;
    @Nullable public String code;
    @Nullable public String description;
    /** Flat amount off the shopping cost. */
    public long discount;
    @Json(name = "quota_per_buyer")
    public long quotaPerBuyer;
    /** How many times this buyer has used it. */
    public long usages;
    @Json(name = "effective_start_date")
    @Nullable public String effectiveStartDate;
    @Json(name = "effective_end_date")
    @Nullable public String effectiveEndDate;
    /** A product promotion's items that still have units. */
    @Nullable public java.util.List<BuyerPromotionItem> items;
}
