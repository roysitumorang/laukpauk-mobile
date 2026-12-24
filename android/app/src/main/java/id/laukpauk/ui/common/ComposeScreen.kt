package id.laukpauk.ui.common

import android.view.View
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.bottomsheet.BottomSheetDialog
import id.laukpauk.ui.theme.LaukpaukTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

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

/** Runs [action] for each value (e.g. a ViewModel's one-time event) while the screen is visible. */
fun <T> Flow<T>.collectWhileStarted(owner: LifecycleOwner, action: (T) -> Unit) {
    owner.lifecycleScope.launch { owner.repeatOnLifecycle(Lifecycle.State.STARTED) { collect { action(it) } } }
}

/** Shows a bottom sheet over this screen; [content] gets the function that closes it. */
fun Fragment.showSheet(content: @Composable (dismiss: () -> Unit) -> Unit) {
    val sheet = BottomSheetDialog(requireContext())
    sheet.setContentView(
        ComposeView(requireContext()).apply { setContent { LaukpaukTheme { Surface { content(sheet::dismiss) } } } },
    )
    sheet.show()
}
