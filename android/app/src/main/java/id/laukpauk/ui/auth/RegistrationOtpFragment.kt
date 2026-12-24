package id.laukpauk.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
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
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.laukpauk.R
import id.laukpauk.data.repository.AuthRepository
import id.laukpauk.data.repository.WhatsappCode
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.CodePanel
import id.laukpauk.ui.common.CodeResult
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.common.sendCode
import id.laukpauk.ui.theme.LaukpaukTheme
import okhttp3.OkHttpClient

/**
 * Confirms the signed-in buyer's mobile phone: it asks `POST buyer/users/mobile_phone/confirmation` for a code right
 * away, which the buyer sends from that phone's WhatsApp, and polls `POST buyer/users/mobile_phone/confirm` until it
 * came. Shown after registering, after a login while the phone is not confirmed yet, and before checkout. "Lewati"
 * keeps the buyer signed in; an expired code offers "Minta Kode" again.
 */
class RegistrationOtpFragment : Fragment() {

    private val viewModel: ConfirmPhoneViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { ConfirmPhoneViewModel(c.authRepository, c.apiClient.okHttp()) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
            val code by viewModel.codes.code.collectAsStateWithLifecycle()
            ConfirmPhoneScreen(isBusy, code, viewModel::requestCode, ::sendCode, onSkip = {
                // stays signed in without confirming now; the next login asks again
                AppContainer.from(requireContext()).session.skipRegistrationOtp()
                AuthFlow.finish(this)
            })
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.events.collectWhileStarted(viewLifecycleOwner) { event ->
            when (event) {
                AuthEvent.CodeExpired -> Messages.info(
                    this, getString(R.string.auth_confirm_phone_title), getString(R.string.whatsapp_code_expired), null,
                )
                is AuthEvent.Refused -> Messages.snack(this, event.message)
                AuthEvent.Done -> {
                    // go on with what the buyer was doing (e.g. the next checkout step, the delivery address)
                    Toast.makeText(requireContext(), R.string.auth_otp_success, Toast.LENGTH_SHORT).show()
                    AuthFlow.finish(this)
                }
                is AuthEvent.SignedIn -> AuthFlow.finish(this)
                else -> Messages.snack(this, getString(R.string.auth_failed_connection))
            }
        }
    }
}

class ConfirmPhoneViewModel(private val repository: AuthRepository, client: OkHttpClient) : CodeViewModel(client) {

    init {
        requestCode()
    }

    fun requestCode() = request(repository::requestMobilePhoneConfirmation) { answer ->
        val code = answer.data
        when {
            !answer.isSuccess -> tell(AuthEvent.ConnectionFailed)
            code == null -> tell(AuthEvent.SignedIn(isPhoneConfirmed = true)) // confirmed already
            else -> codes.watch<Boolean>(code, { repository.confirmMobilePhone(code.challenge, it) }) { tell(it.toEvent()) }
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
