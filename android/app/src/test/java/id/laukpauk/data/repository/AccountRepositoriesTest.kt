package id.laukpauk.data.repository

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import id.laukpauk.util.Json
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Signing in and out, the account's codes, profile, wallet and points: requests, answers and what is stored. */
class AccountRepositoriesTest {

    @get:Rule
    val liveDataHere = InstantTaskExecutorRule()

    private val backend = FakeBackend()
    private lateinit var auth: AuthRepository
    private lateinit var account: AccountRepository
    private lateinit var user: UserRepository
    private lateinit var cart: CartRepository
    private lateinit var notifications: NotificationRepository

    @Before
    fun makeRepositories() {
        val push = PushRepository(backend.deps) // Firebase isn't set up: does nothing
        cart = CartRepository(backend.deps, DeliveryRepository(backend.deps))
        notifications = NotificationRepository(backend.deps)
        auth = AuthRepository(backend.deps, cart, notifications, push)
        account = AccountRepository(backend.deps, cart, notifications, push)
        user = UserRepository(backend.deps, VoucherRepository(backend.deps))
        backend.answer("GET buyer/cart", """{"data":{"quantity":3}}""")
        backend.answer("GET buyer/users/me", """{"data":{"mobile_phone":"0812","unread_notifications":2}}""")
    }

    private val signedIn = """{"id_token":"jwt","expired_at":null,"user":{"id":"u1","mobile_phone_confirmed_at":"x"}}"""
    private val code = """{"code":"123456","challenge":"c","whatsapp":"https://wa.me/1","expired_at":"2026-12-24T10:00:00Z"}"""
    private val waiting = """{"message":"waiting for the code from whatsapp"}"""

    private fun body(): Any? = backend.requests.last { it.line.startsWith("P") || it.line.startsWith("DELETE") }.body

    // ------------------------------------------------------------------ sign-in

    @Test
    fun signingInStoresTheSession() {
        for (answer in listOf(signedIn, """{"data":$signedIn}""")) {
            backend.session.clearSignIn()
            backend.answer("POST buyer/users/sign_in", answer, 201)
            val r = resultOf { auth.login("0812 3456", "rahasia123", it) }.data!!
            assertTrue(r.authenticated)
            assertTrue(r.phoneConfirmed)
            assertNull(r.otp)
            assertEquals(mapOf("login" to "+628123456", "password" to "cmFoYXNpYTEyMw=="), body())
            assertEquals("jwt", backend.session.authToken)
            assertEquals("u1", backend.session.currentUserID)
            assertEquals(3, cart.cartCount().value)
            assertEquals(2, notifications.unreadCount().value)
        }
    }

    @Test
    fun aRefusedSignInCarriesTheReason() {
        backend.answer("POST buyer/users/sign_in", """{"message":"account locked"}""", 423)
        val r = resultOf { auth.login("budi", "x", it) }
        assertTrue(r.isSuccess)
        assertFalse(r.data!!.authenticated)
        assertEquals("account locked", r.data!!.message)
        backend.answer("POST buyer/users/sign_in", "{}", 500)
        assertTrue(resultOf { auth.login("budi", "x", it) }.isError)
        backend.answer("POST buyer/users/sign_in", """{"id_token":"jwt"}""")
        assertFalse("no user", resultOf { auth.login("budi", "x", it) }.data!!.authenticated)
        assertEquals("", backend.session.authToken)
    }

    @Test
    fun signingInWithACode() {
        backend.answer("POST buyer/users/sign_in", """{"message":"otp required","data":$code}""", 202)
        val otp = resultOf { auth.login("budi", "x", it) }.data!!.otp!!
        assertEquals("123456", otp.code)

        backend.answer("POST buyer/users/sign_in/whatsapp", waiting, 202)
        assertEquals(CodeWait.State.WAITING, resultOf { auth.signInWhatsapp("Budi", "c", it) }.data!!.state)
        assertEquals(mapOf("login" to "budi", "challenge" to "c"), body())
        backend.answer("POST buyer/users/sign_in/whatsapp", """{"data":$signedIn}""", 201)
        val done = resultOf { auth.signInWhatsapp("budi", "c", it) }.data!!
        assertEquals(CodeWait.State.DONE, done.state)
        assertTrue(done.value!!.authenticated)
        assertEquals("jwt", backend.session.authToken)
        assertEquals(true, backend.stored.values["otpHasConfirmed"])
        backend.answer("POST buyer/users/sign_in/whatsapp", """{"data":{}}""")
        assertEquals(CodeWait.State.REFUSED, resultOf { auth.signInWhatsapp("budi", "c", it) }.data!!.state)
    }

    @Test
    fun howAPollFails() {
        val states = mapOf(410 to CodeWait.State.EXPIRED, 422 to CodeWait.State.EXPIRED, 423 to CodeWait.State.REFUSED)
        for ((status, state) in states) {
            backend.answer("POST buyer/users/unlock", """{"message":"why"}""", status)
            val r = resultOf { auth.unlock("budi", "c", it) }.data!!
            assertEquals("$status", state, r.state)
            assertEquals(if (status == 423) "why" else "", r.message)
        }
        backend.offline("POST buyer/users/unlock")
        assertTrue("asked again", resultOf { auth.unlock("budi", "c", it) }.isError)
    }

    @Test
    fun unlockingAndResettingThePassword() {
        backend.answer("POST buyer/users/unlock/request", """{"data":$code}""")
        assertEquals("c", resultOf { auth.requestUnlock("0812", it) }.data!!.challenge)
        assertEquals(mapOf("login" to "+62812"), body())
        backend.answer("POST buyer/users/unlock", waiting, 202)
        assertEquals(CodeWait.State.WAITING, resultOf { auth.unlock("0812", "c", it) }.data!!.state)
        backend.answer("POST buyer/users/unlock", """{"message":"account unlocked successfully"}""")
        assertEquals(CodeWait.State.DONE, resultOf { auth.unlock("0812", "c", it) }.data!!.state)

        backend.answer("POST buyer/users/password_reset", """{"data":$code}""")
        assertEquals("c", resultOf { auth.requestPasswordReset("0812", it) }.data!!.challenge)
        backend.answer("POST buyer/users/password_reset/confirm", waiting, 202)
        assertEquals(CodeWait.State.WAITING, resultOf { auth.resetPassword("0812", "c", "baru", it) }.data!!.state)
        backend.answer("POST buyer/users/password_reset/confirm", "{}")
        assertEquals(CodeWait.State.DONE, resultOf { auth.resetPassword("0812", "c", "baru", it) }.data!!.state)
        assertEquals(mapOf("login" to "+62812", "challenge" to "c", "password" to "YmFydQ=="), body())
    }

    // ------------------------------------------------------------------ registration

    @Test
    fun registering() {
        for (answer in listOf("""{"data":{"id":"u9"}}""", """{"id":"u9"}""")) {
            backend.answer("POST buyer/users", answer, 201)
            assertTrue(resultOf { auth.register("Budi", "budi", "0812", "x", " ", it) }.data!!.success)
            assertEquals("u9", backend.session.currentUserID)
        }
        assertEquals(setOf("name", "username", "mobile_phone", "password"), Json.obj(body()).keys)
        assertEquals(true, backend.stored.values["otpHasSent"])
        assertEquals(false, backend.stored.values["otpHasConfirmed"])
        resultOf { auth.register("Budi", "budi", "0812", "x", " KODE ", it) }
        assertEquals("KODE", Json.obj(body())["referral_code"])
        backend.answer("POST buyer/users", """{"message":"username: already exists"}""", 422)
        val refused = resultOf { auth.register("Budi", "budi", "0812", "x", null, it) }.data!!
        assertTrue(refused.failed)
        assertEquals("username: already exists", refused.message)
        backend.answer("POST buyer/users", "{}", 201)
        assertTrue(resultOf { auth.register("Budi", "budi", "0812", "x", null, it) }.data!!.failed)
        backend.offline("POST buyer/users")
        assertTrue(resultOf { auth.register("Budi", "budi", "0812", "x", null, it) }.isError)
    }

    @Test
    fun confirmingThePhone() {
        backend.signIn()
        backend.answer("POST buyer/users/mobile_phone/confirmation", """{"data":$code}""")
        assertEquals("c", resultOf(auth::requestMobilePhoneConfirmation).data!!.challenge)
        assertFalse("otpHasConfirmed" in backend.stored.values)
        backend.answer("POST buyer/users/mobile_phone/confirm", waiting, 202)
        assertEquals(CodeWait.State.WAITING, resultOf { auth.confirmMobilePhone("c", it) }.data!!.state)
        assertFalse(backend.session.isMobilePhoneConfirmed)
        backend.answer("POST buyer/users/mobile_phone/confirm", """{"data":{"mobile_phone_confirmed_at":"x"}}""")
        assertEquals(CodeWait.State.DONE, resultOf { auth.confirmMobilePhone("c", it) }.data!!.state)
        assertTrue(backend.session.isMobilePhoneConfirmed)
        assertEquals(true, backend.stored.values["otpHasConfirmed"])

        backend.prefs.remove("otpHasConfirmed")
        backend.answer("POST buyer/users/mobile_phone/confirmation", """{"message":"already confirmed"}""")
        val r = resultOf(auth::requestMobilePhoneConfirmation)
        assertTrue(r.isSuccess)
        assertNull(r.data)
        assertEquals(true, backend.stored.values["otpHasConfirmed"])
        assertEquals("0812", resultOf(auth::getPhoneNumber).data)
    }

    // ------------------------------------------------------------------ account

    private fun assertSignedOut() {
        assertEquals("", backend.session.authToken)
        assertNull(backend.session.usedVoucher)
        assertEquals(0, cart.cartCount().value)
        assertEquals(0, notifications.unreadCount().value)
    }

    @Test
    fun signingOutAlwaysWorks() {
        for (status in listOf(204, 500)) {
            backend.signIn()
            backend.session.usedVoucher = "v1"
            cart.refreshCartCount()
            backend.answer("DELETE buyer/users/sign_out", "", status)
            assertEquals(true, resultOf(account::logout).data)
            assertSignedOut()
        }
    }

    @Test
    fun changingThePassword() {
        backend.signIn()
        backend.answer("PUT buyer/users/password", """{"message":"current_password: invalid"}""", 422)
        val refused = resultOf { account.changePassword("lama", "baru", it) }
        assertEquals(AccountRepository.WRONG_CURRENT_PASSWORD, refused.message)
        assertEquals("jwt", backend.session.authToken)
        backend.answer("PUT buyer/users/password", "", 204)
        assertEquals(true, resultOf { account.changePassword("lama", "baru", it) }.data)
        assertEquals(mapOf("current_password" to "bGFtYQ==", "new_password" to "YmFydQ=="), body())
        assertSignedOut()
    }

    @Test
    fun deletingTheAccount() {
        backend.signIn()
        backend.answer("DELETE buyer/users/me", """{"message":"password: invalid"}""", 422)
        assertEquals(AccountRepository.DELETE_WRONG_PASSWORD, resultOf { account.deleteAccount("x", it) }.message)
        assertEquals("jwt", backend.session.authToken)
        backend.answer("DELETE buyer/users/me", "", 204)
        assertEquals(true, resultOf { account.deleteAccount("x", it) }.data)
        assertEquals(mapOf("password" to "eA=="), body())
        assertSignedOut()
    }

    @Test
    fun changingThePhoneNumber() {
        backend.signIn()
        backend.answer("POST buyer/users/mobile_phone/change", """{"data":$code}""")
        assertEquals("c", resultOf { account.changeMobilePhone(" 0813 ", "x", it) }.data!!.challenge)
        assertEquals(mapOf("mobile_phone" to "0813", "current_password" to "eA=="), body())
        val confirm = "POST buyer/users/mobile_phone/change/confirm"
        backend.answer(confirm, waiting, 202)
        assertEquals(CodeWait.State.WAITING, resultOf { account.confirmMobilePhoneChange("c", it) }.data!!.state)
        backend.answer(confirm, """{"message":"mobile_phone: already exists"}""", 422)
        val taken = resultOf { account.confirmMobilePhoneChange("c", it) }.data!!
        assertEquals(CodeWait.State.REFUSED, taken.state)
        assertEquals(AccountRepository.TAKEN_NUMBER, taken.message)
        backend.answer(confirm, """{"message":"mobile phone change failed"}""", 422)
        assertEquals(CodeWait.State.EXPIRED, resultOf { account.confirmMobilePhoneChange("c", it) }.data!!.state)
        backend.answer(confirm, """{"data":{"id":"u1","mobile_phone_confirmed_at":"x"}}""")
        assertEquals(CodeWait.State.DONE, resultOf { account.confirmMobilePhoneChange("c", it) }.data!!.state)
        assertTrue(backend.session.isMobilePhoneConfirmed)
    }

    // ------------------------------------------------------------------ profile, wallet, points

    @Test
    fun walletAndPointsHistories() {
        fun page(id: String, next: String) = """{"data":{"rows":[{"id":"$id"},null],"links":{"next":"$next"}}}"""
        backend.answer("GET buyer/wallets?limit=25", page("w1", backend.base + "w2"))
        backend.answer("GET w2", page("w2", ""))
        val wallets = user.getWallets(null)
        wallets.loadMore()
        assertEquals(listOf("w1", "w2"), wallets.rows().value!!.data!!.map { it.id })
        backend.answer("GET buyer/wallets?limit=25&wallet_transfer_type=1&wallet_transfer_type=2", page("w3", ""))
        assertEquals("w3", user.getWallets(listOf(1, 2)).rows().value!!.data!!.single().id)
        backend.answer("GET buyer/points?limit=25&point_type=1", page("p1", ""))
        assertEquals("p1", user.getPoints(1).rows().value!!.data!!.single().id)
    }

    @Test
    fun payouts() {
        backend.answer("POST buyer/payouts", """{"data":{"id":"x1"}}""", 201)
        assertEquals("x1", resultOf { user.requestPayout(50000, " BCA ", "123 ", "Budi", " ", it) }.data!!.id)
        assertEquals(
            mapOf("amount" to 50000L, "bank_name" to "BCA", "bank_account_number" to "123",
                "bank_account_holder" to "Budi", "note" to ""),
            body(),
        )
        backend.answer("POST buyer/payouts", """{"message":"amount: exceeds the wallet"}""", 422)
        val refused = resultOf { user.requestPayout(1, "a", "b", "c", "d", it) }
        assertEquals(UserRepository.PAYOUT_EXCEEDS_WALLET, refused.message)
        backend.answer("GET buyer/payouts?limit=1", """{"data":{"rows":[{"id":"x1"}]}}""")
        assertEquals("x1", resultOf(user::latestPayout).data!!.id)
        backend.answer("GET buyer/payouts?limit=1", """{"data":{"rows":[]}}""")
        assertNull(resultOf(user::latestPayout).data)
    }

    @Test
    fun theProfileAndItsPhoto() {
        backend.answer("PUT buyer/users/me", """{"data":{"id":"u1"}}""")
        assertEquals(true, resultOf { user.updateProfile(" Budi ", " budi ", it) }.data)
        assertEquals(mapOf("name" to "Budi", "username" to "budi"), body())
        val image = File.createTempFile("photo", ".jpg").apply { deleteOnExit() }
        backend.answer("POST buyer/photos/users", """{"data":{"filename":"a.jpg"}}""", 201)
        assertEquals(true, resultOf { user.updateProfilePhoto(image, "Budi", "budi", it) }.data)
        assertEquals(mapOf("name" to "Budi", "username" to "budi", "photo" to "a.jpg"), body())
        backend.requests.clear()
        backend.answer("POST buyer/photos/users", "{}")
        assertTrue(resultOf { user.updateProfilePhoto(image, "Budi", "budi", it) }.isError)
        backend.answer("POST buyer/photos/users", """{"message":"too large"}""", 413)
        assertEquals("too large", resultOf { user.updateProfilePhoto(image, "Budi", "budi", it) }.message)
        assertEquals(listOf("POST buyer/photos/users", "POST buyer/photos/users"), backend.lines)
    }
}
