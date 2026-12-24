package id.laukpauk.ui.auth

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.ui.common.AlertButton
import id.laukpauk.ui.common.sendCode
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.nav.finishSignIn

/**
 * Sign-in with the phone number and password. When the backend also wants a code sent from the account's WhatsApp
 * (setting otp_required_for_login), the credentials hide and the code shows with a button that opens WhatsApp; the
 * screen polls until it came, and an expired code offers a new one (signing in again).
 */
@Composable
fun ScreenHost.LoginRoute() {
    val viewModel = viewModel { LoginViewModel(container.authRepository, container.apiClient.okHttp()) }
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isCodeStep by viewModel.isCodeStep.collectAsStateWithLifecycle()
    val code by viewModel.codes.code.collectAsStateWithLifecycle()
    LoginScreen(
        isBusy,
        isCodeStep,
        code,
        onSignIn = viewModel::signIn,
        onSendCode = this::sendCode,
        onChangeAccount = viewModel::changeAccount,
        onRegister = { replaceWith(Screen.Register) },
        onForgotPassword = { replaceWith(Screen.ResetPassword()) },
    )
    OnEach(viewModel.events) { event ->
        when (event) {
            AuthEvent.CodeExpired ->
                info(getString(R.string.auth_login_otp_title), getString(R.string.whatsapp_code_expired))
            is AuthEvent.Refused -> refused(event.message, viewModel.login)
            is AuthEvent.SignedIn -> openNext(event)
            else -> snack(getString(R.string.auth_failed_connection))
        }
    }
}

/** The alert for a refused sign-in: a locked account offers the unlock screen, a wrong password the reset. */
private fun ScreenHost.refused(message: String, login: String) {
    if (message == LoginViewModel.MESSAGE_LOCKED) {
        offer(getString(R.string.auth_login_locked), R.string.auth_unlock_open, Screen.Unlock(login))
        return
    }
    val advice = if (message == LoginViewModel.MESSAGE_LAST_ATTEMPT) {
        R.string.auth_login_last_attempt
    } else {
        R.string.auth_login_failed_suggestion
    }
    val text = getString(R.string.auth_login_failed) + "\n\n" + getString(advice)
    offer(text, R.string.auth_forgot_password, Screen.ResetPassword(login))
}

private fun ScreenHost.offer(message: String, @StringRes action: Int, screen: Screen) = alert(
    getString(R.string.auth_login_heading), message,
    AlertButton(getString(R.string.auth_close)), AlertButton(getString(action)) { open(screen) },
)

/** Signed in: back to where the user came from, or first confirms the phone (it can be skipped there). */
internal fun ScreenHost.openNext(event: AuthEvent.SignedIn) {
    if (event.isPhoneConfirmed) {
        finishSignIn()
    } else {
        replaceWith(Screen.ConfirmPhone)
    }
}
