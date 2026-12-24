package id.laukpauk.data.repository

import id.laukpauk.data.model.cart.BuyerCart
import id.laukpauk.data.model.cart.CartResponses
import id.laukpauk.data.remote.ApiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** `POST buyer/cart` replaces the cart: the body keeps the current items and adds the chosen variant. */
class BuyerCartTest {

    private fun parse(json: String): BuyerCart =
        ApiClient.createMoshi().adapter(CartResponses.BuyerCartEnvelope::class.java).fromJson(json)!!.data!!

    private fun row(id: String, quantity: Long, note: String = "") =
        mapOf("product_variant_id" to id, "quantity" to quantity, "note" to note)

    private val v1AndV2 = parse(
        """{"data":{"id":"c1","user_id":"u1","quantity":3,"items":[{"id":"i1","product_variant_id":"v1","quantity":1},
            {"id":"i2","product_variant_id":"v2","quantity":2}]}}"""
    )

    @Test
    fun addsToAnExistingVariant() {
        assertEquals(
            mapOf("id" to "c1", "items" to listOf(row("v1", 1), row("v2", 3))),
            CartRepository.cartBody(v1AndV2, "v2", 1),
        )
    }

    @Test
    fun appendsANewVariant() {
        val body = CartRepository.cartBody(v1AndV2, "v9", 1)
        assertEquals(listOf(row("v1", 1), row("v2", 2), row("v9", 1)), body["items"])
    }

    @Test
    fun emptyCartSendsNoId() {
        val cart = parse(
            """{"data":{"id":"00000000-0000-0000-0000-000000000000","user_id":"u1","quantity":0,"items":null}}"""
        )
        assertEquals(mapOf("items" to listOf(row("v1", 1))), CartRepository.cartBody(cart, "v1", 1))
        assertEquals(mapOf("items" to listOf(row("v1", 1))), CartRepository.cartBody(null, "v1", 1))
    }

    @Test
    fun quantityBody_setsOrRemovesAVariant() {
        assertEquals(listOf(row("v1", 1), row("v2", 5)), CartRepository.quantityBody(v1AndV2, "v2", 5)["items"])
        assertEquals(listOf(row("v2", 2)), CartRepository.quantityBody(v1AndV2, "v1", 0)["items"])
    }

    @Test
    fun items_carryProductAndPrices() {
        val cart = parse(
            """{"data":{"id":"c1","quantity":4,"items":[{"id":"i1","product_variant_id":"v1","product_id":"p1",
                "product_name":"Bayam","product_photo":"bayam.webp",
                "product_photo_url":"https://sadia.id/images/bayam.webp","product_ready_stock":true,
                "stock_unit":"ikat","selling_price":5000,"discount_type":1,"discount_rate":10,
                "discount_minimum_quantity":3,"discount_amount":500,"sale_price":4500,"quantity":3},
                {"id":"i2","product_variant_id":"v2","product_name":"Tahu","stock_unit":"pcs","selling_price":2000,
                "discount_minimum_quantity":5,"discount_amount":200,"sale_price":1800,"quantity":1}]}}"""
        )
        val bayam = cart.items!![0]!!
        assertEquals("Bayam", bayam.productName)
        assertEquals("ikat", bayam.stockUnit)
        assertTrue(bayam.discounted()) // 3 >= minimum 3
        assertEquals(4500, bayam.unitPrice())
        assertEquals(13500, bayam.lineTotal())
        val tahu = cart.items!![1]!!
        assertFalse(tahu.discounted()) // 1 < minimum 5
        assertEquals(2000, tahu.unitPrice())
        assertEquals(15500, cart.total())
    }

    @Test
    fun everyItemKeepsItsNote() {
        val cart = parse(
            """{"data":{"id":"c1","items":[{"product_variant_id":"v1","quantity":1,"note":"yang segar"},
                {"product_variant_id":"v2","quantity":2,"note":""}]}}"""
        )
        val v1 = row("v1", 1, "yang segar")
        assertEquals(listOf(v1, row("v2", 3)), CartRepository.cartBody(cart, "v2", 1)["items"])
        assertEquals(listOf(v1, row("v2", 4)), CartRepository.quantityBody(cart, "v2", 4)["items"])
        assertEquals(
            listOf(v1, row("v2", 2, "potong kecil")),
            CartRepository.noteBody(cart, "v2", "  potong kecil ")["items"],
        )
        assertEquals(listOf(row("v1", 1), row("v2", 2)), CartRepository.noteBody(cart, "v1", "")["items"])
        assertEquals(listOf(row("v1", 1), row("v2", 2)), CartRepository.noteBody(cart, "v1", null)["items"])
    }

    @Test
    fun checkoutNeedsATotalAboveZero() {
        assertFalse(CheckoutRepository.hasPositiveTotal(0))
        assertFalse(CheckoutRepository.hasPositiveTotal(-500))
        assertTrue(CheckoutRepository.hasPositiveTotal(1))
        assertEquals(0, BuyerCart().total())
    }

    @Test
    fun addingSeveralVariantsAddsToExistingAndAppendsNew() {
        val cart = parse("""{"data":{"id":"c1","items":[{"product_variant_id":"v1","quantity":1,"note":"n"}]}}""")
        val body = CartRepository.cartBody(cart, linkedMapOf("v1" to 2L, "v2" to 3L, "v3" to 0L), null)
        assertEquals(listOf(row("v1", 3, "n"), row("v2", 3)), body["items"])
    }

    @Test
    fun skippedVariantsAreRead() {
        val cart = parse("""{"data":{"id":"c1","quantity":1,"items":[],"skipped_product_variant_ids":["v2","v3"]}}""")
        assertEquals(listOf("v2", "v3"), cart.skippedProductVariantIds)
        assertNull(parse("""{"data":{"id":"c1","quantity":0,"items":[]}}""").skippedProductVariantIds)
    }

    @Test
    fun addedVariantsTakeTheirNotesUnlessTheCartHasOne() {
        val cart = parse(
            """{"data":{"id":"c1","quantity":2,"items":[{"product_variant_id":"v1","quantity":1,"note":"mine"},
                {"product_variant_id":"v2","quantity":1,"note":""}]}}"""
        )
        val quantities = linkedMapOf("v1" to 1L, "v2" to 1L, "v3" to 2L)
        val notes = mapOf("v1" to "old", "v2" to "potong kecil", "v3" to "yang segar")
        assertEquals(
            listOf(row("v1", 2, "mine"), row("v2", 2, "potong kecil"), row("v3", 2, "yang segar")),
            CartRepository.cartBody(cart, quantities, notes)["items"],
        )
    }
}
