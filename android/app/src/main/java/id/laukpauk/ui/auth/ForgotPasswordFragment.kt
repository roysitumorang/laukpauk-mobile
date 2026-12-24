package id.laukpauk.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.laukpauk.R
import id.laukpauk.data.repository.AuthRepository
import id.laukpauk.data.repository.WhatsappCode
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.CodePanel
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.common.sendCode
import id.laukpauk.ui.theme.LaukpaukTheme
import okhttp3.OkHttpClient

private const val MIN_PASSWORD_LENGTH = 8

/**
 * Resets a forgotten password: the number and the new password (twice) first, then "Minta Kode" asks
 * `POST buyer/users/password_reset` for a code, which the user sends from the account's WhatsApp; the screen polls
 * `POST buyer/users/password_reset/confirm` with the new password until it came, then opens the login screen.
 * Argument: `login` (optional).
 */
class ForgotPasswordFragment : Fragment() {

    private val viewModel: ResetPasswordViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { ResetPasswordViewModel(c.authRepository, c.apiClient.okHttp()) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
            val code by viewModel.codes.code.collectAsStateWithLifecycle()
            ResetPasswordScreen(
                arguments?.getString("login").orEmpty(),
                isBusy,
                code,
                onRequest = viewModel::requestCode,
                onMistake = { Messages.snack(this, getString(it)) },
                onSend = ::sendCode,
                onRegister = { AuthFlow.replaceWith(this, R.id.registerFragment) },
                onLogin = { AuthFlow.replaceWith(this, R.id.loginFragment) },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.events.collectWhileStarted(viewLifecycleOwner) { event ->
            when (event) {
                AuthEvent.CodeExpired ->
                    Messages.info(this, getString(R.string.auth_forgot_password), getString(R.string.whatsapp_code_expired), null)
                is AuthEvent.Refused -> Messages.snack(this, event.message)
                AuthEvent.Done -> {
                    Toast.makeText(requireContext(), R.string.auth_reset_success, Toast.LENGTH_LONG).show()
                    AuthFlow.replaceWith(this, R.id.loginFragment)
                }
                else -> Messages.snack(this, getString(R.string.auth_failed_connection))
            }
        }
    }
}

class ResetPasswordViewModel(private val repository: AuthRepository, client: OkHttpClient) : CodeViewModel(client) {

    fun requestCode(login: String, password: String) = request({ repository.requestPasswordReset(login, it) }) { answer ->
        val code = answer.data
        if (!answer.isSuccess || code == null) {
            tell(AuthEvent.ConnectionFailed)
        } else {
            codes.watch<Boolean>(code, { repository.resetPassword(login, code.challenge, password, it) }) { tell(it.toEvent()) }
        }
    }
}

/** The number and the new password twice, or the [code] to send. */
@Composable
private fun ResetPasswordScreen(
    login: String,
    isBusy: Boolean,
    code: WhatsappCode?,
    onRequest: (String, String) -> Unit,
    onMistake: (Int) -> Unit,
    onSend: (WhatsappCode) -> Unit,
    onRegister: () -> Unit,
    onLogin: () -> Unit,
) {
    val phone = rememberTextFieldState(login)
    val password = rememberTextFieldState()
    val confirmation = rememberTextFieldState()
    AuthPage(colorResource(R.color.auth_page_bg)) {
        AuthTitle(R.string.auth_forgot_password, R.string.auth_recovery_note)
        if (code != null) {
            CodePanel(code, { onSend(code) }, Modifier.padding(top = 20.dp))
        } else {
            val (phoneFocus, passwordFocus, confirmationFocus) = remember { List(3) { FocusRequester() } }
            PhoneField(phone, Modifier.padding(top = 20.dp).focusRequester(phoneFocus))
            PasswordField(
                password, R.string.auth_reset_hint_password,
                Modifier.padding(vertical = 10.dp).focusRequester(passwordFocus), ContentType.NewPassword,
            )
            PasswordField(
                confirmation, R.string.auth_reset_hint_confirm_password, Modifier.focusRequester(confirmationFocus),
            )
            BusyButton(
                R.string.whatsapp_code_request,
                isBusy,
                {
                    val typed = phone.text.toString().trim()
                    val new = password.text.toString()
                    fun mistake(field: FocusRequester, @StringRes message: Int) {
                        field.requestFocus()
                        onMistake(message)
                    }
                    when {
                        typed.isEmpty() -> phoneFocus.requestFocus()
                        new.codePointCount(0, new.length) < MIN_PASSWORD_LENGTH ->
                            mistake(passwordFocus, R.string.auth_reset_password_short)
                        new != confirmation.text.toString() ->
                            mistake(confirmationFocus, R.string.auth_reset_password_mismatch)
                        else -> onRequest(typed, new)
                    }
                },
                Modifier.padding(top = 15.dp),
            )
        }
        AuthLinks(R.string.auth_no_account_yet, onRegister, R.string.auth_login, onLogin)
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun ResetPasswordScreenPreview() = LaukpaukTheme {
    ResetPasswordScreen("0812", false, null, { _, _ -> }, {}, {}, {}, {})
}
