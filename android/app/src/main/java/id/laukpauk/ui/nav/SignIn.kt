package id.laukpauk.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.withResumed
import kotlinx.coroutines.flow.filterNotNull

/** On the back stack entry of a screen: the user came back from Login signed in. */
private const val SIGNED_IN = "login_successful"

/** On the back stack entry of a screen that needs an account, once it has sent the user to Login. */
private const val SENT_TO_LOGIN = "sent_to_login"

/**
 * For a screen that needs a signed-in user: [onSignedIn] runs each time the screen shows while signed in. Otherwise
 * Login opens. Back from there still signed out, the screen closes too; it never opens Login a second time, which
 * would make Back on the Login page appear to do nothing.
 *
 * Screens that open Login themselves (the cart, the account page) use [OnSignedIn].
 */
@Composable
fun ScreenHost.RequireSignIn(onSignedIn: () -> Unit) {
    LaunchedEffect(Unit) {
        val handle = entry.savedStateHandle
        if (isSignedIn) {
            handle.remove<Boolean>(SENT_TO_LOGIN)
            handle.remove<Boolean>(SIGNED_IN)
            onSignedIn()
            return@LaunchedEffect
        }
        val cameBack = handle.remove<Boolean>(SENT_TO_LOGIN) == true
        if (!cameBack) {
            handle[SENT_TO_LOGIN] = true
        }
        entry.lifecycle.withResumed {} // not while Back is still being handled
        when {
            !isShown -> Unit // something else already navigated away
            cameBack -> if (!nav.popBackStack()) nav.navigate(Screen.Home)
            else -> open(Screen.Login)
        }
    }
}

/** Runs [action] once the user has come back from Login, or the phone confirmation, that this screen opened. */
@Composable
fun ScreenHost.OnSignedIn(action: () -> Unit) {
    val current by rememberUpdatedState(action)
    LaunchedEffect(Unit) {
        entry.savedStateHandle.getStateFlow<Boolean?>(SIGNED_IN, null).filterNotNull().collect {
            entry.savedStateHandle[SIGNED_IN] = null
            current()
        }
    }
}

/**
 * End of signing in, registering or confirming the phone: closes every such screen and tells the one below
 * ([OnSignedIn]), or opens Home when there is none.
 */
fun ScreenHost.finishSignIn() {
    while (true) {
        val previous = nav.previousBackStackEntry
        if (previous == null) {
            nav.openHome()
            return
        }
        if (!previous.destination.isAuthScreen) {
            previous.savedStateHandle[SIGNED_IN] = true
            nav.popBackStack()
            return
        }
        nav.popBackStack()
    }
}
