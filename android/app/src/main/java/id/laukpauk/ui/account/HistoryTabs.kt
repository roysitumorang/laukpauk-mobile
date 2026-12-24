package id.laukpauk.ui.account

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.OnScrolledToEnd
import id.laukpauk.ui.common.PagedReloader
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.RefreshableEmptyState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A history in tabs, a page at a time: [fetch] gets a tab's page at `next`, null for the first. */
class History<T>(
    scope: CoroutineScope,
    tab: Int = 0,
    private val fetch: suspend (tab: Int, next: String?) -> Resource<Paged<T>>,
) {
    private val _tab = MutableStateFlow(tab)
    val tab: StateFlow<Int> = _tab.asStateFlow()

    val rows = PagedReloader(scope) { next -> fetch(this.tab.value, next) }

    fun select(tab: Int) {
        if (tab != this.tab.value) {
            _tab.value = tab
            rows.load(keepsResult = false)
        }
    }

    /** The next page, when the buyer scrolls to the end of the list. */
    fun loadMore() = rows.loadMore()
}

/** The white card of the history screens. */
@Composable
internal fun AccountCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Card(
    modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(5.dp),
    content = content,
)

/** The tabs above the rows of the chosen one. */
@Composable
internal fun <T> HistoryTabs(
    @StringRes labels: List<Int>,
    tab: Int,
    state: LoadState<List<T>>,
    @StringRes empty: Int,
    onSelect: (Int) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    row: @Composable (index: Int, item: T) -> Unit,
) {
    SecondaryScrollableTabRow(tab, containerColor = MaterialTheme.colorScheme.surface, edgePadding = 0.dp) {
        labels.forEachIndexed { index, label ->
            Tab(
                index == tab,
                { onSelect(index) },
                text = { Text(stringResource(label), style = MaterialTheme.typography.labelLarge) },
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    RefreshBox(state.isLoading, state.isRefreshing, onRefresh) {
        val items = state.data.orEmpty()
        if (items.isNotEmpty()) {
            key(tab) {
                val list = rememberLazyListState()
                OnScrolledToEnd(list, onLoadMore)
                LazyColumn(Modifier.fillMaxSize(), list, PaddingValues(vertical = 15.dp)) {
                    itemsIndexed(items) { index, item -> row(index, item) }
                }
            }
        } else if (state.result != null) {
            RefreshableEmptyState(stringResource(empty))
        }
    }
}
