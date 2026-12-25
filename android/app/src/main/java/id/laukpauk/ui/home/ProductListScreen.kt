package id.laukpauk.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.ui.common.EmptyState
import id.laukpauk.ui.common.cardRows
import id.laukpauk.ui.theme.LaukpaukTheme

/** The [products] whose name contains [query], two beside each other; the [header] has the search field. */
@Composable
fun ProductListScreen(
    title: String,
    products: List<HomeProduct>,
    query: String,
    prices: PriceSource,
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
        val found = products.filter { it.name.orEmpty().contains(query, ignoreCase = true) }
        if (found.isEmpty()) {
            EmptyState(stringResource(R.string.home_list_empty), Modifier.padding(horizontal = 32.dp))
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 15.dp)) {
                cardRows(found, columns = 2) { product, modifier -> ProductTile(product, prices, { onOpen(product) }, modifier) }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun ProductListScreenPreview() = LaukpaukTheme {
    ProductListScreen("Ayam", listOf(previewHomeProduct(), previewHomeProduct("Bebek")), "", PreviewPrices, {}) {}
}
