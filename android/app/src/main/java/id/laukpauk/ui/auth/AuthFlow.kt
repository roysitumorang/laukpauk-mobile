package id.laukpauk.ui.auth

import androidx.annotation.StringRes
import androidx.fragment.app.Fragment
import androidx.navigation.NavController
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import id.laukpauk.R
import id.laukpauk.ui.common.AuthGate

/** Navigation and dialogs shared by the auth screens. */
object AuthFlow {

    private val AUTH_SCREENS = setOf(
        R.id.loginFragment, R.id.registerFragment, R.id.registrationOtpFragment, R.id.oTPNotCompletedFragment,
        R.id.forgotPasswordFragment, R.id.unlockFragment,
    )

    /** True for the login / registration / OTP / password screens. */
    @JvmStatic
    fun isAuthScreen(destination: Int): Boolean = destination in AUTH_SCREENS

    /** Opens [destination] in place of the current screen. */
    private fun replace(nav: NavController, destination: Int) {
        val current = nav.currentDestination?.id
        nav.navigate(destination, null, navOptions { if (current != null) popUpTo(current) { inclusive = true } })
    }

    /** Moves between auth screens, replacing the current one. */
    internal fun replaceWith(fragment: Fragment, destination: Int) = replace(fragment.findNavController(), destination)

    /**
     * End of the login / registration / OTP chain: pops every auth screen and delivers LOGIN_RESULT=true to the screen
     * below (the one that required login), or opens Home when nothing is below.
     */
    internal fun finish(fragment: Fragment) {
        val nav = fragment.findNavController()
        while (true) {
            val previous = nav.previousBackStackEntry
            if (previous == null) {
                replace(nav, R.id.homePageFragment)
                return
            }
            if (!isAuthScreen(previous.destination.id)) {
                previous.savedStateHandle[AuthGate.LOGIN_RESULT] = true
                nav.popBackStack()
                return
            }
            nav.popBackStack()
        }
    }

    internal fun goHome(fragment: Fragment) {
        val nav = fragment.findNavController()
        if (!nav.popBackStack(R.id.homePageFragment, false)) {
            replace(nav, R.id.homePageFragment)
        }
    }

    /** An alert with [action] and "Tutup". */
    internal fun offer(
        fragment: Fragment,
        @StringRes title: Int,
        message: CharSequence,
        @StringRes action: Int,
        onAction: () -> Unit,
    ) {
        MaterialAlertDialogBuilder(fragment.requireContext())
            .setTitle(title)
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton(action) { _, _ -> onAction() }
            .setNegativeButton(R.string.auth_close, null)
            .show()
    }
}
