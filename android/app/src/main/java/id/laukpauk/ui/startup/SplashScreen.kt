package id.laukpauk.ui.startup

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.data.repository.StartupRepository
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.theme.LaukpaukTheme
import kotlinx.coroutines.flow.filterNotNull

/** The launcher screen. */
@Composable
fun ScreenHost.SplashRoute(screen: Screen.Splash) {
    val viewModel = viewModel { SplashViewModel(container.startupRepository, container.cartRepository, screen.forgetsSession) }
    SplashScreen()
    OnEach(remember(viewModel) { viewModel.destination.filterNotNull() }) { destination ->
        replaceWith(
            when (destination) {
                StartupRepository.GO_INTRO -> Screen.Intro
                StartupRepository.GO_REGISTRATION_OTP -> Screen.ConfirmPhone
                else -> Screen.Home
            },
        )
    }
}

/** The logo large in the middle of a white page, the tagline near the bottom. */
@Composable
private fun SplashScreen() = Box(Modifier.fillMaxSize()) {
    AssetImage("laukpauk-icon.png", null, Modifier.align(Alignment.Center).width(160.dp), ContentScale.FillWidth)
    Text(
        stringResource(R.string.startup_tagline),
        Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun SplashScreenPreview() = LaukpaukTheme { SplashScreen() }
