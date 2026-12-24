package id.laukpauk.ui.auth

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.data.repository.AuthRepository
import id.laukpauk.data.repository.WhatsappCode
import id.laukpauk.ui.common.CodePanel
import id.laukpauk.ui.common.sendCode
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.theme.LaukpaukTheme
import okhttp3.OkHttpClient

/**
 * Unlocks an account that is locked after too many failed sign-ins: `POST buyer/users/unlock/request` gives a code to
 * send from the account's WhatsApp, and `POST buyer/users/unlock` is polled until it came.
 */
@Composable
fun ScreenHost.UnlockRoute(screen: Screen.Unlock) {
    val viewModel = viewModel { UnlockViewModel(container.authRepository, container.apiClient.okHttp()) }
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val code by viewModel.codes.code.collectAsStateWithLifecycle()
    UnlockScreen(
        screen.login, isBusy, code,
        onRequest = viewModel::requestCode, onSend = this::sendCode,
    )
    OnEach(viewModel.events) { event ->
        when (event) {
            AuthEvent.CodeExpired ->
                info(getString(R.string.auth_unlock_title), getString(R.string.whatsapp_code_expired))
            is AuthEvent.Refused -> snack(event.message)
            AuthEvent.Done -> {
                toast(R.string.auth_unlock_success)
                nav.popBackStack()
            }
            else -> snack(getString(R.string.auth_failed_connection))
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
