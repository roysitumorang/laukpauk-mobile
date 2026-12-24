package id.laukpauk.data.remote

import com.squareup.moshi.Moshi
import id.laukpauk.data.model.cart.BuyerCart
import id.laukpauk.data.model.cart.BuyerCartItem
import id.laukpauk.data.model.cart.CartResponses
import id.laukpauk.data.model.home.HomeResponses
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.data.model.orders.BuyerTransactionResponses
import id.laukpauk.data.model.product.BuyerProduct
import id.laukpauk.data.model.product.ProductResponses
import id.laukpauk.data.model.voucher.Voucher
import id.laukpauk.data.model.voucher.VoucherResponses
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the main responses become when the backend leaves a value out or sends null, "" or false for it. These record
 * how the DTOs behave today, so a rewrite of them can't change it unnoticed.
 */
class ResponseParsingTest {

    /** The ways the backend says "nothing". */
    private val waysOfNothing = listOf("null", "\"\"", "false")

    /** `{"a":<value>,"b":<value>}`. */
    private fun all(value: String, vararg keys: String) = keys.joinToString(",", "{", "}") { "\"$it\":$value" }

    @Test
    fun envelopesWithoutDataHaveNull() {
        for (json in listOf("{}", """{"data":null}""", """{"data":""}""", """{"data":false}""")) {
            assertNull(json, parseJson<CartResponses.BuyerCartEnvelope>(json).data)
            assertNull(json, parseJson<ProductResponses.BuyerProducts>(json).data)
            assertNull(json, parseJson<ProductResponses.BuyerProductDetail>(json).data)
            assertNull(json, parseJson<BuyerTransactionResponses.One>(json).data)
            assertNull(json, parseJson<BuyerTransactionResponses.Page>(json).data)
            assertNull(json, parseJson<VoucherResponses.BuyerVouchers>(json).data)
            assertNull(json, parseJson<HomeResponses.Banners>(json).data)
            assertNull(json, parseJson<HomeResponses.ContentList>(json).data)
        }
    }

    @Test
    fun nullTextStaysNull() {
        assertNull(parseJson<BuyerCartItem>("""{"note":null}""").note)
        assertNull(parseJson<BuyerProduct>("""{"name":null}""").name)
        assertNull(parseJson<BuyerTransaction>("""{"payment_code":null}""").paymentCode)
        assertNull(parseJson<Voucher>("""{"photo_url":null}""").photo)
        assertEquals("", parseJson<BuyerCartItem>("""{"note":""}""").note)
    }

    @Test
    fun cart() {
        for (nothing in waysOfNothing) {
            val cart = parseJson<BuyerCart>(all(nothing, "quantity", "items", "gift", "skipped_product_variant_ids"))
            assertEquals(nothing, 0, cart.quantity)
            assertNull(nothing, cart.items)
            assertNull(nothing, cart.gift)
            assertNull(nothing, cart.skippedProductVariantIds)
            assertEquals(nothing, 0, cart.total())

            val item = parseJson<BuyerCartItem>(
                all(nothing, "quantity", "selling_price", "sale_price", "discount_type", "product_ready_stock"),
            )
            assertEquals(nothing, 0, item.quantity)
            assertEquals(nothing, 0, item.sellingPrice)
            assertEquals(nothing, 0, item.salePrice)
            assertEquals(nothing, 0, item.discountType)
            assertFalse(nothing, item.productReadyStock)
        }
        // in stock unless the backend says otherwise
        assertTrue(parseJson<BuyerCartItem>("{}").productReadyStock)
        // a null row is kept, and total() skips it
        val cart = parseJson<BuyerCart>("""{"quantity":"2","items":[null,{"quantity":"2","selling_price":"1500"}]}""")
        assertEquals(2, cart.quantity)
        assertEquals(2, cart.items!!.size)
        assertEquals(3000, cart.total())
    }

    @Test
    fun product() {
        for (nothing in waysOfNothing) {
            val product = parseJson<BuyerProduct>(
                all(
                    nothing, "ready_stock", "product_type", "lowest_selling_price", "variants", "other_products",
                    "bought_together",
                ),
            )
            assertFalse(nothing, product.readyStock)
            assertFalse(nothing, product.isPack)
            assertNull(nothing, product.tilePrice())
            assertNull(nothing, product.variants)
            assertNull(nothing, product.otherProducts)
            assertNull(nothing, product.boughtTogether)
        }
        val product = parseJson<BuyerProduct>(
            """{"id":15,"ready_stock":"1","product_type":"1",
                "variants":[{"selling_price":"1500","sale_price":null}]}""",
        )
        assertEquals("15", product.id)
        assertTrue(product.readyStock)
        assertTrue(product.isPack)
        assertEquals(1500, product.variants!![0]!!.price())
    }

    @Test
    fun transaction() {
        for (nothing in waysOfNothing) {
            val t = parseJson<BuyerTransaction>(
                all(nothing, "status", "sub_status", "payment_amount", "payment_instructions", "items"),
            )
            assertEquals(nothing, BuyerTransaction.STATUS_PENDING, t.displayStatus())
            assertEquals(nothing, 0, t.paymentAmount)
            assertNull(nothing, t.paymentInstructions)
            assertNull(nothing, t.items)
        }
        // these numbers tell "none" (null) from 0, which has a meaning of its own
        val nullable = arrayOf("voucher_type", "payment_type", "payment_gateway", "payment_status")
        for (json in listOf("{}", all("null", *nullable), all("\"\"", *nullable))) {
            val t = parseJson<BuyerTransaction>(json)
            assertNull(json, t.voucherType)
            assertFalse(json, t.isDeliveryVoucher)
            assertNull(json, t.paymentType)
            assertNull(json, t.paymentGateway)
            assertNull(json, t.paymentStatus)
        }
        val zero = parseJson<BuyerTransaction>(all("0", *nullable))
        assertEquals(Integer.valueOf(BuyerTransaction.PAYMENT_TYPE_CODE), zero.paymentType)
        assertTrue(zero.isDeliveryVoucher)

        val t = parseJson<BuyerTransaction>("""{"payment_instructions":{"title":null,"steps":["Buka aplikasi"]}}""")
        assertNotNull(t.paymentInstructions)
        assertNull(t.paymentInstructions!!.title)
        assertEquals("Buka aplikasi", t.paymentInstructions!!.steps!![0]!!)
    }

    @Test
    fun voucher() {
        for (nothing in waysOfNothing) {
            val v = parseJson<Voucher>(
                all(
                    nothing, "minimum_purchase", "discount", "voucher_type", "excluded_product_ids",
                    "excluded_products",
                ),
            )
            assertEquals(nothing, 0, v.minimumShopping)
            assertEquals(nothing, 0, v.value)
            assertTrue(nothing, v.isDeliveryCost)
            assertNull(nothing, v.excludedProductIds)
            assertNull(nothing, v.excludedProducts)
            assertFalse(nothing, v.excludes("p1"))
        }
    }

    @Test
    fun homeSections() {
        for (nothing in waysOfNothing) {
            val section = parseJson<HomeResponses.ContentData>(all(nothing, "content_type", "items"))
            assertEquals(nothing, HomeResponses.ContentData.TYPE_PRODUCTS, section.contentType)
            assertNull(nothing, section.items)
            assertTrue(nothing, section.toContent().items.isEmpty())
        }
        // an item with neither a product nor a photo is left out
        val section = parseJson<HomeResponses.ContentData>(
            """{"items":[{"product":false},{"product":{"id":"p1","ready_stock":1}}]}""",
        )
        assertEquals(1, section.toContent().items.size)
        assertEquals("p1", section.toContent().items!![0]!!.id)
        assertEquals(true, section.toContent().items!![0]!!.stockAvailable)
    }
}
