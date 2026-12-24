package id.laukpauk.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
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

/**
 * Unlocks an account that is locked after too many failed sign-ins: `POST buyer/users/unlock/request` gives a code to
 * send from the account's WhatsApp, and `POST buyer/users/unlock` is polled until it came. Argument: `login`.
 */
class UnlockFragment : Fragment() {

    private val viewModel: UnlockViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { UnlockViewModel(c.authRepository, c.apiClient.okHttp()) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
            val code by viewModel.codes.code.collectAsStateWithLifecycle()
            UnlockScreen(
                arguments?.getString("login").orEmpty(), isBusy, code,
                onRequest = viewModel::requestCode, onSend = ::sendCode,
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.events.collectWhileStarted(viewLifecycleOwner) { event ->
            when (event) {
                AuthEvent.CodeExpired ->
                    Messages.info(this, getString(R.string.auth_unlock_title), getString(R.string.whatsapp_code_expired), null)
                is AuthEvent.Refused -> Messages.snack(this, event.message)
                AuthEvent.Done -> {
                    Toast.makeText(requireContext(), R.string.auth_unlock_success, Toast.LENGTH_LONG).show()
                    findNavController().popBackStack()
                }
                else -> Messages.snack(this, getString(R.string.auth_failed_connection))
            }
        }
    }
}

class UnlockViewModel(private val repository: AuthRepository, client: OkHttpClient) : CodeViewModel(client) {

    fun requestCode(login: String) = request({ repository.requestUnlock(login, it) }) { answer ->
        val code = answer.data
        if (!answer.isSuccess || code == null) {
            tell(AuthEvent.ConnectionFailed)
        } else {
            codes.watch<Boolean>(code, { repository.unlock(login, code.challenge, it) }) { tell(it.toEvent()) }
        }
    }
}

/** The account's number and "Minta Kode", or the [code] to send. */
@Composable
private fun UnlockScreen(
    login: String,
    isBusy: Boolean,
    code: WhatsappCode?,
    onRequest: (String) -> Unit,
    onSend: (WhatsappCode) -> Unit,
) {
    val phone = rememberTextFieldState(login)
    AuthPage {
        AuthTitle(R.string.auth_unlock_title, R.string.auth_unlock_note)
        if (code != null) {
            CodePanel(code, { onSend(code) }, Modifier.padding(top = 20.dp))
        } else {
            val focus = remember { FocusRequester() }
            LaunchedEffect(focus) { focus.requestFocus() }
            AuthField(
                phone, R.string.auth_hint_phone_number,
                Modifier.padding(vertical = 20.dp).focusRequester(focus),
                KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            BusyButton(
                R.string.whatsapp_code_request,
                isBusy,
                { phone.text.toString().trim().takeIf { it.isNotEmpty() }?.let(onRequest) },
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun UnlockScreenPreview() = LaukpaukTheme { UnlockScreen("0812", false, null, {}, {}) }
