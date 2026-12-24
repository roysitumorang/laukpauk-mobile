package id.laukpauk.data.model.promotion;

import androidx.annotation.Nullable;

import com.squareup.moshi.Json;

/**
 * An item of a product promotion ({@code GET buyer/promotions}): a product variant at {@code promo_price}, its
 * {@code sale_price} less {@code promotion_discount}, at most {@code max_quantity_per_buyer} units in one order per
 * buyer. Checkout applies the price by itself to that variant in the cart; {@code bought}: this buyer already did.
 */
public class BuyerPromotionItem {
    @Nullable public String id;
    @Json(name = "promotion_id")
    @Nullable public String promotionId;
    @Json(name = "product_id")
    @Nullable public String productId;
    @Json(name = "product_name")
    @Nullable public String productName;
    /** Full URL of the product photo. */
    @Json(name = "product_photo_url")
    @Nullable public String productPhoto;
    @Json(name = "product_category_name")
    @Nullable public String productCategoryName;
    @Json(name = "product_variant_id")
    @Nullable public String productVariantId;
    @Json(name = "stock_unit")
    @Nullable public String stockUnit;
    @Json(name = "selling_price")
    public long sellingPrice;
    @Json(name = "sale_price")
    public long salePrice;
    @Json(name = "promotion_discount")
    public long promotionDiscount;
    @Json(name = "promo_price")
    public long promoPrice;
    @Nullable public String description;
    @Json(name = "max_quantity_per_buyer")
    public long maxQuantityPerBuyer;
    @Json(name = "total_quantity")
    public long totalQuantity;
    @Json(name = "sold_quantity")
    public long soldQuantity;
    @Nullable public Boolean bought;

    /** Not sent: the name of its promotion, set by the repository for the Promo grid. */
    @Nullable public transient String promotionName;

    public boolean isBought() {
        return Boolean.TRUE.equals(bought);
    }

    /** The saving against the selling price, in percent. */
    public double savingPercent() {
        return sellingPrice > 0 ? (double) (sellingPrice - promoPrice) / sellingPrice * 100 : 0;
    }
}
