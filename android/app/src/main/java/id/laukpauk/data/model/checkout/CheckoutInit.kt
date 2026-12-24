package id.laukpauk.data.model.checkout

import id.laukpauk.data.model.cart.BuyerCartItem

/**
 * Everything the Checkout screen needs once the cart total is known. Assembled by CheckoutRepository from several
 * requests.
 */
class CheckoutInit {
    /** [shoppingTotal] > 0; false = nothing to check out. */
    @JvmField var enough: Boolean = false
    /** The delivery cost is known (the delivery address and `buyer/setting` arrived). */
    @JvmField var complete: Boolean = false
    /** The buyer cart's total (`GET buyer/cart`: Σ unit price × quantity), worked out by the app. */
    @JvmField var shoppingTotal: Long = 0
    /** Delivery cost: [distanceKm] × [deliveryCostPerKm]. */
    @JvmField var totalShippingFee: Long = 0
    /** `distance_km` of the delivery address. */
    @JvmField var distanceKm: Long = 0
    /** `delivery_cost_per_km` of `GET buyer/setting`. */
    @JvmField var deliveryCostPerKm: Long = 0
    /** `id` of `GET buyer/cart`. */
    @JvmField var cartId: String? = null
    /** The cart lines of `GET buyer/cart` (their ids and notes go with the order). */
    @JvmField var cartItems: List<BuyerCartItem?>? = null
    /** `id` of the chosen delivery address. */
    @JvmField var deliveryAddressId: String? = null
    /** `voucher_enabled` of `GET buyer/setting`. */
    @JvmField var voucherEnabled: Boolean = false
    @JvmField var goodsCount: Long = 0
    @JvmField var myWalletTotal: Long = 0
    @JvmField var point: Long = 0
    @JvmField var shippingFeeExplanation: String? = ""
    @JvmField var name: String? = ""
    @JvmField var phoneNumber: String? = ""
    @JvmField var address: String? = ""
}
