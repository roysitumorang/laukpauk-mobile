package id.laukpauk.ui.auth

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.rememberPhoneNumberHint
import id.laukpauk.ui.theme.LaukpaukColors

/** An auth screen: the logo above [content], in the middle of the screen, scrolling when it doesn't fit. */
@Composable
internal fun AuthPage(
    background: Color = MaterialTheme.colorScheme.background,
    logoGap: Dp = 30.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(background).verticalScroll(rememberScrollState())
            .padding(horizontal = 37.5.dp, vertical = 15.dp),
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        AssetImage(
            "laukpauk.png", null, Modifier.padding(horizontal = 12.5.dp).padding(bottom = logoGap).fillMaxWidth(),
            ContentScale.FillWidth,
        )
        content()
    }
}

@Composable
internal fun AuthTitle(@StringRes title: Int, @StringRes note: Int? = null) {
    Text(stringResource(title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    if (note != null) {
        Text(
            stringResource(note),
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/** The light green pill of a field; [trailing] is at its end. */
@Composable
private fun Pill(
    text: TextFieldState,
    @StringRes hint: Int,
    field: @Composable () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().background(LaukpaukColors.Brand.copy(alpha = 1f / 3), CircleShape)
            .padding(horizontal = 30.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            if (text.text.isEmpty()) {
                Text(stringResource(hint), style = MaterialTheme.typography.bodyMedium, softWrap = false, maxLines = 1)
            }
            field()
        }
        trailing()
    }
}

@Composable
internal fun AuthField(
    state: TextFieldState,
    @StringRes hint: Int,
    modifier: Modifier = Modifier,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    autofill: ContentType? = null,
) {
    BasicTextField(
        state,
        modifier.semantics { autofill?.let { contentType = it } },
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        keyboardOptions = keyboard,
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorator = { Pill(state, hint, it) },
    )
}

/** A phone number, which the phone offers to fill in when the field is tapped. */
@Composable
internal fun PhoneField(state: TextFieldState, modifier: Modifier = Modifier) {
    val offerNumber = rememberPhoneNumberHint(state)
    AuthField(
        state,
        R.string.auth_hint_phone_number,
        modifier.onFocusChanged { if (it.isFocused) offerNumber() },
        KeyboardOptions(keyboardType = KeyboardType.Number),
        ContentType.PhoneNumber,
    )
}

/** A password with an eye to show it. */
@Composable
internal fun PasswordField(
    state: TextFieldState,
    @StringRes hint: Int,
    modifier: Modifier = Modifier,
    autofill: ContentType? = null,
) {
    var isShown by rememberSaveable { mutableStateOf(false) }
    BasicSecureTextField(
        state,
        modifier.semantics { autofill?.let { contentType = it } },
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        textObfuscationMode = if (isShown) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        decorator = { field ->
            Pill(state, hint, field) {
                Icon(
                    painterResource(if (isShown) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    stringResource(R.string.auth_show_password),
                    Modifier.clickable(role = Role.Button) { isShown = !isShown }.size(24.dp).padding(2.dp),
                )
            }
        },
    )
}

/** A green pill whose text gives way to a spinner while [isBusy]. */
@Composable
internal fun BusyButton(@StringRes text: Int, isBusy: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier, Alignment.Center) {
        PrimaryButton(
            stringResource(text), onClick, Modifier.alpha(if (isBusy) 0f else 1f), enabled = !isBusy, shape = CircleShape,
        )
        if (isBusy) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
    }
}

@Composable
internal fun AuthLink(@StringRes text: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        stringResource(text),
        modifier.clickable(role = Role.Button, onClick = onClick),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
    )
}

/** "[prompt] disini" and a link below it. */
@Composable
internal fun AuthLinks(@StringRes prompt: Int, onHere: () -> Unit, @StringRes other: Int, onOther: () -> Unit) {
    Row(Modifier.padding(top = 25.dp, bottom = 10.dp), Arrangement.spacedBy(4.dp)) {
        Text(stringResource(prompt), style = MaterialTheme.typography.bodyMedium)
        AuthLink(R.string.auth_here, onHere)
    }
    AuthLink(other, onOther)
}
