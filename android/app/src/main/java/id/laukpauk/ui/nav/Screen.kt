package id.laukpauk.ui.nav

import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import kotlinx.serialization.Serializable

/**
 * Every screen of the app with its arguments; [AppNavHost] says what each shows. Arguments are primitives: something
 * large (a list, an order) goes along as JSON text instead, see [openWith].
 */
@Serializable
sealed interface Screen {

    /** [forgetsSession] forgets the voucher and the delivery selection. */
    @Serializable
    data class Splash(val forgetsSession: Boolean = false) : Screen

    @Serializable
    data object Intro : Screen

    // ------------------------------------------------------------------ signing in

    @Serializable
    data object Login : Screen

    @Serializable
    data class Unlock(val login: String = "") : Screen

    @Serializable
    data object Register : Screen

    @Serializable
    data object ConfirmPhone : Screen

    @Serializable
    data object PhoneNotConfirmed : Screen

    @Serializable
    data class ResetPassword(val login: String = "") : Screen

    // ------------------------------------------------------------------ products

    @Serializable
    data object Home : Screen

    @Serializable
    data object Categories : Screen

    /** Opened [openWith] the products; those of a category ([categoryId]) can be sorted. */
    @Serializable
    data class ProductList(val title: String, val categoryId: String? = null) : Screen

    @Serializable
    data object Search : Screen

    @Serializable
    data object AllProducts : Screen

    @Serializable
    data class ProductDetail(val id: String) : Screen

    @Serializable
    data object Promotions : Screen

    /** The promotion's first item without an [itemId] (e.g. from a banner). */
    @Serializable
    data class PromotionItem(val promotionId: String, val itemId: String? = null) : Screen

    @Serializable
    data class Vouchers(val title: String? = null) : Screen

    @Serializable
    data class VoucherDetail(val id: String) : Screen

    @Serializable
    data object Recipes : Screen

    @Serializable
    data class RecipeDetail(val id: String) : Screen

    // ------------------------------------------------------------------ orders

    @Serializable
    data object Cart : Screen

    @Serializable
    data object Checkout : Screen

    /** Opened [openWith] the order. */
    @Serializable
    data object OrderSuccess : Screen

    /** [tab]: the number of the first `OrderTab`; [isToday]: starts with the orders of today only. */
    @Serializable
    data class Orders(val tab: Int = 0, val isToday: Boolean = false) : Screen

    @Serializable
    data class OrderDetail(val id: String) : Screen

    /** [number]: the order's reference number, the title and the PDF's name. */
    @Serializable
    data class Invoice(val id: String, val number: String = "") : Screen

    @Serializable
    data class RepeatOrder(val id: String) : Screen

    /** The map, at the given position (null: the middle of Medan). */
    @Serializable
    data class PickOnMap(val latitude: String? = null, val longitude: String? = null) : Screen

    // ------------------------------------------------------------------ account

    @Serializable
    data object Account : Screen

    @Serializable
    data object Profile : Screen

    /** [isDiscounts] opens the transaction discounts. */
    @Serializable
    data class WalletHistory(val isDiscounts: Boolean = false) : Screen

    @Serializable
    data object PointsHistory : Screen

    @Serializable
    data object ReferralCode : Screen

    @Serializable
    data object ContactUs : Screen

    @Serializable
    data object Notifications : Screen

    @Serializable
    data class NotificationDetail(val id: String) : Screen
}

private val AUTH_SCREENS = setOf(
    Screen.Login::class, Screen.Unlock::class, Screen.Register::class, Screen.ConfirmPhone::class,
    Screen.PhoneNotConfirmed::class, Screen.ResetPassword::class,
)

/** The screens with the bottom navigation. */
private val TAB_SCREENS = setOf(
    Screen.Home::class, Screen.Orders::class, Screen.Recipes::class, Screen.Promotions::class, Screen.Account::class,
    Screen.ProductList::class, Screen.AllProducts::class, Screen.ProductDetail::class, Screen.PromotionItem::class,
    Screen.RecipeDetail::class, Screen.RepeatOrder::class, Screen.Notifications::class, Screen.NotificationDetail::class,
)

/** One of the sign-in, registration, code and password screens. */
internal val NavDestination.isAuthScreen get() = AUTH_SCREENS.any { hasRoute(it) }

internal val NavDestination.hasBottomBar get() = TAB_SCREENS.any { hasRoute(it) }
