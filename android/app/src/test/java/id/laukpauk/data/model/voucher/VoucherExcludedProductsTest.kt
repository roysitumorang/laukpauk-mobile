package id.laukpauk.data.model.voucher

import id.laukpauk.data.model.cart.BuyerCartItem
import id.laukpauk.data.remote.parseJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A voucher's excluded products count toward neither its minimum purchase nor its discount. */
class VoucherExcludedProductsTest {

    private val listJson = """{"data":[{"id":"v1","voucher_type":1,"discount":20000,
        "minimum_purchase":10000,"excluded_products_count":1,"excluded_product_ids":["beras"]}]}"""

    private val detailJson = """{"data":{"id":"v1","voucher_type":1,"excluded_products_count":2,
        "excluded_product_ids":["beras","minyak"],"excluded_products":[
        {"product_id":"beras","product_name":"Beras 5 kg","product_photo":"b.webp",
        "product_photo_url":"https://sadia.id/images/b.webp","product_record_status":0},
        {"product_id":"minyak","product_name":"Minyak Goreng","product_photo":"m.webp",
        "product_photo_url":"https://sadia.id/images/m.webp","product_record_status":0}]}}"""

    private fun item(productId: String, price: Long, quantity: Long): BuyerCartItem {
        val item = BuyerCartItem()
        item.productId = productId
        item.sellingPrice = price
        item.quantity = quantity
        return item
    }

    private fun listed(): Voucher = parseJson<VoucherResponses.BuyerVouchers>(listJson).data!![0]!!

    @Test
    fun readsTheExcludedProducts() {
        val v = listed()
        assertEquals(1, v.excludedProductsCount)
        assertEquals(listOf("beras"), v.excludedProductIds)
        val detail = parseJson<VoucherResponses.BuyerVoucher>(detailJson).data!!
        assertEquals(2, detail.excludedProducts!!.size)
        assertEquals("Minyak Goreng", detail.excludedProducts!![1]!!.productName)
        assertEquals("https://sadia.id/images/b.webp", detail.excludedProducts!![0]!!.productPhoto)
    }

    @Test
    fun onlyTheItemsItAppliesToCount() {
        val v = listed()
        val cart = listOf(item("bayam", 3000, 2), item("beras", 70000, 1))
        assertEquals(6000, v.eligibleShoppingCost(cart, 76000))
        assertFalse(v.canUse(v.eligibleShoppingCost(cart, 76000)))
        assertEquals(1, v.excludedItemCount(cart))
        // a shopping voucher takes at most the eligible items' cost
        assertEquals(6000, v.deduction(v.eligibleShoppingCost(cart, 76000), 8000))
        val more = listOf(item("bayam", 3000, 4), item("beras", 70000, 1))
        assertTrue(v.canUse(v.eligibleShoppingCost(more, 82000)))
    }

    @Test
    fun withoutExclusionsOrItemsTheWholeCartCounts() {
        val v = listed()
        v.excludedProductIds = null
        val cart = listOf(item("bayam", 3000, 2), item("beras", 70000, 1))
        assertEquals(76000, v.eligibleShoppingCost(cart, 76000))
        assertEquals(0, v.excludedItemCount(cart))
        assertEquals(76000, listed().eligibleShoppingCost(null, 76000))
    }
}
