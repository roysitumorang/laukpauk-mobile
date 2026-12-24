package id.laukpauk.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/** Registers a buyer. The new account is signed in right away, then confirms its phone. */
@Composable
fun ScreenHost.RegisterRoute() {
    val viewModel = viewModel { RegisterViewModel(container.authRepository, container.apiClient.okHttp()) }
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    RegisterScreen(
        isBusy,
        onRegister = { registration, confirmation ->
            // the backend takes one password, so the confirmation is checked here
            if (registration.password == confirmation) {
                viewModel.register(registration)
            } else {
                refused(getString(R.string.auth_register_password_mismatch))
            }
        },
        onLogin = { replaceWith(Screen.Login) },
        onForgotPassword = { replaceWith(Screen.ResetPassword()) },
    )
    OnEach(viewModel.events) { event ->
        when (event) {
            is AuthEvent.Refused -> refused(event.message)
            is AuthEvent.SignedIn -> openNext(event)
            AuthEvent.Registered -> tell(getString(R.string.auth_register_success)) {
                replaceWith(Screen.Login)
            }
            else -> snack(getString(R.string.auth_failed_connection))
        }
    }
}

private fun ScreenHost.refused(message: String) = tell(getString(R.string.auth_register_failed, message))

private fun ScreenHost.tell(message: String, onOk: () -> Unit = {}) =
    info(getString(R.string.auth_register_heading), message, onOk)

