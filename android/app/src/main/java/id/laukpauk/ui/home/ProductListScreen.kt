package id.laukpauk.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.data.model.home.LowestPrice
import id.laukpauk.ui.common.EmptyState
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.SmallButton
import id.laukpauk.ui.common.cardRows
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency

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
                cardRows(found, columns = 2) { product, modifier -> ProductCard(product, prices, { onOpen(product) }, modifier) }
            }
        }
    }
}

@Composable
private fun ProductCard(product: HomeProduct, prices: PriceSource, onOpen: () -> Unit, modifier: Modifier) {
    val price = rememberLowestPrice(product.id, prices)
    Card(
        onOpen,
        modifier.padding(start = 2.5.dp, end = 2.5.dp, bottom = 10.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface),
        elevation = CardDefaults.cardElevation(1.dp),
    ) {
        NetworkImage(
            Images.product(product.photo), null, Modifier.fillMaxWidth().aspectRatio(1.2f).padding(bottom = 15.dp), small = true,
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(start = 15.dp, end = 15.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                product.name.orEmpty(), Modifier.padding(bottom = 7.5.dp),
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            )
            val lowest = price?.data
            when {
                price == null -> CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp)
                lowest == null -> Text(
                    stringResource(R.string.home_product_without_price),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                else -> {
                    Price(lowest)
                    Spacer(Modifier.weight(1f))
                    SmallButton(stringResource(R.string.home_buy), onOpen, Modifier.padding(10.dp).fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Price(price: LowestPrice) {
    val percent = price.discountPercentage()
    if (percent > 0) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                Currency.formatRupiah(price.price, 0),
                style = MaterialTheme.typography.labelSmall,
                textDecoration = TextDecoration.LineThrough,
            )
            Box(Modifier.background(colorResource(R.color.home_amber), CircleShape).padding(horizontal = 10.dp, vertical = 2.5.dp)) {
                Text(
                    stringResource(R.string.home_discount_chip, Currency.formatUnit(percent.toLong(), "%")),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                )
            }
        }
    }
    Text(
        stringResource(R.string.product_price_from, Currency.formatRupiah(price.netPrice, 0)),
        Modifier.padding(top = 5.dp),
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun ProductListScreenPreview() = LaukpaukTheme {
    ProductListScreen("Ayam", listOf(previewHomeProduct(), previewHomeProduct("Bebek")), "", PreviewPrices, {}) {}
}
