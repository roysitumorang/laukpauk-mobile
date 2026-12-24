package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import id.laukpauk.data.Resource
import id.laukpauk.data.model.cart.BuyerCartItem
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.data.model.payment.PaymentChannel
import id.laukpauk.data.model.payment.PaymentChannelsResponse
import id.laukpauk.data.remote.PaymentApi

/** Payment channels and placing the order (`buyer/payment_channels`, `POST buyer/transactions`). */
class PaymentRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: PaymentApi = api(PaymentApi::class.java)

    /** The payment channels for the amount to pay (`GET buyer/payment_channels?amount=...`). */
    fun getPaymentChannels(amount: Long): LiveData<Resource<List<PaymentChannel>>> =
        load(api.buyerPaymentChannels(amount.coerceAtLeast(0))) { channels(it) }

    /** What the checkout sends with the order; see [transactionBody]. */
    class Order {
        @JvmField var cartId: String? = null
        @JvmField var cartItems: List<BuyerCartItem?>? = null
        @JvmField var recipientName: String? = null
        @JvmField var recipientMobilePhone: String? = null
        @JvmField var buyerNote: String? = null
        @JvmField var deliveryAddressId: String? = null
        /** The chosen delivery time exactly as `GET buyer/delivery_plans/now` sent it. */
        @JvmField var deliveryDatetime: String? = null
        @JvmField var pointsDiscounted: Boolean = false
        @JvmField var voucherId: String? = null
        /** The promotion of a valid promo code (`GET buyer/promotions/:promo_code`). */
        @JvmField var promotionId: String? = null
        @JvmField var walletAmount: Long = 0
        @JvmField var paymentChannelId: String? = null
    }

    /**
     * `POST buyer/transactions`: success carries the transaction; an error carries the backend's `message` (e.g.
     * "voucher_id: quota exceeded").
     */
    fun createTransaction(order: Order, callback: ResultCallback<BuyerTransaction>) {
        enqueue(api.createTransaction(transactionBody(order)), { it?.data }, callback)
    }

    companion object {

        /** `data` of `GET buyer/payment_channels`, never null. */
        internal fun channels(body: PaymentChannelsResponse?): List<PaymentChannel> =
            body?.data.orEmpty().filterNotNull()

        /**
         * The request body: `cart_id` and `items[]` (`cart_item_id`, `buyer_note`) of `GET buyer/cart`, the recipient,
         * `buyer_note`, `delivery_address_id`, `delivery_datetime`, either `points_discounted` or `voucher_id`,
         * `promotion_id` (a valid promo code), the wallet (`wallet_discounted`, `wallet_amount`) and
         * `payment_channel_id` (the id of the chosen channel).
         */
        internal fun transactionBody(o: Order): Map<String, Any?> = buildMap {
            put("cart_id", o.cartId.orEmpty())
            put("items", o.cartItems.orEmpty().filter { it?.id != null }.map {
                mapOf("cart_item_id" to it?.id, "buyer_note" to it?.note.orEmpty().trim())
            })
            put("recipient_name", o.recipientName.orEmpty().trim())
            put("recipient_mobile_phone", o.recipientMobilePhone.orEmpty().trim())
            put("buyer_note", o.buyerNote.orEmpty().trim())
            put("delivery_address_id", o.deliveryAddressId.orEmpty())
            put("delivery_datetime", o.deliveryDatetime.orEmpty())
            put("points_discounted", o.pointsDiscounted)
            if (!o.pointsDiscounted && !o.voucherId.isNullOrEmpty()) {
                put("voucher_id", o.voucherId)
            }
            if (!o.promotionId.isNullOrEmpty()) {
                put("promotion_id", o.promotionId)
            }
            put("wallet_discounted", o.walletAmount > 0)
            put("wallet_amount", o.walletAmount.coerceAtLeast(0))
            if (!o.paymentChannelId.isNullOrEmpty()) {
                put("payment_channel_id", o.paymentChannelId)
            }
        }
    }
}
