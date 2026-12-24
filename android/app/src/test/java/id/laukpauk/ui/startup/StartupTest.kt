package id.laukpauk.ui.startup

import android.app.NotificationManager
import android.content.Intent
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import id.laukpauk.MainActivity
import id.laukpauk.R
import id.laukpauk.ScreenTest
import id.laukpauk.data.model.delivery.DeliverySchedule
import id.laukpauk.push.PushNotifications
import id.laukpauk.ui.nav.Screen
import java.time.OffsetDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

/** The splash and intro, links and notifications that open the app, the expired schedule and session. */
class StartupTest : ScreenTest() {

    private fun pass(seconds: Int) = repeat(seconds * 10 / 7 + 1) { idle() }

    private fun openFrom(intent: Intent) {
        controller.newIntent(intent)
        idle()
    }

    private fun openLink(url: String) = openFrom(Intent(Intent.ACTION_VIEW, url.toUri()))

    private fun secondPage() {
        compose.onNode(hasScrollAction()).performTouchInput { swipeLeft() }
        idle()
    }

    // ------------------------------------------------------------------ splash, intro

    @Test
    fun `the first start shows the intro, the next ones Home`() {
        open(Screen.Splash())
        assertEquals("Splash", screen)
        pass(1)
        assertEquals("Intro", screen)
        assertFalse("Belanja Sekarang" in texts())
        secondPage()
        tap("Belanja Sekarang")
        assertEquals("Splash", screen)
        pass(1)
        assertEquals("Home", screen)
        open(Screen.Splash())
        pass(1)
        assertEquals("Home", screen)
    }

    @Test
    fun `an unconfirmed registration goes on with its code`() {
        container.startupRepository.markAppStarted()
        container.prefs.setBool("otpHasSent", true)
        open(Screen.Splash())
        pass(1)
        assertEquals("ConfirmPhone", screen)
    }

    // ------------------------------------------------------------------ links

    @Test
    fun `links open their screens`() {
        signIn()
        val links = mapOf(
            "wallet?type=discount" to "WalletHistory", "points" to "PointsHistory",
            "transactions" to "Orders", "transactions?id=t1" to "OrderDetail",
            "vouchers" to "Vouchers", "vouchers?id=w1" to "VoucherDetail",
            "products?id=p1" to "ProductDetail", "promotions?id=r1" to "PromotionItem",
            "recipes?id=c1" to "RecipeDetail",
        )
        for ((link, destination) in links) {
            openLink("https://lp.me/$link")
            assertEquals(link, destination, screen)
            back()
            assertEquals("Home", screen)
        }
        openLink("https://lp.me/transactions?id=t1")
        assertEquals("t1", argument("id"))
        openLink("https://lp.me/unknown")
        assertEquals("Home", screen)
        openLink("https://lp.me/")
        assertEquals("Home", screen)
    }

    @Test
    fun `a link that starts the app opens above Home, once`() {
        controller.pause().stop().destroy()
        signIn()
        val link = Intent(Intent.ACTION_VIEW, "https://lp.me/points".toUri())
        controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, link).setup()
        idle()
        assertEquals("PointsHistory", screen)
        back()
        assertEquals("Home", screen)
        rotate()
        assertEquals("Home", screen)
    }

    @Test
    fun `a tapped notification opens its order`() {
        signIn()
        openFrom(PushNotifications.openIntent(app, mapOf("link" to "/transactions/t9", "event" to "paid")))
        assertEquals("OrderDetail", screen)
        assertEquals("t9", argument("id"))
        back()
        openFrom(PushNotifications.openIntent(app, mapOf("link" to "/other/t9")))
        assertEquals("Home", screen)
    }

    @Test
    fun `showing a push`() {
        PushNotifications.createChannel(app)
        PushNotifications.show(app, 7, "", "Pesanan dibayar", null, mapOf("link" to "/transactions/t9"))
        val shown = shadowOf(app.getSystemService<NotificationManager>()).getNotification(7)
        assertEquals(app.getString(R.string.app_name), shadowOf(shown).contentTitle.toString())
        assertEquals("Pesanan dibayar", shadowOf(shown).contentText.toString())
        val intent = shadowOf(shown.contentIntent).savedIntent
        assertEquals("/transactions/t9", intent.getStringExtra("link"))
    }

    // ------------------------------------------------------------------ expiry

    private fun chooseSchedule(time: OffsetDateTime) {
        val code = time.withNano(0).toString()
        container.deliveryRepository.save(
            true, "3.5", "98.6", code, "Jl. Melati 1",
            mapOf(DeliverySchedule.KEY_CODE to code, DeliverySchedule.KEY_DELIVERY_TIME to code),
        ) {}
    }

    @Test
    fun `an expired schedule is told and forgotten`() {
        chooseSchedule(OffsetDateTime.now().plusHours(1))
        pass(6)
        assertTrue(container.deliveryRepository.current().isSet)
        chooseSchedule(OffsetDateTime.now().minusHours(1))
        pass(6)
        assertTrue("Jadwal Pengantaran Kadaluarsa" in texts())
        assertFalse(container.deliveryRepository.current().isSet)
        tap("OK")
        pass(6)
        assertFalse("Jadwal Pengantaran Kadaluarsa" in texts())
    }

    @Test
    fun `an expired session asks to sign in again`() {
        signIn()
        backend.answer("GET buyer/users/me", """{"message":"unauthorized"}""", 401)
        open(Screen.Account)
        assertEquals("Login", screen)
        assertEquals("", container.session.authToken)
        assertEquals(app.getString(R.string.session_expired), ShadowToast.getTextOfLatestToast())
        back()
        assertEquals("Home", screen)
    }

    @Test
    fun `the bottom navigation`() {
        for (tab in listOf("Orders" to "Pesanan", "Recipes" to "Resep", "Promotions" to "Promo", "Home" to "Beranda")) {
            if (tab.first == "Orders") signIn()
            tap(tab.second)
            assertEquals(tab.first, screen)
            if ("offline" in texts()) tap("OK")
        }
        open(Screen.Login)
        assertFalse("Beranda" in texts())
    }
}
