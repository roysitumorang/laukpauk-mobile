package id.laukpauk.ui.common

import android.view.View
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import id.laukpauk.ui.theme.LaukpaukTheme

/**
 * The view of a Fragment whose screen is in Compose; return it from `onCreateView`. The Fragment stays as the
 * screen's place in `nav_graph.xml` until every screen is in Compose.
 */
fun Fragment.composeScreen(content: @Composable () -> Unit): View = ComposeView(requireContext()).apply {
    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    setContent {
        LaukpaukTheme {
            Surface(color = MaterialTheme.colorScheme.background, content = content)
        }
    }
}
