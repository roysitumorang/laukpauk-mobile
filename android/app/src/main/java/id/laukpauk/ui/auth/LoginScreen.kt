package id.laukpauk.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.repository.WhatsappCode
import id.laukpauk.ui.common.CodePanel
import id.laukpauk.ui.theme.LaukpaukTheme

/** The number and password, or, once they were right, the [code] to send (null: it expired, ask for a new one). */
@Composable
fun LoginScreen(
    isBusy: Boolean,
    isCodeStep: Boolean,
    code: WhatsappCode?,
    onSignIn: (String, String) -> Unit,
    onSendCode: (WhatsappCode) -> Unit,
    onChangeAccount: () -> Unit,
    onRegister: () -> Unit,
    onForgotPassword: () -> Unit,
) {
    val phone = rememberTextFieldState()
    val password = rememberTextFieldState()
    val signIn = { onSignIn(phone.text.toString(), password.text.toString()) }
    Box(Modifier.fillMaxSize()) {
        AuthPage(logoGap = 50.dp) {
            if (isCodeStep) {
                AuthTitle(R.string.auth_login_otp_title)
                if (code != null) {
                    CodePanel(code, { onSendCode(code) }, Modifier.padding(top = 16.dp))
                } else {
                    BusyButton(R.string.whatsapp_code_request_new, isBusy, signIn, Modifier.padding(top = 16.dp))
                }
                AuthLink(R.string.auth_login_otp_change, onChangeAccount, Modifier.padding(top = 20.dp))
            } else {
                PhoneField(phone)
                PasswordField(password, R.string.auth_hint_password, Modifier.padding(top = 10.dp, bottom = 20.dp))
                BusyButton(R.string.auth_login, isBusy, signIn)
                AuthLinks(R.string.auth_no_account_yet, onRegister, R.string.auth_forgot_password, onForgotPassword)
            }
        }
        if (isBusy) {
            Overlay()
        }
    }
}

@Composable
private fun Overlay() {
    Column(
        Modifier.fillMaxSize().background(colorResource(R.color.auth_loading_overlay))
            .clickable(interactionSource = null, indication = null) {},
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(Modifier.size(32.dp))
        Text(
            stringResource(R.string.auth_loading), Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(R.string.auth_loading_message),
            Modifier.padding(start = 24.dp, top = 4.dp, end = 24.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun LoginScreenPreview() = LaukpaukTheme { LoginScreen(false, false, null, { _, _ -> }, {}, {}, {}, {}) }
