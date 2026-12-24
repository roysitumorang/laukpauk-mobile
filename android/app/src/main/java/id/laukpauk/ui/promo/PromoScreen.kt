package id.laukpauk.ui.promo

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.promotion.BuyerPromotionItem
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.SearchField
import id.laukpauk.ui.common.SmallButton
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency
import java.util.Locale

/** The Promo tab: [header], a search field and the promotion items in a grid. */
@Composable
fun PromoScreen(
    state: PromoUiState,
    query: String,
    onSearch: (String) -> Unit,
    onOpen: (BuyerPromotionItem) -> Unit,
    onBuy: (BuyerPromotionItem) -> Unit,
    onRefresh: () -> Unit,
    header: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        header()
        SearchField(
            rememberTextFieldState(query),
            onSearch,
            Modifier.padding(start = 10.dp, top = 10.dp, end = 10.dp),
            hint = stringResource(R.string.promo_search_hint),
            onClear = { onSearch("") },
        )
        RefreshBox(state.load.isLoading, state.load.isRefreshing, onRefresh, Modifier.weight(1f)) {
            if (state.load.result != null && state.visible.isEmpty()) {
                LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        Box(Modifier.fillParentMaxSize().padding(horizontal = 75.dp), Alignment.Center) {
                            AssetImage("no-promo.png", null, Modifier.fillMaxWidth(), ContentScale.FillWidth)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    GridCells.Fixed(3),
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 10.dp, top = 10.dp, end = 10.dp),
                ) {
                    items(state.visible) { item -> PromoCard(item, { onOpen(item) }, { onBuy(item) }) }
                }
            }
        }
    }
}

/** A product at its promo price. The text below the picture scrolls when it is longer than the card. */
@Composable
private fun PromoCard(item: BuyerPromotionItem, onOpen: () -> Unit, onBuy: () -> Unit) {
    val small = MaterialTheme.typography.labelSmall
    Card(
        onOpen,
        Modifier.padding(start = 1.5.dp, end = 1.5.dp, bottom = 10.dp).aspectRatio(9f / 20),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface),
        elevation = CardDefaults.cardElevation(1.dp),
    ) {
        Box(Modifier.weight(1f)) {
            NetworkImage(
                item.productPhoto, null, Modifier.fillMaxSize().padding(bottom = 10.dp),
                small = true, contentScale = ContentScale.Fit,
            )
            val saving = item.savingPercent()
            if (saving >= 0.1) {
                Badge(
                    stringResource(R.string.promo_saving, String.format(Locale.US, "%.1f", saving)),
                    Modifier.align(Alignment.TopEnd).padding(top = 5.dp, end = 5.dp),
                )
            }
            Badge(limitText(item), Modifier.align(Alignment.BottomStart).padding(start = 5.dp, bottom = 20.dp))
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(bottom = 10.dp).verticalScroll(rememberScrollState())
                .padding(horizontal = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                item.productName.orEmpty() + item.stockUnit?.let { " · $it" }.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            if (!item.description.isNullOrEmpty()) {
                Text(
                    item.description.orEmpty(),
                    Modifier.padding(start = 5.dp, top = 5.dp, end = 5.dp).horizontalScroll(rememberScrollState()),
                    style = small,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
            Text(
                Currency.formatRupiah(item.promoPrice, 0),
                Modifier.padding(top = 7.5.dp),
                style = small,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                Currency.formatRupiah(item.sellingPrice, 0),
                Modifier.padding(top = 3.5.dp, bottom = 3.5.dp),
                style = small,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.LineThrough,
            )
            SmallButton(
                stringResource(R.string.promo_buy), onBuy,
                Modifier.padding(start = 10.dp, top = 5.dp, end = 10.dp).fillMaxWidth(),
            )
        }
    }
}

/** How many a buyer may order at the promo price; bought once already, the next order is at the normal price. */
@Composable
internal fun limitText(item: BuyerPromotionItem): String =
    if (item.isBought) {
        stringResource(R.string.promo_bought)
    } else {
        stringResource(R.string.promo_max, item.maxQuantityPerBuyer.toString())
    }

@Composable
private fun Badge(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.background(colorResource(R.color.text_warning), CircleShape).padding(horizontal = 7.5.dp, vertical = 2.5.dp),
        style = MaterialTheme.typography.labelSmall,
        fontSize = 8.sp,
        lineHeight = 12.sp,
    )
}

internal fun previewPromotionItem() = BuyerPromotionItem().apply {
    id = "i1"
    productName = "Ayam Kampung"
    productCategoryName = "Unggas"
    stockUnit = "ekor"
    sellingPrice = 80000
    promoPrice = 60000
    maxQuantityPerBuyer = 2
    description = "Dipotong pagi ini"
}

@Preview(showBackground = true, heightDp = 480)
@Composable
private fun PromoScreenPreview() = LaukpaukTheme {
    val items = List(4) { previewPromotionItem() }
    PromoScreen(PromoUiState(LoadState(Resource.success(items), isLoading = false), items), "", {}, {}, {}, {}) {}
}
