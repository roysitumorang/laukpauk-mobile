package id.laukpauk.data.repository

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import id.laukpauk.data.model.address.BuyerAddress
import id.laukpauk.data.model.product.LowestPrice
import id.laukpauk.data.model.search.SearchHistory
import id.laukpauk.util.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The requests of the small repositories, and what they make of the answers. */
class SmallRepositoriesTest {

    @get:Rule
    val liveDataHere = InstantTaskExecutorRule()

    private val backend = FakeBackend()

    // ------------------------------------------------------------------ addresses

    private fun addresses(from: Int, count: Int, next: String?): String =
        Json.toJson(Json.of("data", Json.of("links", Json.of("next", next), "rows",
            (from until from + count).map { Json.of("id", "a$it") })))

    @Test
    fun addressesFollowThePages() {
        val repository = AddressRepository(backend.deps)
        backend.answer("GET buyer/delivery_addresses?limit=100", addresses(0, 100, backend.base + "p2"))
        backend.answer("GET p2", addresses(100, 3, backend.base + "p3"))
        val r = resultOf(repository::list)
        assertEquals(103, r.data!!.size)
        assertEquals("a102", r.data.last().id)
        assertEquals(listOf("GET buyer/delivery_addresses?limit=100", "GET p2"), backend.lines)
        backend.offline("GET p2")
        assertTrue(resultOf(repository::list).isError)
    }

    @Test
    fun anAddressIsCreatedOrUpdated() {
        val repository = AddressRepository(backend.deps)
        val address = BuyerAddress().apply { streetAddress = "Jl. Melati 1"; main = true }
        backend.answer("POST buyer/delivery_addresses", """{"data":{"id":"a1"}}""", 201)
        backend.answer("PUT buyer/delivery_addresses/a1", """{"data":{"id":"a1"}}""")
        assertEquals("a1", resultOf { repository.save(address, it) }.data!!.id)
        address.id = "a1"
        assertTrue(resultOf { repository.save(address, it) }.isSuccess)
        val (create, update) = backend.requests
        assertEquals("POST buyer/delivery_addresses", create.line)
        assertEquals("PUT buyer/delivery_addresses/a1", update.line)
        assertEquals("Jl. Melati 1", Json.obj(create.body)["street_address"])
        assertEquals(create.body, update.body)
    }

    // ------------------------------------------------------------------ gifts

    @Test
    fun giftsAreEmptyWhenThereIsNothingToShow() {
        val repository = GiftRepository(backend.deps)
        assertEquals(0, resultOf(repository::getGifts).data!!.size)
        assertEquals("signed out: not asked", 0, backend.requests.size)
        backend.signIn()
        backend.answer("GET buyer/gifts", """{"data":[{"id":"g1"}]}""")
        assertEquals("g1", resultOf(repository::getGifts).data!!.single().id)
        backend.answer("GET buyer/gifts", """{"data":null}""")
        assertEquals(0, resultOf(repository::getGifts).data!!.size)
        backend.answer("GET buyer/gifts", "{}", 500)
        assertEquals(0, resultOf(repository::getGifts).data!!.size)
    }

    // ------------------------------------------------------------------ notifications

    @Test
    fun readingANotificationReloadsTheBadge() {
        val repository = NotificationRepository(backend.deps)
        backend.signIn()
        backend.answer("GET buyer/users/me", """{"data":{"unread_notifications":4}}""")
        backend.answer("GET buyer/notifications/n1", """{"data":{"id":"n1"}}""")
        backend.answer("PUT buyer/notifications/read", """{"data":{"read":5}}""")
        assertEquals("n1", resultOf { repository.open("n1", it) }.data!!.id)
        assertEquals(4, repository.unreadCount().value)
        backend.answer("GET buyer/users/me", """{"data":{"unread_notifications":0}}""")
        assertEquals(5L, resultOf(repository::readAll).data)
        assertEquals(0, repository.unreadCount().value)
        assertEquals("n1", repository.getNotification("n1").value!!.data!!.id)
    }

    @Test
    fun aNotificationWithoutAnIdIsAnError() {
        assertTrue(NotificationRepository(backend.deps).getNotification(null).value!!.isError)
        assertEquals(0, backend.requests.size)
    }

    @Test
    fun theBadgeIsZeroSignedOutAndKeptWhenTheRequestFails() {
        val repository = NotificationRepository(backend.deps)
        repository.setUnreadCount(-1)
        assertEquals(0, repository.unreadCount().value)
        repository.setUnreadCount(7)
        backend.signIn()
        backend.offline("GET buyer/users/me")
        repository.refreshUnreadCount()
        assertEquals(7, repository.unreadCount().value)
        backend.session.clearSignIn()
        repository.refreshUnreadCount()
        assertEquals(0, repository.unreadCount().value)
        assertEquals(1, backend.requests.size)
    }

    @Test
    fun notificationsComeInPages() {
        backend.answer(
            "GET buyer/notifications?limit=25",
            """{"data":{"rows":[{"id":"n1"},null],"links":{"next":"${backend.base}n?page=2"}}}""",
        )
        backend.answer("GET n?page=2", """{"data":{"rows":[{"id":"n2"}],"links":{"next":""}}}""")
        val list = NotificationRepository(backend.deps).getNotifications()
        assertEquals(listOf("n1"), list.rows().value!!.data!!.map { it.id })
        list.loadMore()
        assertEquals(listOf("n1", "n2"), list.rows().value!!.data!!.map { it.id })
    }

    // ------------------------------------------------------------------ payment

    @Test
    fun paymentChannelsAndTheOrder() {
        val repository = PaymentRepository(backend.deps)
        backend.answer("GET buyer/payment_channels?amount=0", """{"data":[{"id":"c1"}]}""")
        assertEquals("c1", repository.getPaymentChannels(-5).value!!.data!!.single().id)
        backend.answer("POST buyer/transactions", """{"data":{"id":"t1"}}""", 201)
        val order = PaymentRepository.Order().apply { cartId = "cart-1" }
        assertEquals("t1", resultOf { repository.createTransaction(order, it) }.data!!.id)
        assertEquals("cart-1", Json.obj(backend.requests.last().body)["cart_id"])
        backend.answer("POST buyer/transactions", """{"message":"voucher_id: quota exceeded"}""", 422)
        assertEquals("voucher_id: quota exceeded", resultOf { repository.createTransaction(order, it) }.message)
    }

    // ------------------------------------------------------------------ products

    @Test
    fun productListsAndSearches() {
        val repository = ProductRepository(backend.deps)
        val page = """{"data":{"rows":[{"id":"p1"}],"next":"${backend.base}buyer/products?limit=10&page=2"}}"""
        backend.answer("GET buyer/products?limit=10", page)
        backend.answer("GET buyer/products?limit=5&q=ayam%20kampung", page)
        backend.answer("GET buyer/products?limit=5&sort_by=id%3Adesc", page)
        backend.answer("GET buyer/products?limit=10&page=2", """{"data":{"rows":[{"id":"p2"}],"next":""}}""")
        assertEquals("p1", resultOf { repository.getBuyerProducts("  ", 10, it) }.data!!.items.single().id)
        val first = resultOf { repository.getBuyerProducts(" ayam kampung ", 5, it) }.data!!
        assertTrue(resultOf { repository.getBuyerProducts(null, "id:desc", 5, it) }.isSuccess)
        assertEquals("p2", resultOf { repository.getBuyerProductsPage(first.next!!, it) }.data!!.items.single().id)
    }

    @Test
    fun aProductItsPriceAndItsUnits() {
        val repository = ProductRepository(backend.deps)
        backend.answer("GET buyer/products/p1", """{"data":{"id":"p1","lowest_selling_price":15000}}""")
        assertEquals("p1", repository.getBuyerProduct("p1").value!!.data!!.id)
        assertEquals(15000, resultOf { repository.getLowestPrice("p1", it) }.data!!.netPrice)
        assertEquals("p1", resultOf { repository.loadUnitSheetData("p1", it) }.data!!.product!!.id)
        backend.answer("GET buyer/products/p1", """{"data":null}""")
        assertSame(LowestPrice.NONE, resultOf { repository.getLowestPrice("p1", it) }.data)
        backend.answer("GET buyer/products/p1", "{}", 404)
        assertEquals(404, repository.getBuyerProduct("p1").value!!.code)
        val units = resultOf { repository.loadUnitSheetData("p1", it) }
        assertTrue(units.isSuccess)
        assertNull(units.data!!.product)
    }

    @Test
    fun viewsAreCountedForSignedInBuyersOnly() {
        val repository = ProductRepository(backend.deps)
        repository.recordView("p1")
        assertEquals(0, backend.requests.size)
        backend.signIn()
        backend.answer("POST buyer/products/p1/views", "", 204)
        repository.recordView("p1")
        assertEquals(listOf("POST buyer/products/p1/views"), backend.lines)
    }

    @Test
    fun boughtTogetherWithTheCart() {
        backend.answer("GET buyer/products/bought_together?product_ids=p1%2Cp2", """{"data":{"rows":[{"id":"p3"}]}}""")
        val r = resultOf { ProductRepository(backend.deps).getBoughtTogether(listOf("p1", "p2"), it) }
        assertEquals("p3", r.data!!.single().id)
    }

    // ------------------------------------------------------------------ promotions

    @Test
    fun onlyProductPromotionsOpen() {
        val repository = PromoRepository(backend.deps)
        backend.answer("GET buyer/promotions", """{"data":[null,{"name":"Gajian","items":[{"id":"i1"},null]},{}]}""")
        assertEquals("Gajian", repository.getPromotionItems().value!!.data!!.single().promotionName)
        backend.answer("GET buyer/promotions/p1", """{"data":{"id":"p1","promotion_type":1}}""")
        assertEquals("p1", repository.getPromotion("p1").value!!.data!!.id)
        backend.answer("GET buyer/promotions/p1", """{"data":{"id":"p1","promotion_type":0}}""")
        assertTrue(repository.getPromotion("p1").value!!.isSuccess)
        assertNull(repository.getPromotion("p1").value!!.data)
    }

    // ------------------------------------------------------------------ search

    @Test
    fun aGuestsSearchesStayOnThePhone() {
        val repository = SearchRepository(backend.deps)
        for (i in 1..22) {
            resultOf { repository.addHistory("s$i", it) }
        }
        val shown = resultOf(repository::loadHistory).data!!
        assertEquals(20, shown.size)
        assertEquals("s22", shown.first().title)
        assertTrue(Regex("\\d+:\\d+:\\d+ \\d+/\\d+/\\d{4}").matches(shown.first().onTime!!))
        val left = resultOf { repository.removeHistory(shown.first(), it) }.data!!
        assertEquals("s21", left.first().title)
        assertEquals("s1", repository.getSearchHistory().first().title)
        assertEquals(0, resultOf(repository::clearHistory).data!!.size)
        assertEquals("[]", backend.stored.values["searchHistory"])
        assertEquals(0, backend.requests.size)
    }

    @Test
    fun readsTheHistoryOfOlderVersions() {
        backend.stored.values["searchHistory"] = """[{"title":"rendang","onTime":"8:5:1 3/12/2026"}]"""
        assertEquals("rendang", resultOf(SearchRepository(backend.deps)::loadHistory).data!!.single().title)
        backend.stored.values["searchHistory"] = "broken"
        assertEquals(0, SearchRepository(backend.deps).getSearchHistory().size)
    }

    @Test
    fun aSignedInBuyersSearchesAreOnTheServer() {
        val repository = SearchRepository(backend.deps)
        backend.signIn()
        val history = """{"data":{"rows":[{"id":"h1","keyword":"ayam","last_searched_at":"x"},{"id":"h2"},null]}}"""
        backend.answer("GET buyer/search_histories", history)
        backend.answer("POST buyer/search_histories", history)
        backend.answer("DELETE buyer/search_histories", "", 204)
        backend.answer("DELETE buyer/search_histories/h1", "", 404)
        assertEquals("ayam", resultOf { repository.addHistory(" ayam ", it) }.data!!.single().title)
        assertEquals(mapOf("keyword" to "ayam"), backend.requests.last().body)
        resultOf { repository.removeHistory(SearchHistory("h1", "ayam", "x"), it) }
        resultOf(repository::clearHistory)
        assertEquals(
            listOf("POST buyer/search_histories", "DELETE buyer/search_histories/h1", "GET buyer/search_histories",
                "DELETE buyer/search_histories", "GET buyer/search_histories"),
            backend.lines,
        )
        assertFalse("searchHistory" in backend.stored.values)
    }

    @Test
    fun searchSuggestions() {
        backend.answer(
            "GET buyer/products?limit=10&q=ayam",
            """{"data":{"rows":[{"id":"p1","name":"Ayam","product_type":1,"product_type_name":""}],"next":"n2"}}""",
        )
        val page = resultOf { SearchRepository(backend.deps).search(" ayam ", it) }.data!!
        assertEquals("Ayam", page.items.single().productName)
        assertTrue(page.items.single().isPackage)
        assertNull(page.items.single().typeName)
        assertEquals("n2", page.next)
    }

    // ------------------------------------------------------------------ setting, startup

    @Test
    fun setting() {
        backend.answer("GET buyer/setting", """{"data":{"delivery_cost_per_km":2500}}""")
        assertEquals(2500, resultOf(SettingRepository(backend.deps)::getBuyerSetting).data!!.deliveryCostPerKm)
    }

    @Test
    fun whereTheSplashScreenGoes() {
        val repository = StartupRepository(backend.deps)
        assertEquals(StartupRepository.GO_INTRO, repository.decideDestination())
        repository.markAppStarted()
        assertEquals(StartupRepository.GO_HOME, repository.decideDestination())
        backend.prefs.setBool("otpHasSent", true)
        assertEquals(StartupRepository.GO_REGISTRATION_OTP, repository.decideDestination())
        backend.session.skipRegistrationOtp()
        assertEquals(StartupRepository.GO_HOME, repository.decideDestination())
    }

    // ------------------------------------------------------------------ orders

    @Test
    fun orders() {
        val repository = TransactionRepository(backend.deps)
        val page = """{"data":{"rows":[{"id":"t1"}],"links":{"next":"n2"}}}"""
        backend.answer("GET buyer/transactions?limit=25", page)
        backend.answer("GET buyer/transactions?limit=25&status=4&created_at_start=a&created_at_end=b", page)
        assertEquals("n2", resultOf { repository.getBuyerTransactions(null, null, null, it) }.data!!.next)
        assertEquals("t1", resultOf { repository.getBuyerTransactions(4, "a", "b", it) }.data!!.items.single().id)
        backend.answer("GET buyer/transactions/t1", """{"data":{"id":"t1"}}""")
        assertEquals("t1", repository.getBuyerTransaction("t1").value!!.data!!.id)
        backend.answer("PUT buyer/transactions/t1/receive", """{"data":{"id":"t1"}}""")
        assertEquals(true, resultOf { repository.orderReceived("t1", " Kurang satu ", it) }.data)
        assertEquals(mapOf("complaint" to "Kurang satu"), backend.requests.last().body)
        resultOf { repository.orderReceived("t1", null, it) }
        assertEquals(mapOf("complaint" to ""), backend.requests.last().body)
        backend.answer("POST buyer/transactions/t1/simulate_payment", "", 202)
        assertEquals(true, resultOf { repository.simulatePayment("t1", it) }.data)
        backend.answer("GET buyer/transactions/t1/invoice", "<html>Invoice</html>")
        assertEquals("<html>Invoice</html>", resultOf { repository.invoice("t1", it) }.data)
    }

    // ------------------------------------------------------------------ vouchers

    @Test
    fun vouchersForTheCart() {
        val repository = VoucherRepository(backend.deps)
        backend.answer("GET buyer/cart", """{"data":{"items":[{"quantity":2,"selling_price":15000}]}}""")
        backend.answer("GET buyer/vouchers?purchase=30000", """{"data":[{"id":"v1"},{"id":"v2"}]}""")
        assertEquals(2L, resultOf(repository::countForCart).data)
        backend.answer("GET buyer/vouchers?purchase=30000", "{}", 404)
        assertEquals(0L, resultOf(repository::countForCart).data)
        backend.answer("GET buyer/vouchers?purchase=30000", "{}", 500)
        assertEquals(500, resultOf(repository::countForCart).code)
        backend.answer("GET buyer/cart", "{}", 401)
        assertEquals(401, resultOf(repository::countForCart).code)
        backend.answer("GET buyer/vouchers", """{"data":[{"id":"v1"}]}""")
        assertEquals("v1", repository.getVouchers().value!!.data!!.single().id)
        backend.answer("GET buyer/vouchers/v1", """{"data":{"id":"v1"}}""")
        assertNotNull(repository.getVoucherDetail("v1").value!!.data)
    }

    @Test
    fun theVoucherInUse() {
        val repository = VoucherRepository(backend.deps)
        assertNull(repository.usedVoucherId())
        repository.useVoucher("v1")
        assertEquals("v1", repository.usedVoucherId())
        repository.useVoucher("")
        assertNull(repository.usedVoucherId())
        repository.useVoucher("v1")
        repository.clearUsedVoucher()
        assertNull(repository.usedVoucherId())
    }
}
