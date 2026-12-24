package id.laukpauk.data.model.checkout

import id.laukpauk.data.model.cart.BuyerCartItem

/**
 * Everything the Checkout screen needs once the cart total is known. Assembled by CheckoutRepository from several
 * requests.
 */
class CheckoutInit {
    /** [shoppingTotal] > 0; false = nothing to check out. */
    var enough: Boolean = false
    /** The delivery cost is known (the delivery address and `buyer/setting` arrived). */
    var complete: Boolean = false
    /** The buyer cart's total (`GET buyer/cart`: Σ unit price × quantity), worked out by the app. */
    var shoppingTotal: Long = 0
    /** Delivery cost: [distanceKm] × [deliveryCostPerKm]. */
    var totalShippingFee: Long = 0
    /** `distance_km` of the delivery address. */
    var distanceKm: Long = 0
    /** `delivery_cost_per_km` of `GET buyer/setting`. */
    var deliveryCostPerKm: Long = 0
    /** `id` of `GET buyer/cart`. */
    var cartId: String? = null
    /** The cart lines of `GET buyer/cart` (their ids and notes go with the order). */
    var cartItems: List<BuyerCartItem?>? = null
    /** `id` of the chosen delivery address. */
    var deliveryAddressId: String? = null
    /** `voucher_enabled` of `GET buyer/setting`. */
    var voucherEnabled: Boolean = false
    var goodsCount: Long = 0
    var myWalletTotal: Long = 0
    var point: Long = 0
    var shippingFeeExplanation: String? = ""
    var name: String? = ""
    var phoneNumber: String? = ""
    var address: String? = ""
}
