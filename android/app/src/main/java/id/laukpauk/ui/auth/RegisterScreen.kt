package id.laukpauk.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.ui.theme.LaukpaukTheme

/** [onRegister] gets what is typed and the password typed again. */
@Composable
fun RegisterScreen(
    isBusy: Boolean,
    onRegister: (Registration, String) -> Unit,
    onLogin: () -> Unit,
    onForgotPassword: () -> Unit,
) {
    val name = rememberTextFieldState()
    val username = rememberTextFieldState()
    val phone = rememberTextFieldState()
    val password = rememberTextFieldState()
    val confirmation = rememberTextFieldState()
    val referral = rememberTextFieldState()
    AuthPage(colorResource(R.color.auth_page_bg), logoGap = 50.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AuthField(name, R.string.auth_hint_name)
            AuthField(
                username, R.string.auth_hint_username,
                keyboard = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false),
                autofill = ContentType.Username,
            )
            PhoneField(phone)
            PasswordField(password, R.string.auth_hint_password)
            PasswordField(confirmation, R.string.auth_hint_confirm_password)
            AuthField(referral, R.string.auth_hint_referral_code)
            Text(
                stringResource(R.string.auth_info_referral),
                style = MaterialTheme.typography.labelSmall,
                fontStyle = FontStyle.Italic,
            )
        }
        BusyButton(
            R.string.auth_registration,
            isBusy,
            {
                val registration = Registration(
                    name.text.toString(), username.text.toString(), phone.text.toString(), password.text.toString(),
                    referral.text.toString(),
                )
                onRegister(registration, confirmation.text.toString())
            },
            Modifier.padding(top = 20.dp),
        )
        AuthLinks(R.string.auth_have_account, onLogin, R.string.auth_forgot_password, onForgotPassword)
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun RegisterScreenPreview() = LaukpaukTheme { RegisterScreen(false, { _, _ -> }, {}, {}) }
