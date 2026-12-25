package id.laukpauk.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.ui.theme.LaukpaukTheme

/** A block's title with an optional link at the end ("Lihat semua"). */
@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, link: String? = null, onLink: () -> Unit = {}) {
    Row(modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        if (link != null) {
            Text(
                link,
                Modifier.clickable(role = Role.Button, onClick = onLink),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Product tiles beside each other. */
@Composable
fun ProductRow(products: List<HomeProduct>, prices: PriceSource, onOpen: (HomeProduct) -> Unit) {
    LazyRow(Modifier.fillMaxWidth().height(245.dp)) {
        items(products) { ProductTile(it, prices, { onOpen(it) }, Modifier.width(131.dp)) }
    }
}

/** The "Produk" block: the first products and "Lihat semua". [products] is null until they are loaded. */
@Composable
fun ProductSection(
    products: List<HomeProduct>?,
    prices: PriceSource,
    onOpen: (HomeProduct) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 14.dp)) {
        SectionTitle(
            stringResource(R.string.home_product_title), link = stringResource(R.string.home_view_all_small),
            onLink = onViewAll,
        )
        when {
            products == null -> Column(
                Modifier.fillMaxWidth().padding(vertical = 25.dp),
                Arrangement.spacedBy(10.dp),
                Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(Modifier.size(30.dp), strokeWidth = 3.dp)
                Text(stringResource(R.string.home_product_searching), style = MaterialTheme.typography.bodySmall)
            }
            products.isEmpty() -> EmptyBlock(stringResource(R.string.home_product_empty))
            else -> ProductRow(products, prices, onOpen)
        }
    }
}

/** A block with nothing in it: a picture and, unless it is empty, a [message]. */
@Composable
fun EmptyBlock(message: String = "") {
    Column(Modifier.fillMaxWidth().padding(15.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painterResource(R.drawable.empty), null, Modifier.width(94.dp), contentScale = ContentScale.FillWidth,
        )
        if (message.isNotEmpty()) {
            Text(
                message,
                Modifier.padding(top = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProductSectionPreview() = LaukpaukTheme {
    ProductSection(listOf(previewHomeProduct(), previewHomeProduct("Bebek")), PreviewPrices, {}, {})
}
