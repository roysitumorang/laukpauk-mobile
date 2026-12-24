package id.laukpauk.data.model.gift

import id.laukpauk.data.model.cart.CartResponses
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.data.remote.parseJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The gift of `GET buyer/gifts`, of the cart, and the copy an order keeps. */
class GiftJsonTest {

    @Test
    fun readsTheGifts() {
        val body = parseJson<GiftResponses.Gifts>(
            """{"data":[{"id":"g1","record_status":0,"name":"Payung Lipat","photo":"p.webp",
                "photo_url":"https://sadia.id/images/p.webp","description":"Untuk musim hujan",
                "minimum_purchase":150000,"valid_from":"2026-12-01T00:00:00+07:00",
                "valid_until":"2026-12-31T23:59:59+07:00","quota":25},
                {"id":"g2","name":"Tas","photo":null,"photo_url":null,"minimum_purchase":50000}]}""",
        )
        assertEquals(2, body.data!!.size)
        val g = body.data!![0]!!
        assertEquals("Payung Lipat", g.name)
        assertEquals("https://sadia.id/images/p.webp", g.photo)
        assertEquals(150000, g.minimumPurchase)
        assertNull(body.data!![1]!!.photo)
    }

    @Test
    fun readsTheCartGift() {
        val body = parseJson<CartResponses.BuyerCartEnvelope>(
            """{"data":{"id":"c1","quantity":1,"items":[],"gift_id":"g1",
                "gift":{"id":"g1","name":"Payung Lipat","minimum_purchase":150000}}}""",
        )
        assertEquals("Payung Lipat", body.data!!.gift!!.name)
        val none = parseJson<CartResponses.BuyerCartEnvelope>(
            """{"data":{"id":"c1","quantity":0,"items":[],"gift_id":null,"gift":null}}""",
        )
        assertNull(none.data!!.gift)
    }

    @Test
    fun readsTheOrderGift() {
        val t = parseJson<BuyerTransaction>(
            """{"id":"t1","gift_id":"g1","gift_name":"Payung Lipat","gift_description":"Untuk musim hujan",
                "gift_photo":"p.webp","gift_photo_url":"https://sadia.id/images/p.webp"}""",
        )
        assertEquals("Payung Lipat", t.giftName)
        assertEquals("Untuk musim hujan", t.giftDescription)
        assertEquals("https://sadia.id/images/p.webp", t.giftPhoto)
    }
}
