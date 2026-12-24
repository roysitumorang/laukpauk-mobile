package id.laukpauk.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.nav.goHome
import id.laukpauk.ui.theme.LaukpaukTheme

/** Shown when an action needs a confirmed phone number. */
@Composable
fun ScreenHost.OTPNotCompletedRoute() {
    PhoneNotConfirmedScreen(
        onConfirm = { replaceWith(Screen.ConfirmPhone) },
        onHome = { goHome() },
    )
}

@Composable
private fun PhoneNotConfirmedScreen(onConfirm: () -> Unit, onHome: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 37.5.dp), Arrangement.Center, Alignment.CenterHorizontally,
    ) {
        AssetImage("empty.png", null, Modifier.width(112.dp), ContentScale.FillWidth)
        Text(
            stringResource(R.string.auth_otp_not_verified), Modifier.padding(top = 19.dp, bottom = 10.dp),
            style = MaterialTheme.typography.bodyLarge, fontSize = 15.sp,
        )
        Text(
            stringResource(R.string.auth_otp_reenter),
            style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
        )
        PrimaryButton(
            stringResource(R.string.auth_otp_verification), onConfirm,
            Modifier.padding(top = 37.5.dp, bottom = 9.4.dp).fillMaxWidth(), shape = CircleShape,
        )
        SecondaryButton(stringResource(R.string.auth_home), onHome, Modifier.fillMaxWidth(), shape = CircleShape)
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun PhoneNotConfirmedScreenPreview() = LaukpaukTheme { PhoneNotConfirmedScreen({}, {}) }
