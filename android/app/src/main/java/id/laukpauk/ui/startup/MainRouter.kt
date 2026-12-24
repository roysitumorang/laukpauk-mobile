package id.laukpauk.ui.startup

import android.content.Intent
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.goHome
import id.laukpauk.ui.nav.openHome
import id.laukpauk.ui.nav.openWith
import id.laukpauk.util.Json

/**
 * Named routes (banner sections, deep links) and notification links on top of [Screen]s.
 *
 * [handle] understands the `link` of the backend's notifications (see PushNotifications) and deep links
 * (`https://lp.me/<route>?id=...`).
 */
object MainRouter {

    /** The backend's app-neutral link of a notification: a resource path such as `/transactions/<id>`. */
    private const val EXTRA_LINK = "link"

    /** The argument of a route: the ID of what it opens. */
    const val ARG_ID = "id"

    /** The wallet route's tab: [TYPE_DISCOUNT] opens the transaction discounts. */
    private const val ARG_WALLET_TYPE = "type"
    private const val TYPE_DISCOUNT = "discount"

    private val TRANSACTION_LINK = Regex("/transactions/([^/]+)")

    /** The transaction ID of a `/transactions/<id>` link; null for any other link. */
    fun transactionIdOf(link: String?): String? = link?.let { TRANSACTION_LINK.matchEntire(it) }?.groupValues?.get(1)

    /**
     * Deep links (VIEW intents) and notification taps that opened MainActivity: a notification's `link` first, then a
     * deep link's path and query. Each intent is handled once.
     */
    fun handle(nav: NavController, intent: Intent) {
        val link = intent.getStringExtra(EXTRA_LINK)
        if (link != null) {
            intent.removeExtra(EXTRA_LINK)
            transactionIdOf(link)?.let {
                leaveSplash(nav)
                nav.navigate(Screen.OrderDetail(it))
            }
            return
        }
        val url = intent.data?.takeIf { intent.action == Intent.ACTION_VIEW } ?: return
        intent.data = null
        val path = url.path.orEmpty()
        if (path.isNotEmpty() && path != "/") {
            leaveSplash(nav)
            route(nav, path, url.queryParameterNames.associateWith { url.getQueryParameter(it) })
        }
    }

    /**
     * Opens a named route: the backend's link names (`/products`, `/recipes`, `/promotions`, `/vouchers`) and
     * `/transactions`, `/order_success`, `/wallet`, `/points`; the app's start for an unknown one.
     */
    fun route(nav: NavController, name: String, args: Map<String, String?>) {
        val id = args[ARG_ID]
        when (name) {
            "/wallet" -> nav.navigate(Screen.WalletHistory(args[ARG_WALLET_TYPE].equals(TYPE_DISCOUNT, ignoreCase = true)))
            "/points" -> nav.navigate(Screen.PointsHistory)
            "/transactions" -> nav.navigate(if (id == null) Screen.Orders() else Screen.OrderDetail(id))
            "/vouchers" -> nav.navigate(if (id == null) Screen.Vouchers() else Screen.VoucherDetail(id))
            "/products" -> if (id != null) nav.navigate(Screen.ProductDetail(id))
            "/recipes" -> if (id != null) nav.navigate(Screen.RecipeDetail(id))
            "/promotions" -> nav.navigate(Screen.PromotionItem(id.orEmpty()))
            // only the transaction id is known here
            "/order_success" -> nav.openWith(Json.toJson(Json.of("id", id.orEmpty())), Screen.OrderSuccess)
            else -> if (!nav.isAtSplash) nav.goHome()
        }
    }

    private val NavController.isAtSplash get() = currentDestination?.hasRoute<Screen.Splash>() == true

    /** Opened from outside while the splash is showing: puts the home screen under the target instead. */
    private fun leaveSplash(nav: NavController) {
        if (nav.isAtSplash) {
            nav.openHome()
        }
    }
}
