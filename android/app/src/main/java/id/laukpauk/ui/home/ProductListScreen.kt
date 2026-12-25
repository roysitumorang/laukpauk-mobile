package id.laukpauk.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.ui.common.EmptyState
import id.laukpauk.ui.common.Loading
import id.laukpauk.ui.common.cardRows
import id.laukpauk.ui.product.ProductSort
import id.laukpauk.ui.product.SortChips
import id.laukpauk.ui.theme.LaukpaukTheme

/**
 * The products whose name was searched for, two beside each other; the [header] has the search field. [onSort]: null
 * when they can't be sorted.
 */
@Composable
fun ProductListScreen(
    title: String,
    state: ProductListUiState,
    prices: PriceSource,
    onSort: ((ProductSort) -> Unit)?,
    onOpen: (HomeProduct) -> Unit,
    header: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        header()
        Text(
            title,
            Modifier.padding(start = 15.dp, top = 15.dp, end = 15.dp, bottom = 10.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        if (onSort != null) {
            Box(Modifier.padding(horizontal = 16.dp)) { SortChips(state.sort, onSort) }
        }
        val found = state.products.filter { it.name.orEmpty().contains(state.query, ignoreCase = true) }
        if (found.isEmpty()) {
            EmptyState(stringResource(R.string.home_list_empty), Modifier.padding(horizontal = 32.dp))
        } else {
            // another order starts at the top
            val list = rememberSaveable(state.shownSort, saver = LazyListState.Saver) { LazyListState() }
            Box(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize(), list, PaddingValues(horizontal = 15.dp)) {
                    cardRows(found, columns = 2) { product, modifier -> ProductTile(product, prices, { onOpen(product) }, modifier) }
                }
                if (state.isLoading) {
                    Loading()
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun ProductListScreenPreview() = LaukpaukTheme {
    ProductListScreen("Ayam", ProductListUiState(listOf(previewHomeProduct(), previewHomeProduct("Bebek"))), PreviewPrices, {}, {}) {}
}
