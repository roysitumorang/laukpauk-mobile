package id.laukpauk.ui.checkout

import id.laukpauk.data.model.checkout.CheckoutInit
import id.laukpauk.data.model.promotion.BuyerPromotion
import id.laukpauk.data.model.voucher.Voucher

/** The totals of the Checkout screen. */
data class CheckoutSummary(
    val goodsCount: Long,
    /** The ordered goods, before anything is taken off. */
    val shoppingTotal: Long,
    val shippingFee: Long,
    val voucher: Voucher? = null,
    /** The goods the voucher applies to reach its minimum purchase. */
    val isVoucherUsable: Boolean = false,
    val voucherDiscount: Long = 0,
    /** How many cart items the voucher doesn't apply to (its excluded products). */
    val voucherExcludedItems: Int = 0,
    val promotionDiscount: Long = 0,
    val pointsDiscount: Long = 0,
    val walletDiscount: Long = 0,
) {
    /** What is left to pay. */
    val total: Long
        get() = shoppingTotal + shippingFee - voucherDiscount - promotionDiscount - pointsDiscount - walletDiscount

    companion object {

        /**
         * The voucher comes off the delivery cost or the shopping cost, then the promotion and the points off what is
         * left of the shopping cost; the wallet is always on and pays the rest, up to its balance.
         */
        fun of(init: CheckoutInit, voucher: Voucher?, usesPoints: Boolean, promotion: BuyerPromotion?): CheckoutSummary {
            // the items of the voucher's excluded products count toward neither its minimum nor its discount
            val eligible = voucher?.eligibleShoppingCost(init.cartItems, init.shoppingTotal) ?: 0
            val isUsable = voucher != null && eligible > 0 && voucher.canUse(eligible)
            val voucherDiscount = if (isUsable) voucher.deduction(eligible, init.totalShippingFee) else 0
            val shoppingVoucher = if (voucher?.isDeliveryCost == true) 0 else voucherDiscount
            val promotionDiscount = promotionDeduction(promotion, init.shoppingTotal - shoppingVoucher)
            val shoppingLeft = init.shoppingTotal - shoppingVoucher - promotionDiscount
            val summary = CheckoutSummary(
                init.goodsCount, init.shoppingTotal, init.totalShippingFee, voucher, isUsable, voucherDiscount,
                voucher?.excludedItemCount(init.cartItems) ?: 0, promotionDiscount,
                pointsDiscount = if (usesPoints) minOf(init.point, shoppingLeft) else 0,
            )
            return summary.copy(walletDiscount = walletDeduction(init.myWalletTotal, summary.total))
        }

        /** The promotion's discount, at most what is left of the shopping cost (never negative). */
        internal fun promotionDeduction(promotion: BuyerPromotion?, shoppingLeft: Long): Long =
            promotion?.discount?.coerceAtMost(shoppingLeft)?.coerceAtLeast(0) ?: 0

        /** What is left to pay, up to the wallet's balance (never negative). */
        internal fun walletDeduction(balance: Long, due: Long): Long = minOf(balance, due).coerceAtLeast(0)
    }
}
