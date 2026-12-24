package id.laukpauk.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.laukpauk.R
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen

/** Registers a buyer. The new account is signed in right away, then confirms its phone. */
class RegisterFragment : Fragment() {

    private val viewModel: RegisterViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { RegisterViewModel(c.authRepository, c.apiClient.okHttp()) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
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
                onLogin = { AuthFlow.replaceWith(this, R.id.loginFragment) },
                onForgotPassword = { AuthFlow.replaceWith(this, R.id.forgotPasswordFragment) },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.events.collectWhileStarted(viewLifecycleOwner) { event ->
            when (event) {
                is AuthEvent.Refused -> refused(event.message)
                is AuthEvent.SignedIn -> openNext(event)
                AuthEvent.Registered -> tell(getString(R.string.auth_register_success)) {
                    AuthFlow.replaceWith(this, R.id.loginFragment)
                }
                else -> Messages.snack(this, getString(R.string.auth_failed_connection))
            }
        }
    }

    private fun refused(message: String) = tell(getString(R.string.auth_register_failed, message))

    private fun tell(message: String, afterOk: Runnable? = null) =
        Messages.info(this, getString(R.string.auth_register_heading), message, afterOk)
}
