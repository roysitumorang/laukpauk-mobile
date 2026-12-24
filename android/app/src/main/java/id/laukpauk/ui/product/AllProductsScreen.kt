package id.laukpauk.ui.product

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.model.product.BuyerProduct
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.ChoiceChip
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.OnScrolledToEnd
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.SearchField
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.theme.LaukpaukColors
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency

/** Every product: [header], a title, search, the order, and an endless grid; all but the header scroll away. */
@Composable
fun AllProductsScreen(
    state: AllProductsUiState,
    onSearch: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSort: (ProductSort) -> Unit,
    onOpen: (BuyerProduct) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    header: @Composable () -> Unit,
) {
    val search = rememberTextFieldState()
    val focus = LocalFocusManager.current
    Column(Modifier.fillMaxSize().background(LaukpaukColors.Background)) {
        header()
        RefreshBox(isLoading = false, state.isRefreshing, onRefresh, Modifier.weight(1f)) {
            val grid = rememberLazyGridState()
            OnScrolledToEnd(grid, onLoadMore)
            LazyVerticalGrid(
                GridCells.Fixed(3), Modifier.fillMaxSize(), grid, PaddingValues(horizontal = 9.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Text(
                            stringResource(R.string.product_list_title),
                            Modifier.padding(start = 3.dp, top = 12.dp, end = 3.dp, bottom = 4.dp),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        SearchField(
                            search,
                            {
                                focus.clearFocus()
                                onSearch(it)
                            },
                            Modifier.padding(start = 1.dp, top = 5.dp, end = 1.dp, bottom = 10.dp),
                            hint = stringResource(R.string.product_list_search_product_here),
                            onClear = onClearSearch,
                        )
                        SortChips(state.sort, onSort)
                    }
                }
                items(state.products) { ProductCard(it, { onOpen(it) }) }
                if (state.products.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { NoProducts(state) }
                }
            }
            if (state.isLoadingMore) {
                LoadingMore()
            }
        }
    }
}

@Composable
private fun SortChips(selected: ProductSort, onSort: (ProductSort) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 1.dp, bottom = 6.dp), Arrangement.spacedBy(8.dp)) {
        ProductSort.entries.forEach { ChoiceChip(stringResource(it.label), it == selected, { onSort(it) }) }
    }
}

/** A product: photo, name, lowest price, how often it was ordered lately, and "Beli" or why it can't be bought. */
@Composable
private fun ProductCard(product: BuyerProduct, onOpen: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val small = MaterialTheme.typography.labelSmall
    Card(
        onOpen,
        Modifier.aspectRatio(0.45f).padding(horizontal = 2.5.dp, vertical = 5.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface),
    ) {
        NetworkImage(
            Images.product(product.photo), null, Modifier.weight(1f).fillMaxWidth().background(LaukpaukColors.BrandTint),
            small = true, contentScale = ContentScale.FillBounds,
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 10.dp, top = 8.dp, end = 10.dp, bottom = 10.dp),
        ) {
            Text(product.name.orEmpty(), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!product.description.isNullOrEmpty()) {
                Text(
                    product.description.orEmpty(), Modifier.padding(top = 2.dp),
                    style = small, fontSize = 10.sp, color = muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            val hasPrice = product.lowestSellingPrice > 0
            if (hasPrice) {
                Text(
                    stringResource(R.string.product_price_from, Currency.formatRupiah(product.lowestSellingPrice, 0)),
                    Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (product.orders30Days > 0) {
                Text(
                    stringResource(R.string.product_sold_recently, Currency.formatUnit(product.orders30Days)),
                    Modifier.padding(top = 2.dp), style = small, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            when {
                !product.readyStock -> OutOfStock()
                // the unit is chosen on the detail, which also adds it to the cart
                hasPrice -> SecondaryButton(
                    stringResource(R.string.product_buy), onOpen, Modifier.padding(top = 8.dp).fillMaxWidth(),
                    shape = MaterialTheme.shapes.small, isSmall = true,
                )
                else -> Text(
                    stringResource(R.string.product_list_no_price), Modifier.padding(top = 4.dp),
                    style = small, fontSize = 10.sp, color = muted,
                )
            }
        }
    }
}

@Composable
private fun OutOfStock() {
    val shape = MaterialTheme.shapes.small
    Box(
        Modifier.padding(top = 8.dp).fillMaxWidth()
            .background(LaukpaukColors.Background, shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(vertical = 8.dp),
        Alignment.Center,
    ) {
        Text(
            stringResource(R.string.product_list_out_of_stock),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun NoProducts(state: AllProductsUiState) {
    Column(
        Modifier.fillMaxWidth().height(400.dp).padding(horizontal = 37.dp),
        Arrangement.spacedBy(15.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally,
    ) {
        if (state.isLoaded) {
            AssetImage("empty.png", null, Modifier.width(131.dp), ContentScale.FillWidth)
        } else {
            CircularProgressIndicator(Modifier.size(25.dp), strokeWidth = 3.dp)
        }
        Text(
            stringResource(
                when {
                    !state.isLoaded -> R.string.product_list_please_wait_mak
                    state.isSearch -> R.string.product_product_list_not_found
                    else -> R.string.product_list_no_product_yet
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
}

/** Covers the grid while its next page loads. */
@Composable
private fun LoadingMore() {
    Column(
        Modifier.fillMaxSize().background(colorResource(R.color.product_overlay))
            .clickable(interactionSource = null, indication = null) {},
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        AssetImage("loading.png", null, Modifier.width(131.dp), ContentScale.FillWidth)
        Text(
            stringResource(R.string.product_list_processing), Modifier.padding(top = 10.dp),
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(R.string.product_list_please_wait), Modifier.padding(top = 5.dp, bottom = 15.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CircularProgressIndicator(Modifier.size(19.dp), strokeWidth = 2.dp)
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun AllProductsScreenPreview() = LaukpaukTheme {
    val soldOut = previewProduct().apply { readyStock = false }
    AllProductsScreen(
        AllProductsUiState(listOf(previewProduct(), soldOut), isLoaded = true), {}, {}, {}, {}, {}, {},
    ) {}
}
