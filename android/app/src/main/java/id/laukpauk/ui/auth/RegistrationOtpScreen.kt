package id.laukpauk.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.data.repository.AuthRepository
import id.laukpauk.data.repository.WhatsappCode
import id.laukpauk.ui.common.CodePanel
import id.laukpauk.ui.common.CodeResult
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.common.sendCode
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.nav.finishSignIn
import id.laukpauk.ui.theme.LaukpaukTheme
import okhttp3.OkHttpClient

/**
 * Confirms the signed-in buyer's mobile phone: it asks `POST buyer/users/mobile_phone/confirmation` for a code right
 * away, which the buyer sends from that phone's WhatsApp, and polls `POST buyer/users/mobile_phone/confirm` until it
 * came. Shown after registering, after a login while the phone is not confirmed yet, and before checkout. "Lewati"
 * keeps the buyer signed in; an expired code offers "Minta Kode" again.
 */
@Composable
fun ScreenHost.RegistrationOtpRoute() {
    val viewModel = viewModel { ConfirmPhoneViewModel(container.authRepository, container.apiClient.okHttp()) }
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val code by viewModel.codes.code.collectAsStateWithLifecycle()
    ConfirmPhoneScreen(isBusy, code, viewModel::requestCode, this::sendCode, onSkip = {
        // stays signed in without confirming now; the next login asks again
        container.session.skipRegistrationOtp()
        finishSignIn()
    })
    OnEach(viewModel.events) { event ->
        when (event) {
            AuthEvent.CodeExpired -> info(getString(R.string.auth_confirm_phone_title), getString(R.string.whatsapp_code_expired))
            is AuthEvent.Refused -> snack(event.message)
            AuthEvent.Done -> {
                // go on with what the buyer was doing (e.g. the next checkout step, the delivery address)
                toast(R.string.auth_otp_success)
                finishSignIn()
            }
            is AuthEvent.SignedIn -> finishSignIn()
            else -> snack(getString(R.string.auth_failed_connection))
        }
    }
}

class ConfirmPhoneViewModel(private val repository: AuthRepository, client: OkHttpClient) : CodeViewModel(client) {

    init {
        requestCode()
    }

    fun requestCode() = whileBusy {
        val answer = repository.requestMobilePhoneConfirmation()
        val code = answer.data
        when {
            !answer.isSuccess -> tell(AuthEvent.ConnectionFailed)
            code == null -> tell(AuthEvent.SignedIn(isPhoneConfirmed = true)) // confirmed already
            else -> codes.watch(code, { repository.confirmMobilePhone(code.challenge) }) { tell(it.toEvent()) }
        }
    }
}

internal fun CodeResult<Boolean>.toEvent(): AuthEvent = when (this) {
    is CodeResult.Done -> AuthEvent.Done
    CodeResult.Expired -> AuthEvent.CodeExpired
    is CodeResult.Refused -> AuthEvent.Refused(message)
}

@Composable
private fun ConfirmPhoneScreen(
    isBusy: Boolean,
    code: WhatsappCode?,
    onRequest: () -> Unit,
    onSend: (WhatsappCode) -> Unit,
    onSkip: () -> Unit,
) {
    AuthPage(colorResource(R.color.auth_page_bg)) {
        AuthTitle(R.string.auth_confirm_phone_title, R.string.auth_otp_note)
        if (code != null) {
            CodePanel(code, { onSend(code) }, Modifier.padding(top = 20.dp))
        }
        Row(Modifier.padding(top = 20.dp), Arrangement.spacedBy(5.6.dp)) {
            if (code == null) {
                BusyButton(R.string.whatsapp_code_request, isBusy, onRequest)
            }
            SecondaryButton(stringResource(R.string.auth_skip), onSkip, shape = CircleShape)
        }
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun ConfirmPhoneScreenPreview() = LaukpaukTheme {
    ConfirmPhoneScreen(false, WhatsappCode("123456", "c", WhatsappCode.CHANNEL_WHATSAPP, "", 0), {}, {}, {})
}
