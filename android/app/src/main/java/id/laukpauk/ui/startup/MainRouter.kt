package id.laukpauk.ui.startup

import android.content.Intent
import android.os.Bundle
import androidx.navigation.NavController
import androidx.navigation.navOptions
import id.laukpauk.R
import id.laukpauk.ui.checkout.OrderSuccessFragment
import id.laukpauk.ui.promo.DetailPromoItemFragment
import id.laukpauk.util.Json

/**
 * Named routes (banner sections, deep links) and notification links on top of the navigation graph.
 *
 * [handle] understands the `link` of the backend's notifications (see PushNotifications) and deep links
 * (`https://lp.me/<route>?id=...`).
 */
object MainRouter {

    /** The backend's app-neutral link of a notification: a resource path such as `/transactions/<id>`. */
    private const val EXTRA_LINK = "link"

    /** The argument of a route: the ID of what it opens. */
    const val ARG_ID = "id"

    /** The wallet route's tab: [WALLET_TYPE_DISCOUNT] opens the transaction discounts. */
    private const val ARG_WALLET_TYPE = "type"
    const val WALLET_TYPE_DISCOUNT = "discount"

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
                nav.open(R.id.transactionDetailFragment, "transactionId", it)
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
            "/wallet" -> nav.open(R.id.walletHistoryFragment, "walletType", args[ARG_WALLET_TYPE])
            "/points" -> nav.navigate(R.id.pointsHistoryFragment)
            "/transactions" ->
                if (id == null) nav.navigate(R.id.myOrdersFragment) else nav.open(R.id.transactionDetailFragment, "transactionId", id)
            "/vouchers" ->
                if (id == null) nav.navigate(R.id.voucherFragment) else nav.open(R.id.detailVoucherFragment, "voucherId", id)
            "/products" -> if (id != null) nav.open(R.id.productDetailFragment, "productId", id)
            "/recipes" -> if (id != null) nav.open(R.id.recipeDetailFragment, "recipeId", id)
            "/promotions" ->
                nav.open(R.id.detailPromoItemFragment, DetailPromoItemFragment.ARG_PROMOTION_ID, id.orEmpty())
            "/order_success" -> {
                // only the transaction id is known here
                val order = Bundle().apply {
                    putString(OrderSuccessFragment.ARG_TRANSACTION, Json.toJson(Json.of("id", id.orEmpty())))
                    putBoolean("removeTransactionSession", true)
                }
                nav.navigate(R.id.orderSuccessFragment, order)
            }
            else -> goHome(nav)
        }
    }

    private fun NavController.open(destination: Int, argument: String, value: String?) =
        navigate(destination, Bundle().apply { if (value != null) putString(argument, value) })

    /** Back to the home screen (kept in the stack), or the start destination's replacement when it is not there. */
    private fun goHome(nav: NavController) {
        if (!nav.isAtSplash && !nav.popBackStack(R.id.homePageFragment, false)) {
            openHome(nav)
        }
    }

    private val NavController.isAtSplash get() = currentDestination?.id == R.id.splashScreenFragment

    /** Opened from outside while the splash is showing: puts the home screen under the target instead. */
    private fun leaveSplash(nav: NavController) {
        if (nav.isAtSplash) {
            openHome(nav)
        }
    }

    private fun openHome(nav: NavController) =
        nav.navigate(R.id.homePageFragment, null, navOptions { popUpTo(R.id.splashScreenFragment) { inclusive = true } })
}
