package id.laukpauk.ui.nav

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavOptionsBuilder

private const val EXTRA = "extra"

/** Opens [screen] with [json], for what is too large for a screen's arguments; it reads it as [extra]. */
fun NavController.openWith(json: String, screen: Screen, options: NavOptionsBuilder.() -> Unit = {}) {
    navigate(screen, options)
    currentBackStackEntry!!.savedStateHandle[EXTRA] = json
}

/** The JSON text the screen was opened with. */
val NavBackStackEntry.extra: String? get() = savedStateHandle[EXTRA]

/** Back to the home page, or a new one with nothing behind it when it isn't open. */
fun NavController.goHome() {
    if (!popBackStack<Screen.Home>(inclusive = false)) {
        openHome()
    }
}

/** The home page anew, with nothing behind it. */
fun NavController.openHome() = navigate(Screen.Home) { popUpTo(graph.id) { inclusive = true } }
