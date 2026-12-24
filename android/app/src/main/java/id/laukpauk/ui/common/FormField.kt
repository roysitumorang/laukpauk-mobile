package id.laukpauk.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.ui.theme.LaukpaukTheme

/** An outlined field of a form. Under it: the [error], else the [helper]. */
@Composable
fun FormField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String? = null,
    hint: String? = null,
    error: String? = null,
    helper: String? = null,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    input: InputTransformation? = null,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
) {
    val style = MaterialTheme.typography.bodyMedium
    OutlinedTextField(
        state,
        modifier.fillMaxWidth(),
        textStyle = style,
        label = label?.let { { Text(it) } },
        placeholder = hint?.let { { Text(it, style = style) } },
        supportingText = (error ?: helper)?.let { { Text(it) } },
        isError = error != null,
        inputTransformation = input,
        keyboardOptions = keyboard,
        lineLimits = lineLimits,
        shape = MaterialTheme.shapes.small,
    )
}

/** A field of a form that only shows [text]. */
@Composable
fun ReadOnlyField(text: String, label: String, modifier: Modifier = Modifier) = OutlinedTextField(
    text,
    {},
    modifier.fillMaxWidth(),
    readOnly = true,
    textStyle = MaterialTheme.typography.bodyMedium,
    label = { Text(label) },
    shape = MaterialTheme.shapes.small,
)

/** A password field with an eye to show it. */
@Composable
fun PasswordFormField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String? = null,
    hint: String? = null,
    error: String? = null,
) {
    val style = MaterialTheme.typography.bodyMedium
    var isShown by rememberSaveable { mutableStateOf(false) }
    OutlinedSecureTextField(
        state,
        modifier.fillMaxWidth(),
        textStyle = style,
        label = label?.let { { Text(it) } },
        placeholder = hint?.let { { Text(it, style = style) } },
        trailingIcon = {
            IconButton({ isShown = !isShown }) {
                Icon(
                    painterResource(if (isShown) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    stringResource(R.string.auth_show_password),
                )
            }
        },
        supportingText = error?.let { { Text(it) } },
        isError = error != null,
        textObfuscationMode = if (isShown) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        shape = MaterialTheme.shapes.small,
    )
}

@Preview(showBackground = true)
@Composable
private fun FormFieldPreview() = LaukpaukTheme {
    Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
        FormField(rememberTextFieldState("50000"), label = "Jumlah (Rp)", helper = "Minimal Rp. 50.000")
        FormField(rememberTextFieldState(), label = "Nama bank", error = "Wajib diisi")
        PasswordFormField(rememberTextFieldState(), hint = "Password Anda")
    }
}
