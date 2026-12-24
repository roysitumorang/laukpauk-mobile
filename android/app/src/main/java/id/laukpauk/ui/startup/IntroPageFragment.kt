package id.laukpauk.ui.startup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import id.laukpauk.R
import id.laukpauk.di.AppContainer
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.theme.LaukpaukColors
import id.laukpauk.ui.theme.LaukpaukTheme

private val PAGES = listOf("intro-2.jpg", "intro-3.jpg")

/** The first start's pictures. */
class IntroPageFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            IntroScreen {
                AppContainer.from(requireContext()).startupRepository.markAppStarted()
                findNavController().navigate(
                    R.id.splashScreenFragment, null, navOptions { popUpTo(R.id.introPageFragment) { inclusive = true } },
                )
            }
        }
}

/** Full-screen pictures to swipe with a dot for each; the last one has the button that starts the app. */
@Composable
private fun IntroScreen(onStart: () -> Unit) = Box(Modifier.fillMaxSize()) {
    val pager = rememberPagerState { PAGES.size }
    HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
        Box(Modifier.fillMaxSize()) {
            AssetImage(PAGES[page], null, Modifier.fillMaxSize(), ContentScale.FillBounds)
            if (page == PAGES.lastIndex) {
                PrimaryButton(
                    stringResource(R.string.startup_intro_start), onStart,
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp), shape = CircleShape,
                )
            }
        }
    }
    Row(
        Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp), Arrangement.spacedBy(5.dp),
        Alignment.CenterVertically,
    ) {
        PAGES.indices.forEach { Dot(it == pager.currentPage) }
    }
}

@Composable
private fun Dot(isActive: Boolean) {
    val size by animateDpAsState(if (isActive) 15.dp else 10.dp)
    val color by animateColorAsState(if (isActive) LaukpaukColors.Brand else MaterialTheme.colorScheme.surface)
    Box(Modifier.size(size).background(color, CircleShape))
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun IntroScreenPreview() = LaukpaukTheme { IntroScreen {} }
