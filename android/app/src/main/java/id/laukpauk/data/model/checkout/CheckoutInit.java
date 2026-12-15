package id.laukpauk.data.model.checkout;



import androidx.annotation.Nullable;


/**
 * Everything the Checkout screen needs once the cart total is known (legacy
 * CheckoutActivity._dataInitialization). Assembled by CheckoutRepository from several requests.
 */
public class CheckoutInit {
    /** {@link #shoppingTotal} > 0; false = nothing to check out. */
    public boolean enough;
    /** The delivery cost is known (the delivery address and {@code buyer/setting} arrived). */
    public boolean complete;
    /** The buyer cart's total ({@code GET buyer/cart}: Σ unit price × quantity), worked out by the app. */
    public long shoppingTotal;
    /** Delivery cost: {@link #distanceKm} × {@link #deliveryCostPerKm}. */
    public long totalShippingFee;
    /** {@code distance_km} of the delivery address. */
    public long distanceKm;
    /** {@code delivery_cost_per_km} of {@code GET buyer/setting}. */
    public long deliveryCostPerKm;
    /** {@code id} of {@code GET buyer/cart}. */
    @Nullable public String cartId;
    /** The cart lines of {@code GET buyer/cart} (their ids and notes go with the order). */
    @Nullable public java.util.List<id.laukpauk.data.model.cart.BuyerCartItem> cartItems;
    /** {@code id} of the chosen delivery address. */
    @Nullable public String deliveryAddressId;
    /** {@code voucher_enabled} of {@code GET buyer/setting}. */
    public boolean voucherEnabled;
    public long goodsCount;
    public long myWalletTotal;
    public long point;
    public String shippingFeeExplanation = "";
    public String name = "";
    public String phoneNumber = "";
    public String address = "";
}
