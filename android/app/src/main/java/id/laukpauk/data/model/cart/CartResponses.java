package id.laukpauk.data.model.cart;

import androidx.annotation.Nullable;

/** Response wrappers of the cart endpoints. */
public final class CartResponses {
    private CartResponses() {}

    /** {@code GET/POST buyer/cart}: the backend envelope; the cart is in {@code data}. */
    public static final class BuyerCartEnvelope {
        @Nullable public BuyerCart data;
    }
}
