package id.laukpauk.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.common.sendCode

/**
 * Sign-in with the phone number and password. When the backend also wants a code sent from the account's WhatsApp
 * (setting otp_required_for_login), the credentials hide and the code shows with a button that opens WhatsApp; the
 * screen polls until it came, and an expired code offers a new one (signing in again).
 */
class LoginFragment : Fragment() {

    private val viewModel: LoginViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { LoginViewModel(c.authRepository, c.apiClient.okHttp()) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
            val isCodeStep by viewModel.isCodeStep.collectAsStateWithLifecycle()
            val code by viewModel.codes.code.collectAsStateWithLifecycle()
            LoginScreen(
                isBusy,
                isCodeStep,
                code,
                onSignIn = viewModel::signIn,
                onSendCode = ::sendCode,
                onChangeAccount = viewModel::changeAccount,
                onRegister = { AuthFlow.replaceWith(this, R.id.registerFragment) },
                onForgotPassword = { AuthFlow.replaceWith(this, R.id.forgotPasswordFragment) },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.events.collectWhileStarted(viewLifecycleOwner) { event ->
            when (event) {
                AuthEvent.CodeExpired ->
                    Messages.info(this, getString(R.string.auth_login_otp_title), getString(R.string.whatsapp_code_expired), null)
                is AuthEvent.Refused -> refused(event.message)
                is AuthEvent.SignedIn -> openNext(event)
                else -> Messages.snack(this, getString(R.string.auth_failed_connection))
            }
        }
    }

    /** The alert for a refused sign-in: a locked account offers the unlock screen, a wrong password the reset. */
    private fun refused(message: String) {
        val args = Bundle().apply { putString("login", viewModel.login) }
        if (message == LoginViewModel.MESSAGE_LOCKED) {
            AuthFlow.offer(this, R.string.auth_login_heading, getString(R.string.auth_login_locked), R.string.auth_unlock_open) {
                findNavController().navigate(R.id.unlockFragment, args)
            }
            return
        }
        val advice = if (message == LoginViewModel.MESSAGE_LAST_ATTEMPT) {
            R.string.auth_login_last_attempt
        } else {
            R.string.auth_login_failed_suggestion
        }
        val text = getString(R.string.auth_login_failed) + "\n\n" + getString(advice)
        AuthFlow.offer(this, R.string.auth_login_heading, text, R.string.auth_forgot_password) {
            findNavController().navigate(R.id.forgotPasswordFragment, args)
        }
    }
}

/** Signed in: back to where the user came from, or first confirms the phone (it can be skipped there). */
internal fun Fragment.openNext(event: AuthEvent.SignedIn) {
    if (event.isPhoneConfirmed) {
        AuthFlow.finish(this)
    } else {
        AuthFlow.replaceWith(this, R.id.registrationOtpFragment)
    }
}
