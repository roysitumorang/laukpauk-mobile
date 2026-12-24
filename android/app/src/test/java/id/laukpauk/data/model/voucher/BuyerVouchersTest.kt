package id.laukpauk.data.model.voucher

import id.laukpauk.data.remote.parseJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** `GET buyer/vouchers?purchase=...`: the vouchers on the checkout page. */
class BuyerVouchersTest {

    private val vouchers = """{"status_code":200,"status":"OK","message":"","data":[{
        "id":"v1","record_status":1,"voucher_type":0,"voucher_type_name":"delivery cost",
        "target_audience":0,"target_audience_name":"all buyers","code":"ONGKIRHEMAT",
        "deleted_code":null,"photo":"v1.jpg","photo_url":"https://sadia.id/photos/v1.jpg","name":"Gratis Ongkir",
        "discount":10000,"minimum_purchase":50000,"quota_per_buyer":1,
        "effective_start_time":"0001-01-01T00:00:00Z","effective_end_time":"0001-01-01T23:59:59Z",
        "effective_start_date":"2026-11-01T00:00:00Z","effective_end_date":"2026-11-30T00:00:00Z",
        "description":"Hemat ongkir"},{"id":"v2","voucher_type":1,"code":null,
        "name":"Diskon Belanja","discount":5000,"minimum_purchase":25000}]}"""

    @Test
    fun readsTheVouchers() {
        val body = parseJson<VoucherResponses.BuyerVouchers>(vouchers)
        assertEquals(2, body.data!!.size)
        val v = body.data!![0]!!
        assertEquals("v1", v.id)
        assertEquals("Gratis Ongkir", v.name)
        assertEquals("ONGKIRHEMAT", v.code)
        assertEquals(10000, v.value)
        assertEquals(50000, v.minimumShopping)
        assertTrue(v.isDeliveryCost)
        assertEquals("https://sadia.id/photos/v1.jpg", v.photo)
        val shopping = body.data!![1]!!
        assertFalse(shopping.isDeliveryCost)
        assertNull(shopping.code)
        assertEquals(1, v.quotaPerBuyer)
        assertEquals("1 November 2026", v.validFrom())
        assertEquals("30 November 2026", v.validUntil())
        assertEquals("", shopping.validUntil())
    }

    @Test
    fun canUseOnlyChecksTheMinimumPurchase() {
        val v = first() // minimum Rp50.000
        assertTrue(v.canUse(50000))
        assertTrue(v.canUse(80000))
        assertFalse(v.canUse(49999))
    }

    @Test
    fun timesAndZone() {
        val v = first()
        v.effectiveStartTime = "0001-01-01T08:00:00+07:00"
        v.effectiveEndTime = "0001-01-01T17:00:00+07:00"
        assertEquals("08:00", v.timeFrom())
        assertEquals("17:00", v.timeUntil())
        assertEquals("WIB", v.zone())
    }

    @Test
    fun zoneNames() {
        val v = Voucher()
        v.effectiveStartTime = "0001-01-01T08:00:00+08:00"
        assertEquals("WITA", v.zone())
        v.effectiveStartTime = "0001-01-01T08:00:00+09:00"
        assertEquals("WIT", v.zone())
        v.effectiveStartTime = "0001-01-01T08:00:00Z"
        assertEquals("UTC", v.zone())
        v.effectiveStartTime = "0001-01-01T08:00:00-05:30"
        assertEquals("UTC-05:30", v.zone())
    }

    @Test
    fun deliveryVoucherReducesTheDeliveryCostOthersTheShoppingCost() {
        val delivery = first() // voucher_type 0, discount 10.000
        assertEquals(10000, delivery.deduction(80000, 15000))
        assertEquals(8000, delivery.deduction(80000, 8000))
        val shopping = Voucher()
        shopping.voucherType = Voucher.TYPE_SHOPPING_COST
        shopping.value = 10000
        assertEquals(10000, shopping.deduction(80000, 0))
        assertEquals(6000, shopping.deduction(6000, 15000))
    }

    private fun first(): Voucher = parseJson<VoucherResponses.BuyerVouchers>(vouchers).data!![0]!!
}
