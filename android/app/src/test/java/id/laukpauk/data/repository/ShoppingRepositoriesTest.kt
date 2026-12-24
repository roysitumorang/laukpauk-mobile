package id.laukpauk.data.repository

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import id.laukpauk.data.Resource
import id.laukpauk.data.model.cart.BuyerCartItem
import id.laukpauk.data.model.delivery.DeliverySelection
import id.laukpauk.data.model.voucher.Voucher
import id.laukpauk.util.Json
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The requests of the cart, delivery, checkout, home and recipe repositories, and what they make of the answers. */
class ShoppingRepositoriesTest {

    @get:Rule
    val liveDataHere = InstantTaskExecutorRule()

    private val backend = FakeBackend()

    // lazy: made in the test, once LiveData works
    private val delivery by lazy { DeliveryRepository(backend.deps) }
    private val cart by lazy { CartRepository(backend.deps, delivery) }
    private val checkout by lazy {
        CheckoutRepository(backend.deps, SettingRepository(backend.deps), AddressRepository(backend.deps))
    }
    private val home by lazy { HomeRepository(backend.deps, VoucherRepository(backend.deps)) }

    private fun inHours(hours: Long) = OffsetDateTime.now().plusHours(hours).truncatedTo(ChronoUnit.SECONDS).toString()

    private fun sentItems(): Any? = Json.obj(backend.requests.last().body)["items"]

    private fun row(id: String, quantity: Long, note: String) =
        mapOf("product_variant_id" to id, "quantity" to quantity, "note" to note)

    private val twoItems = """{"data":{"id":"c1","quantity":3,"items":[
        {"product_variant_id":"v1","quantity":1,"note":"segar"},null,{"product_variant_id":"v2","quantity":2}]}}"""

    // ------------------------------------------------------------------ cart

    @Test
    fun theBadgeFollowsTheCart() {
        cart.refreshCartCount()
        assertEquals(0, backend.requests.size)
        backend.signIn()
        backend.answer("GET buyer/cart", twoItems)
        cart.refreshCartCount()
        assertEquals(3, cart.cartCount().value)
        backend.offline("GET buyer/cart")
        cart.refreshCartCount()
        awaitFailures()
        assertEquals(0, cart.cartCount().value)
    }

    @Test
    fun showsTheCart() {
        assertNull("signed out", resultOf { cart.buyerCart() }.data!!.id)
        backend.signIn()
        backend.answer("GET buyer/cart", twoItems)
        assertEquals("c1", resultOf { cart.buyerCart() }.data!!.id)
        assertEquals(3, cart.cartCount().value)
        backend.answer("GET buyer/cart", "{}", 500)
        assertTrue(resultOf { cart.buyerCart() }.isError)
        assertEquals("a failure keeps the badge", 3, cart.cartCount().value)
        backend.answer("GET buyer/cart", """{"data":null}""")
        assertEquals(0, resultOf { cart.buyerCart() }.data!!.total())
    }

    @Test
    fun everyChangeSendsTheWholeCart() {
        backend.answer("GET buyer/cart", twoItems)
        backend.answer("POST buyer/cart", """{"data":{"id":"c1","quantity":9}}""")
        assertTrue(resultOf { cart.addVariant("v3", 1) }.isSuccess)
        assertEquals(listOf(row("v1", 1, "segar"), row("v2", 2, ""), row("v3", 1, "")), sentItems())
        assertEquals("c1", Json.obj(backend.requests.last().body)["id"])
        assertEquals(9, cart.cartCount().value)
        resultOf { cart.addVariants(mapOf("v2" to 2L)) }
        assertEquals(listOf(row("v1", 1, "segar"), row("v2", 4, "")), sentItems())
        resultOf { cart.addAvailableVariants(mapOf("v2" to 1L, "v4" to 1L), mapOf("v2" to "iris", "v4" to "utuh")) }
        assertEquals(listOf(row("v1", 1, "segar"), row("v2", 3, "iris"), row("v4", 1, "utuh")), sentItems())
        assertEquals(true, Json.obj(backend.requests.last().body)["skip_unavailable"])
        resultOf { cart.setVariantQuantity("v1", 0) }
        assertEquals(listOf(row("v2", 2, "")), sentItems())
        resultOf { cart.setVariantNote("v2", " potong ") }
        assertEquals(listOf(row("v1", 1, "segar"), row("v2", 2, "potong")), sentItems())
        resultOf(cart::clearBuyerCart)
        assertEquals(emptyList<Any>(), sentItems())
    }

    @Test
    fun aCartThatCannotBeReadIsNotSaved() {
        backend.answer("GET buyer/cart", """{"message":"try again"}""", 503)
        val r = resultOf { cart.addVariant("v1", 1) }
        assertEquals("try again", r.message)
        assertEquals(503, r.code)
        assertEquals(listOf("GET buyer/cart"), backend.lines)
        backend.answer("GET buyer/cart", twoItems)
        backend.answer("POST buyer/cart", """{"message":"out of stock"}""", 422)
        assertEquals("out of stock", resultOf { cart.addVariant("v1", 1) }.message)
        assertEquals(0, cart.cartCount().value)
    }

    /** The buyer leaves the screen while the cart is being saved. */
    @Test
    fun aChangeGoesOnWhenItsScreenIsClosed() {
        backend.answer("GET buyer/cart", twoItems)
        backend.answer("POST buyer/cart", """{"data":{"id":"c1","quantity":9}}""")
        backend.isHeld = true
        val screen = CoroutineScope(Dispatchers.Unconfined)
        var isTold = false
        screen.launch {
            cart.addVariant("v3", 1)
            isTold = true
        }
        screen.cancel()
        backend.release()
        assertEquals(listOf("GET buyer/cart", "POST buyer/cart"), backend.lines)
        assertEquals(9, cart.cartCount().value)
        assertFalse("nobody is there any more", isTold)
    }

    @Test
    fun aQuestionStopsWhenItsScreenIsClosed() {
        backend.answer("GET buyer/banners", """{"data":[]}""")
        backend.isHeld = true
        val screen = CoroutineScope(Dispatchers.Unconfined)
        var answer: Resource<*>? = null
        screen.launch { answer = home.getBanner() }
        screen.cancel()
        backend.release()
        assertEquals(0, backend.requests.size)
        assertNull("not an error either", answer)
    }

    // ------------------------------------------------------------------ delivery

    private fun choose(time: String = inHours(2)): Boolean {
        val schedule = Json.of("code", time, "day", "Besok", "delivery_time", time)
        return delivery.save(true, "3.5", "98.6", time, "Jl. Melati 1", schedule)
    }

    @Test
    fun aChosenDeliveryIsKept() {
        assertSame(DeliverySelection.NOT_SET, delivery.current())
        assertTrue(choose("t1"))
        val chosen = DeliveryRepository(backend.deps).current()
        assertTrue(chosen.isSet)
        assertEquals("3.5", chosen.latitude)
        assertEquals("98.6", chosen.longitude)
        assertEquals("Jl. Melati 1", chosen.address)
        assertEquals("t1", chosen.deliveryScheduleCode)
        assertEquals("Besok", chosen.dayDelivery)
        assertTrue(delivery.selection().value!!.isSet)
    }

    @Test
    fun abandoningANewChoiceRestoresTheOldOne() {
        choose("t1")
        delivery.clear()
        assertFalse(delivery.current().isSet)
        assertTrue(delivery.save(false, null, null, null, null, null))
        assertEquals("t1", delivery.current().deliveryScheduleCode)
        assertEquals("Jl. Melati 1", delivery.current().address)
        delivery.clear()
        delivery.clearCopied()
        assertFalse(delivery.save(false, "1", "2", "c", "a", null))
        assertSame(DeliverySelection.NOT_SET, delivery.current())
    }

    @Test
    fun schedulesAddressesAndPlaces() {
        backend.answer("GET buyer/delivery_plans/now", """{"data":{"delivery_times":["${inHours(1)}"]}}""")
        assertEquals(1, resultOf(delivery::loadSchedule).data!!.size)
        backend.answer("GET buyer/delivery_plans/now", "{}", 404)
        assertEquals(0, resultOf(delivery::loadSchedule).data!!.size)
        backend.answer("GET buyer/delivery_plans/now", "{}", 500)
        assertTrue(resultOf(delivery::loadSchedule).isError)

        backend.answer("GET buyer/geocode?latitude=3.5&longitude=98.6", """{"data":{"address":"Medan"}}""")
        assertEquals("Medan", resultOf { delivery.reverseGeocode("3.5", "98.6") }.data)
        backend.answer("GET buyer/geocode?latitude=3.5&longitude=98.6", """{"data":{"address":""}}""")
        assertEquals("Alamat Tidak diketahui", resultOf { delivery.reverseGeocode("3.5", "98.6") }.data)

        backend.answer(
            "GET buyer/places?q=medan",
            """{"data":[{"name":"Medan","latitude":"3.5","longitude":98.6},{"latitude":"x","longitude":"1"},{},null]}""",
        )
        val place = resultOf { delivery.searchPlaces("medan") }.data!!.single()
        assertEquals("Medan", place.name)
        assertEquals("", place.formattedAddress)
        assertEquals(98.6, place.lng, 0.0)
        assertEquals(0, resultOf { delivery.searchPlaces("") }.data!!.size)
        assertEquals(0, resultOf { delivery.searchPlaces(null) }.data!!.size)
    }

    @Test
    fun anOrderClearsItsChoices() {
        choose()
        backend.session.usedVoucher = "v1"
        cart.clearTransactionSession()
        assertNull(backend.session.usedVoucher)
        assertEquals(setOf("isDeliveryAddressAndScheduleSet"), backend.stored.values.keys)
    }

    // ------------------------------------------------------------------ checkout

    private fun step(): Int = resultOf(checkout::checkPrerequisites)

    @Test
    fun whatComesBeforeCheckout() {
        backend.signIn()
        assertEquals(CheckoutRepository.STEP_NOT_VERIFIED, step())
        backend.signIn("mobile_phone_confirmed_at", "2026-12-01T00:00:00Z")
        assertEquals("no schedule to check", CheckoutRepository.STEP_OK, step())
        val time = inHours(2)
        choose(time)
        backend.answer("GET buyer/delivery_plans/now", """{"data":{"delivery_times":["$time"]}}""")
        assertEquals(CheckoutRepository.STEP_OK, step())
        backend.answer("GET buyer/delivery_plans/now", """{"data":{"delivery_times":["${inHours(3)}"]}}""")
        assertEquals(CheckoutRepository.STEP_SCHEDULE_CLOSED, step())
        backend.answer("GET buyer/delivery_plans/now", "{}", 404)
        assertEquals(CheckoutRepository.STEP_SCHEDULE_CLOSED, step())
        backend.offline("GET buyer/delivery_plans/now")
        assertEquals("the backend checks it then", CheckoutRepository.STEP_OK, step())
        assertEquals(time, checkout.savedSchedule()!!.deliveryTime)
    }

    private fun answerCheckout() {
        choose()
        backend.answer(
            "GET buyer/cart",
            """{"data":{"id":"c1","items":[{"product_variant_id":"v1","quantity":2,"selling_price":15000},
                {"product_variant_id":"v2","quantity":1,"selling_price":9000},
                {"product_variant_id":"v3","quantity":1,"selling_price":7000,"product_ready_stock":false}]}}""",
        )
        backend.answer("GET buyer/users/me", """{"data":{"name":"Budi","mobile_phone":"0812","wallet":5000,"points":70}}""")
        backend.answer(
            "GET buyer/delivery_addresses?limit=100",
            """{"data":{"rows":[{"id":"a0","destination_latitude":"1","destination_longitude":"2"},
                {"id":"a1","destination_latitude":"3.5","destination_longitude":"98.6","distance_km":4,
                "street_address":"Jl. Melati 1"}]}}""",
        )
        backend.answer("GET buyer/setting", """{"data":{"delivery_cost_per_km":2500,"voucher_enabled":true}}""")
    }

    @Test
    fun checkoutAddsUpTheCheckedItems() {
        answerCheckout()
        val d = resultOf(checkout::loadInit)
        assertTrue(d.enough)
        assertTrue(d.complete)
        assertEquals(39000, d.shoppingTotal)
        assertEquals(3, d.goodsCount)
        assertEquals(listOf("v1", "v2"), d.cartItems!!.map { it!!.productVariantId })
        assertEquals("c1", d.cartId)
        assertEquals("Budi", d.name)
        assertEquals(5000, d.myWalletTotal)
        assertEquals(70, d.point)
        assertEquals("a1", d.deliveryAddressId)
        assertEquals("Jl. Melati 1", d.address)
        assertEquals(10000, d.totalShippingFee)
        assertTrue(d.voucherEnabled)
        assertEquals(
            "Ongkir dihitung dari jarak pengantaran 4 KM dengan tarif Rp. 2.500 per km.", d.shippingFeeExplanation,
        )
        checkout.setOrdered("v1", false)
        assertEquals(9000, resultOf(checkout::loadInit).shoppingTotal)
        checkout.setOrdered("v1", true)
        checkout.setOrdered("v2", false)
        checkout.setOrdered(null, false)
        assertEquals(30000, resultOf(checkout::loadInit).shoppingTotal)
        checkout.resetOrdered()
        assertEquals(39000, resultOf(checkout::loadInit).shoppingTotal)
    }

    @Test
    fun checkoutGoesOnWithoutWhatFails() {
        answerCheckout()
        backend.offline("GET buyer/users/me")
        backend.offline("GET buyer/setting")
        val d = resultOf(checkout::loadInit)
        assertTrue(d.enough)
        assertFalse("no delivery cost", d.complete)
        assertEquals(0, d.totalShippingFee)
        assertEquals("a1", d.deliveryAddressId)
        assertEquals("", d.name)
        backend.requests.clear()
        backend.offline("GET buyer/cart")
        assertFalse(resultOf(checkout::loadInit).enough)
        assertEquals(listOf("GET buyer/cart"), backend.lines)
    }

    @Test
    fun whatIsOrdered() {
        fun item(stock: Boolean, count: Long) = BuyerCartItem().apply {
            productVariantId = "v1"
            productReadyStock = stock
            quantity = count
        }
        assertTrue(checkout.isOrdered(item(true, 1)))
        assertFalse(checkout.isOrdered(item(false, 1)))
        assertFalse(checkout.isOrdered(item(true, 0)))
        assertFalse(checkout.isOrdered(null))
    }

    @Test
    fun checkoutVouchersAndPromoCodes() {
        backend.answer("GET buyer/vouchers?purchase=0", """{"data":[{"id":"v1"}]}""")
        assertEquals("v1", resultOf { checkout.getVouchers(-1) }.data!!.single().id)
        checkout.selectVoucher(Voucher().apply { id = "v1" })
        assertEquals("v1", backend.session.usedVoucher)
        checkout.clearUsedVoucher()
        assertNull(backend.session.usedVoucher)
        backend.answer("GET buyer/promotions/HEMAT", """{"data":{"id":"p1"}}""")
        assertEquals("p1", resultOf { checkout.getBuyerPromotion("HEMAT") }.data!!.id)
        backend.answer("GET buyer/promotions/HEMAT", "{}", 404)
        assertEquals(404, resultOf { checkout.getBuyerPromotion("HEMAT") }.code)
    }

    // ------------------------------------------------------------------ home

    @Test
    fun hiddenBannersAreLeftOut() {
        backend.answer("GET buyer/banners", """{"data":[{"id":"b1"},{"id":"b2","visible":false},null]}""")
        assertEquals(listOf("b1"), resultOf { home.getBanner() }.data!!.map { it.id })
    }

    @Test
    fun walletVouchersAndPoints() {
        backend.answer("GET buyer/users/me", """{"data":{"wallet":5000,"points":70}}""")
        backend.answer("GET buyer/cart", """{"data":{}}""")
        backend.answer("GET buyer/vouchers?purchase=0", """{"data":[{},{}]}""")
        val w = resultOf { home.getWallet() }.data!!
        assertEquals(5000, w.walletTotal)
        assertEquals(2, w.voucherCount)
        assertEquals(70, w.points)
        backend.offline("GET buyer/users/me")
        backend.offline("GET buyer/cart")
        val none = resultOf { home.getWallet() }
        assertTrue(none.isSuccess)
        assertEquals(0, none.data!!.voucherCount)
    }

    private fun price(id: String): Long? = resultOf { home.getLowestPrice(id) }.data?.netPrice

    @Test
    fun tilesBringTheirPrices() {
        backend.answer(
            "GET buyer/products?limit=10",
            """{"data":{"rows":[{"id":"p1","lowest_selling_price":9000},{"id":"p2"}]}}""",
        )
        assertEquals(listOf("p1", "p2"), resultOf { home.getProduct() }.data!!.map { it.id })
        backend.requests.clear()
        assertEquals(9000L, price("p1"))
        assertNull(price("p2"))
        assertEquals("from the cache", 0, backend.requests.size)
        home.clearPriceCache()
        backend.answer("GET buyer/products/p1", """{"data":{"lowest_selling_price":8000}}""")
        assertEquals(8000L, price("p1"))
        assertEquals(8000L, price("p1"))
        assertEquals(1, backend.requests.size)
    }

    @Test
    fun rowsForSignedInBuyers() {
        val rows = listOf(home::getRecentlyViewed, home::getBuyAgain, home::getForYou)
        for (row in rows) {
            assertEquals(0, resultOf(row).data!!.size)
        }
        assertEquals(0, backend.requests.size)
        backend.signIn()
        for (path in listOf("recently_viewed", "buy_again", "for_you")) {
            backend.answer("GET buyer/products/$path?limit=10", """{"data":{"rows":[{"id":"$path"}]}}""")
        }
        assertEquals(listOf("recently_viewed", "buy_again", "for_you"), rows.map { resultOf(it).data!!.single().id })
        backend.answer("DELETE buyer/products/recently_viewed", "", 204)
        assertTrue(resultOf(home::clearRecentlyViewed).isSuccess)
    }

    @Test
    fun sections() {
        val section = """{"id":"s1","title":"Terlaris","items":[{"product":{"id":"p1","lowest_selling_price":9000}}]}"""
        backend.answer("GET buyer/contents?screen=0&limit=8", """{"data":[$section]}""")
        backend.answer("GET buyer/contents?screen=1&limit=100", """{"data":null}""")
        backend.answer("GET buyer/contents/s1", """{"data":$section}""")
        assertEquals("Terlaris", resultOf { home.getContents(0, 8) }.data!!.single().divisionName)
        assertEquals(0, resultOf { home.getContents(1, null) }.data!!.size)
        assertEquals("p1", resultOf { home.getContentItems("s1") }.data!!.single().id)
        assertEquals(9000L, price("p1"))
        backend.answer("GET buyer/contents/s1", """{"data":null}""")
        assertEquals(0, resultOf { home.getContentItems("s1") }.data!!.size)
    }

    @Test
    fun categoriesAndTheirProductsFollowThePages() {
        backend.answer(
            "GET buyer/product_categories?limit=100",
            """{"data":{"rows":[{"id":"k1"},null],"links":{"next":"${backend.base}k2"}}}""",
        )
        backend.answer("GET k2", """{"data":{"rows":[{"id":"k2"}],"links":{"next":""}}}""")
        assertEquals(listOf("k1", "k2"), resultOf { home.getProductCategory() }.data!!.map { it.id })
        backend.offline("GET k2")
        assertTrue(resultOf { home.getProductCategory() }.isError)

        backend.answer(
            "GET buyer/products?limit=100&product_category_id=k1",
            """{"data":{"rows":[{"id":"p1"}],"next":"${backend.base}p2"}}""",
        )
        backend.answer("GET p2", """{"data":{"rows":[{"id":"p2"}],"next":""}}""")
        assertEquals(listOf("p1", "p2"), resultOf { home.getProductInThisCategory("k1") }.data!!.map { it.id })
        backend.offline("GET p2")
        assertTrue(resultOf { home.getProductInThisCategory("k1") }.isError)
    }

    // ------------------------------------------------------------------ recipes

    @Test
    fun recipes() {
        val recipes = RecipeRepository(backend.deps, cart)
        val page = """{"data":{"rows":[{"id":"r1"},null],"links":{"next":"${backend.base}r2"}}}"""
        backend.answer("GET buyer/recipes?limit=25", page)
        backend.answer("GET buyer/recipes?limit=25&q=soto", page)
        backend.answer("GET r2", """{"data":null}""")
        assertEquals("r1", resultOf { recipes.getBuyerRecipes(" ") }.data!!.items.single().id)
        val found = resultOf { recipes.getBuyerRecipes(" soto ") }.data!!
        assertEquals(0, resultOf { recipes.getBuyerRecipes(null, found.next!!) }.data!!.items.size)
        backend.answer("GET buyer/recipes/r1", """{"data":{"id":"r1"}}""")
        assertEquals("r1", resultOf { recipes.getBuyerRecipe("r1") }.data!!.id)
        backend.answer("GET buyer/products/p1", """{"data":{"variants":[{"id":"v1"}]}}""")
        assertEquals("v1", resultOf { recipes.getProductVariants("p1") }.data!!.single().id)
        backend.answer("GET buyer/products/p1", """{"data":{}}""")
        assertEquals(0, resultOf { recipes.getProductVariants("p1") }.data!!.size)
        backend.answer("GET buyer/cart", """{"data":null}""")
        backend.answer("POST buyer/cart", """{"data":{}}""")
        assertTrue(resultOf { recipes.shopRecipe(mapOf("v1" to 2L)) }.isSuccess)
        assertEquals(listOf(row("v1", 2, "")), sentItems())
        backend.answer("POST buyer/cart", """{"message":"out of stock"}""", 422)
        assertEquals("out of stock", resultOf { recipes.shopRecipe(mapOf("v1" to 2L)) }.message)
    }
}
