package id.laukpauk.ui.common

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.filter

/** Calls [onEnd] each time the list is scrolled to its last row, to load the next page. */
@Composable
fun OnScrolledToEnd(state: LazyListState, onEnd: () -> Unit) {
    val currentOnEnd by rememberUpdatedState(onEnd)
    LaunchedEffect(state) {
        // a longer list that still ends on the screen is a new end
        snapshotFlow { state.layoutInfo.totalItemsCount.takeIf { !state.canScrollForward } ?: 0 }
            .filter { it > 0 }
            .collect { currentOnEnd() }
    }
}
