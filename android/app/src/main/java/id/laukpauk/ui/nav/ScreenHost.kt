package id.laukpauk.ui.nav

import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import id.laukpauk.R
import id.laukpauk.di.AppContainer
import id.laukpauk.ui.common.AlertButton
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.openUrl
import kotlinx.coroutines.flow.Flow

/**
 * What a screen uses of the app around it: its data, opening other screens, and messages. Every screen has an
 * extension of it, e.g. `ScreenHost.CartRoute()`, that connects the screen's ViewModel, what it draws and where it
 * leads; [AppNavHost] calls it. [entry] is the screen's place in the back stack: the owner of its ViewModels.
 */
class ScreenHost(
    val activity: ComponentActivity,
    val nav: NavController,
    val entry: NavBackStackEntry,
    private val messages: Messages,
) {
    val container = AppContainer.from(activity)

    /** Ends with the activity, not with the screen: check [isShown] after waiting. */
    val scope = activity.lifecycleScope

    /** False once the screen is closed or another one is over it: an answer that comes then does nothing. */
    val isShown get() = !activity.isDestroyed && nav.currentBackStackEntry?.id == entry.id

    val isSignedIn get() = container.session.authToken.isNotEmpty()

    fun getString(@StringRes id: Int, vararg args: Any?): String =
        if (args.isEmpty()) activity.getString(id) else activity.getString(id, *args)

    // ------------------------------------------------------------------ navigation

    fun open(screen: Screen) = nav.navigate(screen)

    /** Opens [screen] in place of this one. */
    fun replaceWith(screen: Screen) = nav.navigate(screen) { popUpTo(entry.destination.id) { inclusive = true } }

    fun back() {
        nav.navigateUp()
    }

    fun goHome() = nav.goHome()

    /** Starts the app again from the splash screen, with nothing behind it. */
    fun restart() = nav.navigate(Screen.Splash()) { popUpTo(nav.graph.id) { inclusive = true } }

    /** Opens a link outside the app; false when nothing can open it. */
    fun openUrl(url: String?): Boolean = activity.openUrl(url)

    // ------------------------------------------------------------------ messages

    fun toast(@StringRes text: Int) = Toast.makeText(activity, text, Toast.LENGTH_LONG).show()

    fun snack(text: String) {
        if (isShown) {
            messages.snack(text)
        }
    }

    /** [text] with "Lihat Keranjang", which opens the cart. */
    fun cartSnack(text: String) {
        if (isShown) {
            messages.snack(text, getString(R.string.view_cart)) { nav.navigate(Screen.Cart) }
        }
    }

    /** Title, message and "OK". */
    fun info(title: String, message: String, onOk: () -> Unit = {}) =
        alert(title, message, AlertButton(getString(android.R.string.ok), onOk))

    /** The last of the [buttons] is the main one. [isCancelable]: Back and tapping beside the alert close it too. */
    fun alert(title: String, message: String, vararg buttons: AlertButton, isCancelable: Boolean = false) {
        if (isShown) {
            messages.alert(title, message, buttons.toList(), isCancelable)
        }
    }

    /** Shows a bottom sheet; [content] gets the function that closes it. */
    fun sheet(content: @Composable (dismiss: () -> Unit) -> Unit) = messages.sheet(content)
}

/** Runs [action] for each value (e.g. a ViewModel's one-time event) while the screen is visible. */
@Composable
fun <T> OnEach(flow: Flow<T>, action: (T) -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val current by rememberUpdatedState(action)
    LaunchedEffect(flow, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { flow.collect { current(it) } }
    }
}
