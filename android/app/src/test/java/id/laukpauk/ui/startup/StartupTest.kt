package id.laukpauk.ui.startup

import android.app.NotificationManager
import android.content.Intent
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.viewpager2.widget.ViewPager2
import id.laukpauk.MainActivity
import id.laukpauk.R
import id.laukpauk.ScreenTest
import id.laukpauk.data.model.delivery.DeliverySchedule
import id.laukpauk.push.PushNotifications
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast
import java.time.OffsetDateTime

/** The splash and intro, links and notifications that open the app, the expired schedule and session. */
class StartupTest : ScreenTest() {

    private fun pass(seconds: Int) = repeat(seconds * 10 / 7 + 1) { idle() }

    private fun openFrom(intent: Intent) {
        controller.newIntent(intent)
        idle()
    }

    private fun openLink(url: String) = openFrom(Intent(Intent.ACTION_VIEW, url.toUri()))

    private fun secondPage() {
        activity.findViewById<ViewPager2>(R.id.pager).setCurrentItem(1, false)
        idle()
    }

    // ------------------------------------------------------------------ splash, intro

    @Test
    fun `the first start shows the intro, the next ones Home`() {
        open(R.id.splashScreenFragment)
        assertEquals("splashScreenFragment", screen)
        pass(1)
        assertEquals("introPageFragment", screen)
        assertFalse("Belanja Sekarang" in texts())
        secondPage()
        tap("Belanja Sekarang")
        assertEquals("splashScreenFragment", screen)
        pass(1)
        assertEquals("homePageFragment", screen)
        open(R.id.splashScreenFragment)
        pass(1)
        assertEquals("homePageFragment", screen)
    }

    @Test
    fun `an unconfirmed registration goes on with its code`() {
        container.startupRepository.markAppStarted()
        container.prefs.setBool("otpHasSent", true)
        open(R.id.splashScreenFragment)
        pass(1)
        assertEquals("registrationOtpFragment", screen)
    }

    // ------------------------------------------------------------------ links

    @Test
    fun `links open their screens`() {
        signIn()
        val links = mapOf(
            "wallet?type=discount" to "walletHistoryFragment", "points" to "pointsHistoryFragment",
            "transactions" to "myOrdersFragment", "transactions?id=t1" to "transactionDetailFragment",
            "vouchers" to "voucherFragment", "vouchers?id=w1" to "detailVoucherFragment",
            "products?id=p1" to "productDetailFragment", "promotions?id=r1" to "detailPromoItemFragment",
            "recipes?id=c1" to "recipeDetailFragment",
        )
        for ((link, destination) in links) {
            openLink("https://lp.me/$link")
            assertEquals(link, destination, screen)
            back()
            assertEquals("homePageFragment", screen)
        }
        openLink("https://lp.me/transactions?id=t1")
        assertEquals("t1", argument("transactionId"))
        openLink("https://lp.me/unknown")
        assertEquals("homePageFragment", screen)
        openLink("https://lp.me/")
        assertEquals("homePageFragment", screen)
    }

    @Test
    fun `a link that starts the app opens above Home, once`() {
        controller.pause().stop().destroy()
        signIn()
        val link = Intent(Intent.ACTION_VIEW, "https://lp.me/points".toUri())
        controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, link).setup()
        idle()
        assertEquals("pointsHistoryFragment", screen)
        back()
        assertEquals("homePageFragment", screen)
        rotate()
        assertEquals("homePageFragment", screen)
    }

    @Test
    fun `a tapped notification opens its order`() {
        signIn()
        openFrom(PushNotifications.openIntent(app, mapOf("link" to "/transactions/t9", "event" to "paid")))
        assertEquals("transactionDetailFragment", screen)
        assertEquals("t9", argument("transactionId"))
        back()
        openFrom(PushNotifications.openIntent(app, mapOf("link" to "/other/t9")))
        assertEquals("homePageFragment", screen)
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
        open(R.id.userAndDashboardFragment)
        assertEquals("loginFragment", screen)
        assertEquals("", container.session.authToken)
        assertEquals(app.getString(R.string.session_expired), ShadowToast.getTextOfLatestToast())
        back()
        assertEquals("homePageFragment", screen)
    }

    @Test
    fun `the bottom navigation`() {
        for (tab in listOf(R.id.myOrdersFragment to "Pesanan", R.id.recipeFragment to "Resep", R.id.promoFragment to "Promo", R.id.homePageFragment to "Beranda")) {
            if (tab.first == R.id.myOrdersFragment) signIn()
            tap(tab.second)
            assertEquals(app.resources.getResourceEntryName(tab.first), screen)
            if ("offline" in texts()) tap("OK")
        }
        open(R.id.loginFragment)
        assertFalse("Beranda" in texts())
    }

    @org.junit.After
    fun again() = startAgain()

    companion object {
        /** The app's start is counted once per process, which runs many tests. */
        @org.junit.BeforeClass
        @JvmStatic
        fun startAgain() = AppStartup::class.java.getDeclaredField("started").run {
            isAccessible = true
            setBoolean(null, false)
        }
    }
}
