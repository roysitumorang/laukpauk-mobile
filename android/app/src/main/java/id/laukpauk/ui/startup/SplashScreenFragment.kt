package id.laukpauk.ui.startup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import id.laukpauk.R
import id.laukpauk.data.repository.StartupRepository
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.theme.LaukpaukTheme
import kotlinx.coroutines.flow.filterNotNull

/** The launcher screen. Argument: `removeTransactionSession` (forgets the voucher and the delivery selection). */
class SplashScreenFragment : Fragment() {

    private val viewModel: SplashViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        val removesSession = requireArguments().getBoolean("removeTransactionSession", false)
        ViewModelFactory.of { SplashViewModel(c.startupRepository, c.cartRepository, removesSession) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen { SplashScreen() }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.destination.filterNotNull().collectWhileStarted(viewLifecycleOwner) { destination ->
            val next = when (destination) {
                StartupRepository.GO_INTRO -> R.id.introPageFragment
                StartupRepository.GO_REGISTRATION_OTP -> R.id.registrationOtpFragment
                else -> R.id.homePageFragment
            }
            findNavController().navigate(next, null, navOptions { popUpTo(R.id.splashScreenFragment) { inclusive = true } })
        }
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
