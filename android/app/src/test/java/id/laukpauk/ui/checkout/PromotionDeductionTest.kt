package id.laukpauk.ui.checkout

import id.laukpauk.data.model.promotion.BuyerPromotion
import id.laukpauk.data.model.promotion.BuyerPromotionResponses
import id.laukpauk.data.remote.ApiClient
import id.laukpauk.ui.checkout.CheckoutSummary.Companion.promotionDeduction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The promo code: `GET buyer/promotions/:promo_code` and its discount off the shopping cost. */
class PromotionDeductionTest {

    private fun promotion(discount: Long) = BuyerPromotion().also { it.discount = discount }

    @Test
    fun `reads the promotion`() {
        val json = """{"status_code":200,"status":"OK","message":"","data":{"id":"p1","record_status":1,"name":"Hemat",
            "code":"HEMAT-10","deleted_code":null,"description":"","discount":10000,"quota_per_buyer":2,
            "effective_start_date":"2026-11-01T00:00:00+07:00","effective_end_date":"2026-12-01T00:00:00+07:00","usages":1}}"""
        val p = ApiClient.createMoshi().adapter(BuyerPromotionResponses.One::class.java).fromJson(json)!!.data!!
        assertEquals("p1", p.id)
        assertEquals("HEMAT-10", p.code)
        assertEquals(10000, p.discount)
        assertEquals(2, p.quotaPerBuyer)
        assertEquals(1, p.usages)
    }

    @Test
    fun `the discount comes off the shopping cost up to what is left`() {
        assertEquals(10000, promotionDeduction(promotion(10000), 50000))
        assertEquals(8000, promotionDeduction(promotion(10000), 8000))
        assertEquals(0, promotionDeduction(promotion(10000), -500))
        assertEquals(0, promotionDeduction(null, 50000))
    }

    @Test
    fun `the code's format matches the backend`() {
        assertTrue(CheckoutViewModel.isPromoCodeFormat("HEMAT-10"))
        assertFalse(CheckoutViewModel.isPromoCodeFormat("HEMAT 10"))
        assertFalse(CheckoutViewModel.isPromoCodeFormat("a/b"))
        assertFalse(CheckoutViewModel.isPromoCodeFormat(""))
    }
}
