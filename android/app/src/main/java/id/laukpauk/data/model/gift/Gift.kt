package id.laukpauk.data.model.gift;

import androidx.annotation.Nullable;

import com.squareup.moshi.Json;

/**
 * A gift the seller adds to an order ({@code GET buyer/gifts}, the cart's {@code gift}): a cart reaching its
 * {@code minimum_purchase} while it is valid gets it, and the order takes it.
 */
public class Gift {
    public String id;
    @Nullable public String name;
    @Nullable public String description;
    /** Full URL of the picture ({@code photo_url}); null without one. */
    @Json(name = "photo_url")
    @Nullable public String photo;
    @Json(name = "minimum_purchase")
    public long minimumPurchase;
    @Json(name = "valid_from")
    @Nullable public String validFrom;
    @Json(name = "valid_until")
    @Nullable public String validUntil;
}
