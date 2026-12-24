package id.laukpauk.data.model.cart;

import androidx.annotation.Nullable;

import com.squareup.moshi.Json;

import java.util.List;

/** The signed-in buyer's cart of {@code GET/POST buyer/cart} ({@code data}): one row per product variant. */
public class BuyerCart {
    /** All zeros while the buyer has no cart yet. */
    @Nullable public String id;
    @Json(name = "user_id")
    @Nullable public String userId;
    /** Total quantity of all items. */
    public long quantity;
    @Nullable public List<BuyerCartItem> items;
    /** The gift the cart reached (it goes with the order); null without one or while gifts are off. */
    @Nullable public id.laukpauk.data.model.gift.Gift gift;
    /** The variants a save with {@code skip_unavailable} left out (gone or out of stock); null otherwise. */
    @Json(name = "skipped_product_variant_ids")
    @Nullable public List<String> skippedProductVariantIds;

    /** The cart's value: the sum of the items' {@link BuyerCartItem#lineTotal()}. */
    public long total() {
        long sum = 0;
        if (items != null) {
            for (BuyerCartItem item : items) {
                if (item != null) {
                    sum += item.lineTotal();
                }
            }
        }
        return sum;
    }
}
