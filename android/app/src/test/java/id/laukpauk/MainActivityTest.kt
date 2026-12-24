package id.laukpauk

import android.os.Looper
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavController
import androidx.navigation.toRoute
import id.laukpauk.di.AppContainer
import id.laukpauk.data.repository.awaitFailures
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.extra
import id.laukpauk.ui.nav.openWith
import org.junit.After
import org.junit.Assert.assertEquals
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
    private val screen: String get() = nav.currentDestination!!.screenName()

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
        // not waitForIdle(), which waits for animations that never end
        compose.mainClock.advanceTimeBy(100)
        awaitFailures()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun go(screen: Screen) {
        nav.navigate(screen)
        idle()
    }

    private val id = "0190aaaa-0000-7000-8000-000000000001"

    private val screens = listOf(
        Screen.Splash(), Screen.Intro, Screen.Login, Screen.Unlock(), Screen.Register, Screen.ConfirmPhone,
        Screen.PhoneNotConfirmed, Screen.ResetPassword(), Screen.Home, Screen.Categories, Screen.ProductList("Sayur"),
        Screen.Search, Screen.AllProducts, Screen.ProductDetail(id), Screen.Promotions, Screen.PromotionItem(id),
        Screen.Vouchers(), Screen.VoucherDetail(id), Screen.Recipes, Screen.RecipeDetail(id), Screen.Cart, Screen.Checkout,
        Screen.OrderSuccess, Screen.Orders(), Screen.OrderDetail(id), Screen.Invoice(id), Screen.RepeatOrder(id),
        Screen.PickOnMap(), Screen.Account, Screen.Profile, Screen.WalletHistory(), Screen.PointsHistory,
        Screen.ReferralCode, Screen.ContactUs, Screen.Notifications, Screen.NotificationDetail(id),
    )

    /** The screens that didn't show themselves but another one, e.g. Login. */
    private fun openEveryScreen(): Set<String> {
        val elsewhere = mutableSetOf<String>()
        val broken = mutableListOf<String>()
        assertEquals(nav.graph.count(), screens.size)
        for (each in screens) {
            val name = each::class.simpleName!!
            try {
                go(each)
                if (screen != name) elsewhere += name
                controller.recreate()
                idle()
                nav.popBackStack(nav.graph.startDestinationId, false)
                idle()
            } catch (e: Exception) {
                broken += "$name: $e at ${e.stackTrace.take(4)}"
            }
        }
        assertEquals(emptyList<String>(), broken)
        return elsewhere
    }

    @Test
    fun `every screen opens signed out`() {
        assertEquals(
            setOf(
                "Checkout", "Orders", "Profile", "Notifications",
                "PointsHistory", "ReferralCode", "Vouchers", "WalletHistory",
            ),
            openEveryScreen(),
        )
    }

    @Test
    fun `every screen opens signed in`() {
        AppContainer.from(controller.get()).session.saveSignIn("jwt", null, mapOf("id" to "u1"))
        assertEquals(setOf("Checkout"), openEveryScreen()) // nothing in the cart to check out
    }

    companion object {
        @BeforeClass
        @JvmStatic
        fun offline() = NoNetwork.install()
    }

    @Test
    fun `a screen that needs an account opens Login, and Back from there leaves both`() {
        go(Screen.Home)
        go(Screen.Notifications)
        assertEquals("Login", screen)
        controller.get().onBackPressedDispatcher.onBackPressed()
        idle()
        assertEquals("Home", screen)
    }

    @Test
    fun `any text can be a screen's argument`() {
        for (id in listOf("", "a/b?c=d&e", "Sayur Asem 100%", "{id}", "null")) {
            go(Screen.ProductDetail(id))
            assertEquals(Screen.ProductDetail(id), nav.currentBackStackEntry!!.toRoute<Screen.ProductDetail>())
        }
    }

    @Test
    fun `what a screen is opened with can be large, and survives rotation`() {
        val json = """[${"{\"id\":\"x\"},".repeat(20_000)}{}]"""
        nav.openWith(json, Screen.ProductList("Sayur & Buah"))
        idle()
        assertEquals("ProductList", screen)
        controller.recreate()
        idle()
        assertEquals(json, nav.currentBackStackEntry!!.extra)
    }

    @Test
    fun `tapping the bar of a tab that shows opens it once`() {
        go(Screen.Home)
        go(Screen.Recipes)
        val before = nav.currentBackStackEntry!!.id
        compose.onNodeWithText("Resep").performClick()
        idle()
        assertEquals(before, nav.currentBackStackEntry!!.id)
        compose.onNodeWithText("Beranda").performClick()
        idle()
        assertEquals("Home", screen)
    }
}
