package id.laukpauk

import android.os.Bundle
import android.os.Looper
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.navigation.NavController
import id.laukpauk.di.AppContainer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

/** The whole app without a backend: every screen opens, survives rotation, and asks to sign in when it needs to. */
@RunWith(RobolectricTestRunner::class)
@Config(application = LaukpaukApp::class)
class MainActivityTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private lateinit var controller: ActivityController<MainActivity>
    private val nav: NavController get() = controller.get().navController
    private val screen: String get() = nav.currentDestination!!.label()

    private fun androidx.navigation.NavDestination.label() = RuntimeEnvironment.getApplication().resources.getResourceEntryName(id)

    @Before
    fun open() {
        compose.mainClock.autoAdvance = false // spinners never stop turning
        controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        idle()
    }

    @After
    fun close() {
        controller.pause().stop().destroy()
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        // not waitForIdle(), which waits 2 seconds for a Compose screen on an XML one
        compose.mainClock.advanceTimeBy(100)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun go(destination: Int) {
        nav.navigate(destination, Bundle().apply {
            for (id in listOf("productId", "promotionId", "voucherId", "recipeId", "transactionId", "notificationId")) {
                putString(id, "0190aaaa-0000-7000-8000-000000000001")
            }
            putString("transaction", "{}")
        })
        idle()
    }

    /** The destinations that didn't show their own screen but another one, e.g. Login. */
    private fun openEveryScreen(): Set<String> {
        val elsewhere = mutableSetOf<String>()
        val broken = mutableListOf<String>()
        for (destination in nav.graph.toList()) {
            try {
                go(destination.id)
                assertNotNull(controller.get().currentFragment())
                if (screen != destination.label()) elsewhere += destination.label()
                controller.recreate()
                idle()
                nav.popBackStack(nav.graph.startDestinationId, false)
                idle()
            } catch (e: Exception) {
                broken += "${destination.label()}: $e at ${e.stackTrace.take(4)}"
            }
        }
        assertEquals(emptyList<String>(), broken)
        return elsewhere
    }

    @Test
    fun `every screen opens signed out`() {
        assertEquals(
            setOf(
                "checkoutFragment", "myOrdersFragment", "myProfileFragment", "notificationFragment",
                "pointsHistoryFragment", "referralCodeFragment", "voucherFragment", "walletHistoryFragment",
            ),
            openEveryScreen(),
        )
    }

    @Test
    fun `every screen opens signed in`() {
        AppContainer.from(controller.get()).session.saveSignIn("jwt", null, mapOf("id" to "u1"))
        assertEquals(setOf("checkoutFragment"), openEveryScreen()) // nothing in the cart to check out
    }

    companion object {
        @BeforeClass
        @JvmStatic
        fun offline() = NoNetwork.install()
    }

    @Test
    fun `a screen that needs an account opens Login, and Back from there leaves both`() {
        go(R.id.homePageFragment)
        go(R.id.notificationFragment)
        assertEquals("loginFragment", screen)
        controller.get().onBackPressedDispatcher.onBackPressed()
        idle()
        assertEquals("homePageFragment", screen)
    }
}
