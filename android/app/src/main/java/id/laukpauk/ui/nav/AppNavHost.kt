package id.laukpauk.ui.nav

import androidx.activity.ComponentActivity
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import id.laukpauk.ui.account.AccountRoute
import id.laukpauk.ui.account.ContactUsRoute
import id.laukpauk.ui.account.MyProfileRoute
import id.laukpauk.ui.account.PointsHistoryRoute
import id.laukpauk.ui.account.ReferralCodeRoute
import id.laukpauk.ui.account.WalletHistoryRoute
import id.laukpauk.ui.auth.ForgotPasswordRoute
import id.laukpauk.ui.auth.LoginRoute
import id.laukpauk.ui.auth.OTPNotCompletedRoute
import id.laukpauk.ui.auth.RegisterRoute
import id.laukpauk.ui.auth.RegistrationOtpRoute
import id.laukpauk.ui.auth.UnlockRoute
import id.laukpauk.ui.cart.CartRoute
import id.laukpauk.ui.checkout.CheckoutRoute
import id.laukpauk.ui.checkout.OrderSuccessRoute
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.delivery.DeliveryFlowViewModel
import id.laukpauk.ui.home.AllProductCategoriesRoute
import id.laukpauk.ui.home.HomePageRoute
import id.laukpauk.ui.home.ProductListRoute
import id.laukpauk.ui.location.PinGMAPSRoute
import id.laukpauk.ui.notification.NotificationDetailRoute
import id.laukpauk.ui.notification.NotificationRoute
import id.laukpauk.ui.orders.InvoiceRoute
import id.laukpauk.ui.orders.MyOrdersRoute
import id.laukpauk.ui.orders.RepeatOrderRoute
import id.laukpauk.ui.orders.TransactionDetailRoute
import id.laukpauk.ui.product.AllProductsRoute
import id.laukpauk.ui.product.ProductDetailRoute
import id.laukpauk.ui.promo.DetailPromoItemRoute
import id.laukpauk.ui.promo.PromoRoute
import id.laukpauk.ui.recipe.RecipeDetailRoute
import id.laukpauk.ui.recipe.RecipeRoute
import id.laukpauk.ui.search.SearchRoute
import id.laukpauk.ui.startup.IntroRoute
import id.laukpauk.ui.startup.SplashRoute
import id.laukpauk.ui.voucher.DetailVoucherRoute
import id.laukpauk.ui.voucher.VoucherRoute

/** What every [Screen] shows. The app opens on the splash screen. */
@Composable
fun AppNavHost(activity: ComponentActivity, nav: NavHostController, messages: Messages, modifier: Modifier = Modifier) {
    val graph = remember(activity, nav, messages) { ScreenGraph(activity, nav, messages) }
    NavHost(
        nav,
        startDestination = Screen.Splash(),
        modifier,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
    ) {
        with(graph) { screens() }
    }
}

private class ScreenGraph(
    private val activity: ComponentActivity,
    private val nav: NavHostController,
    private val messages: Messages,
) {
    private inline fun <reified T : Screen> NavGraphBuilder.screen(
        crossinline content: @Composable ScreenHost.(T) -> Unit,
    ) = composable<T> { entry ->
        val host = remember(entry) { ScreenHost(activity, nav, entry, messages) }
        val screen = remember(entry) { entry.toRoute<T>() }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { host.content(screen) }
    }

    fun NavGraphBuilder.screens() {
        screen<Screen.Splash> { SplashRoute(it) }
        screen<Screen.Intro> { IntroRoute() }

        screen<Screen.Login> { LoginRoute() }
        screen<Screen.Unlock> { UnlockRoute(it) }
        screen<Screen.Register> { RegisterRoute() }
        screen<Screen.ConfirmPhone> { RegistrationOtpRoute() }
        screen<Screen.PhoneNotConfirmed> { OTPNotCompletedRoute() }
        screen<Screen.ResetPassword> { ForgotPasswordRoute(it) }

        screen<Screen.Home> { HomePageRoute() }
        screen<Screen.Categories> { AllProductCategoriesRoute() }
        screen<Screen.ProductList> { ProductListRoute(it) }
        screen<Screen.Search> { SearchRoute() }
        screen<Screen.AllProducts> { AllProductsRoute() }
        screen<Screen.ProductDetail> { ProductDetailRoute(it) }
        screen<Screen.Promotions> { PromoRoute() }
        screen<Screen.PromotionItem> { DetailPromoItemRoute(it) }
        screen<Screen.Vouchers> { VoucherRoute(it) }
        screen<Screen.VoucherDetail> { DetailVoucherRoute(it) }
        screen<Screen.Recipes> { RecipeRoute() }
        screen<Screen.RecipeDetail> { RecipeDetailRoute(it) }

        screen<Screen.Cart> { CartRoute() }
        screen<Screen.Checkout> { CheckoutRoute() }
        screen<Screen.OrderSuccess> { OrderSuccessRoute() }
        screen<Screen.Orders> { MyOrdersRoute(it) }
        screen<Screen.OrderDetail> { TransactionDetailRoute(it) }
        screen<Screen.Invoice> { InvoiceRoute(it) }
        screen<Screen.RepeatOrder> { RepeatOrderRoute(it) }
        screen<Screen.PickOnMap> { PinGMAPSRoute(it, onPicked = DeliveryFlowViewModel.of(activity)::pin) }

        screen<Screen.Account> { AccountRoute() }
        screen<Screen.Profile> { MyProfileRoute() }
        screen<Screen.WalletHistory> { WalletHistoryRoute(it) }
        screen<Screen.PointsHistory> { PointsHistoryRoute() }
        screen<Screen.ReferralCode> { ReferralCodeRoute() }
        screen<Screen.ContactUs> { ContactUsRoute() }
        screen<Screen.Notifications> { NotificationRoute() }
        screen<Screen.NotificationDetail> { NotificationDetailRoute(it) }
    }
}
