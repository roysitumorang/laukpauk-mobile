package id.laukpauk.data.repository

import id.laukpauk.data.model.promotion.BuyerPromotion
import id.laukpauk.data.model.promotion.BuyerPromotionResponses
import id.laukpauk.data.remote.ApiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** GET buyer/promotions: product promotions with their items, flattened for the Promo grid. */
class BuyerPromotionsTest {

    @Test
    fun flattensThePromotionsItems() {
        val many = ApiClient.createMoshi().adapter(BuyerPromotionResponses.Many::class.java).fromJson(
            """{"data":[{"id":"p1","promotion_type":1,"name":"Promo Gajian","code":null,"items":[
                {"id":"i1","promotion_id":"p1","product_id":"pr1","product_name":"Ayam Potong","product_photo":"a.jpg",
                "product_photo_url":"https://api.laukpauk.id/photos/a.jpg","stock_unit":"1 kg","selling_price":42000,
                "sale_price":40000,"promotion_discount":5000,"promo_price":35000,"max_quantity_per_buyer":2,
                "total_quantity":10,"sold_quantity":3,"bought":false},
                {"id":"i2","promotion_id":"p1","product_name":"Telur","selling_price":28000,"sale_price":28000,
                "promo_price":25000,"max_quantity_per_buyer":1,"bought":true}]}]}"""
        )!!
        assertEquals(BuyerPromotion.TYPE_PRODUCT, many.data!![0]!!.promotionType)
        val items = PromoRepository.items(many.data)
        assertEquals(2, items.size)
        val first = items[0]
        assertEquals("Promo Gajian", first.promotionName)
        assertEquals(35000, first.promoPrice)
        assertEquals(2, first.maxQuantityPerBuyer)
        assertFalse(first.isBought)
        assertEquals(16.67, first.savingPercent(), 0.01)
        assertTrue(items[1].isBought)
    }
}
