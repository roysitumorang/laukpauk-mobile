package id.laukpauk.ui.common

import android.os.Handler
import android.os.Looper
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.di.AppContainer

/**
 * Screens that need a signed-in user.
 *
 * ```
 * // in the gated screen's onViewCreated:
 * AuthGate.require(this) { loadContent() }
 * ```
 * Signed in: `onAuthenticated` runs immediately. Otherwise the gated screen remembers, on its own back-stack entry, that
 * it sent the user to Login, and opens Login. Whenever the gated screen comes back (its view is re-created) `require`
 * runs again:
 * - signed in by then: `onAuthenticated` runs;
 * - still signed out and Login was already opened from here: the user left Login with Back, so the gated screen closes
 *   too. It never opens Login a second time, which is what made Back on the Login page appear to do nothing.
 *
 * Opening Login and closing the screen both wait until the gated screen is resumed and the current fragment
 * transaction has finished; navigating from inside `onViewCreated` while Back is still being handled is not reliable.
 *
 * After a successful login AuthFlow.finish publishes `LOGIN_RESULT = true` to the screen below and pops back; screens
 * that open Login themselves (the cart, the account page) observe that result.
 */
object AuthGate {

    const val LOGIN_RESULT = "login_successful"

    /** Set on the gated screen's back-stack entry once it has sent the user to Login. */
    private const val SENT_TO_LOGIN = "auth_gate_sent_to_login"

    @JvmStatic
    fun isSignedIn(fragment: Fragment): Boolean =
        AppContainer.from(fragment.requireContext()).session.authToken.isNotEmpty()

    @JvmStatic
    fun require(fragment: Fragment, onAuthenticated: Runnable) {
        val nav = fragment.findNavController()
        val entry = nav.currentBackStackEntry
        val handle = entry?.savedStateHandle
        if (isSignedIn(fragment)) {
            handle?.remove<Boolean>(SENT_TO_LOGIN)
            handle?.remove<Boolean>(LOGIN_RESULT)
            onAuthenticated.run()
            return
        }
        if (entry == null || handle == null) {
            return
        }
        val gated = entry.destination.id
        val cameBack = handle.get<Boolean>(SENT_TO_LOGIN) == true
        if (cameBack) {
            handle.remove<Boolean>(SENT_TO_LOGIN)
        } else {
            handle[SENT_TO_LOGIN] = true
        }
        whenResumed(fragment) {
            when {
                nav.currentDestination?.id != gated -> Unit // something else already navigated away
                cameBack -> close(nav)
                else -> nav.navigate(R.id.loginFragment)
            }
        }
    }

    /** Runs [action] once, after the fragment's view is resumed and the running transaction is done. */
    private fun whenResumed(fragment: Fragment, action: () -> Unit) {
        val lifecycle = fragment.viewLifecycleOwner.lifecycle
        lifecycle.addObserver(object : LifecycleEventObserver {
            override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
                if (event != Lifecycle.Event.ON_RESUME) {
                    return
                }
                lifecycle.removeObserver(this)
                Handler(Looper.getMainLooper()).post {
                    if (fragment.isAdded && fragment.view != null &&
                        lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                    ) {
                        action()
                    }
                }
            }
        })
    }

    /** Closes the gated screen: back to whatever is below it, or to Home when it is the first screen. */
    private fun close(nav: NavController) {
        if (nav.popBackStack()) {
            return
        }
        val options = NavOptions.Builder()
        nav.currentDestination?.let { options.setPopUpTo(it.id, true) }
        nav.navigate(R.id.homePageFragment, null, options.build())
    }
}
