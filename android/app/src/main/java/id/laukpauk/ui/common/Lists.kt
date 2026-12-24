package id.laukpauk.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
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

/** The same for a grid. */
@Composable
fun OnScrolledToEnd(state: LazyGridState, onEnd: () -> Unit) {
    val currentOnEnd by rememberUpdatedState(onEnd)
    LaunchedEffect(state) {
        snapshotFlow { state.layoutInfo.totalItemsCount.takeIf { !state.canScrollForward } ?: 0 }
            .filter { it > 0 }
            .collect { currentOnEnd() }
    }
}

/** Pull-to-refresh around [content] (which must scroll, to be pulled), and the spinner in the middle of other loads. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefreshBox(
    isLoading: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    PullToRefreshBox(isRefreshing, onRefresh, modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) { content() }
        if (isLoading && !isRefreshing) {
            Loading()
        }
    }
}

/** [EmptyState] that can be pulled down to load again. */
@Composable
fun RefreshableEmptyState(message: String) {
    LazyColumn(Modifier.fillMaxSize()) {
        item { EmptyState(message, Modifier.fillParentMaxSize()) }
    }
}
