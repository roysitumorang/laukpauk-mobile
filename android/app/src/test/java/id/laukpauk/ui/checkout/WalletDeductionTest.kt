package id.laukpauk.ui.checkout

import id.laukpauk.data.model.checkout.CheckoutInit
import id.laukpauk.data.model.voucher.Voucher
import id.laukpauk.ui.checkout.CheckoutSummary.Companion.walletDeduction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** The wallet is always on and has no minimum total: it pays what is left, up to the balance. */
class WalletDeductionTest {

    @Test
    fun `pays everything when the balance is enough`() = assertEquals(14000, walletDeduction(25000, 14000))

    @Test
    fun `pays up to the balance`() = assertEquals(10000, walletDeduction(10000, 14000))

    @Test
    fun `pays nothing without balance or due`() {
        assertEquals(0, walletDeduction(0, 14000))
        assertEquals(0, walletDeduction(10000, 0))
        assertEquals(0, walletDeduction(10000, -500))
    }

    private val init = CheckoutInit().apply {
        shoppingTotal = 50000
        totalShippingFee = 10000
        myWalletTotal = 3000
        point = 60000
    }

    @Test
    fun `points pay at most the goods, the wallet part of the delivery`() {
        val summary = CheckoutSummary.of(init, null, usesPoints = true, null)
        assertEquals(50000, summary.pointsDiscount)
        assertEquals(3000, summary.walletDiscount)
        assertEquals(7000, summary.total)
    }

    @Test
    fun `a voucher below its minimum takes nothing off`() {
        val voucher = Voucher().apply {
            voucherType = Voucher.TYPE_SHOPPING_COST
            value = 5000
            minimumShopping = 60000
        }
        val summary = CheckoutSummary.of(init, voucher, usesPoints = false, null)
        assertFalse(summary.isVoucherUsable)
        assertEquals(0, summary.voucherDiscount)
        assertEquals(57000, summary.total)
    }
}
