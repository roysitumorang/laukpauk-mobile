package id.laukpauk.ui.promo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.promotion.BuyerPromotion
import id.laukpauk.data.model.promotion.BuyerPromotionItem
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.RefreshableEmptyState
import id.laukpauk.ui.common.WeightNotice
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency
import java.util.Locale

/** The promotion's item [itemId], or its first one when it has no such item. */
@Composable
fun DetailPromoItemScreen(
    state: LoadState<BuyerPromotion>,
    itemId: String?,
    onBuy: (BuyerPromotionItem) -> Unit,
    onRefresh: () -> Unit,
    header: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        header()
        RefreshBox(state.isLoading, state.isRefreshing, onRefresh, Modifier.weight(1f)) {
            val promotion = state.data
            val items = promotion?.items.orEmpty().filterNotNull()
            val item = items.firstOrNull { itemId != null && it.id == itemId } ?: items.firstOrNull()
            if (promotion != null && item != null) {
                Content(promotion, item, onBuy = { onBuy(item) })
            } else if (state.result != null) {
                RefreshableEmptyState(stringResource(R.string.promo_detail_not_found))
            }
        }
    }
}

@Composable
private fun Content(promotion: BuyerPromotion, item: BuyerPromotionItem, onBuy: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.verticalScroll(rememberScrollState())) {
        NetworkImage(item.productPhoto, null, Modifier.fillMaxWidth().height(225.dp))
        Column(Modifier.padding(horizontal = 17.5.dp, vertical = 20.dp)) {
            Row {
                Column(Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        item.productName.orEmpty().uppercase(Locale.ROOT),
                        style = MaterialTheme.typography.bodyLarge,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        item.productCategoryName.orEmpty().uppercase(Locale.ROOT),
                        Modifier.padding(top = 5.dp, bottom = 15.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = muted,
                    )
                }
                PrimaryButton(stringResource(R.string.promo_buy), onBuy, shape = CircleShape)
            }
            PromotionBox(promotion, item, Modifier.padding(top = 15.dp))
            WeightNotice(Modifier.padding(top = 15.dp))
            Note(R.string.promo_product_description, "", Modifier.padding(top = 15.dp)) // the promotion doesn't send it
            Note(R.string.promo_promo_note, item.description.orEmpty(), Modifier.padding(top = 10.dp))
        }
    }
}

/** The promotion and its price: amber, or red once the buyer has used it (the next order is at the normal price). */
@Composable
private fun PromotionBox(promotion: BuyerPromotion, item: BuyerPromotionItem, modifier: Modifier = Modifier) {
    val small = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
    Column(
        modifier
            .fillMaxWidth()
            .background(
                colorResource(if (item.isBought) R.color.promo_bg_inactive else R.color.promo_bg_active),
                MaterialTheme.shapes.medium,
            )
            .padding(horizontal = 15.dp, vertical = 10.dp),
    ) {
        Row {
            Text(
                promotion.name.orEmpty(),
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
            )
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(Currency.formatRupiah(item.promoPrice, 0), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.promo_special, item.stockUnit.orEmpty()) + " · " + limitText(item),
                    Modifier.padding(top = 3.5.dp),
                    style = small,
                    textAlign = TextAlign.End,
                )
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 10.dp), 0.5.dp, Color.Black)
        Text(stringResource(R.string.promo_promo_info), style = MaterialTheme.typography.titleSmall)
        Text(promotion.description.orEmpty(), Modifier.padding(top = 5.dp), style = small)
    }
}

/** A label above a text, or above an italic "Tidak ada deskripsi produk". */
@Composable
private fun Note(label: Int, text: String, modifier: Modifier = Modifier) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        stringResource(label), modifier,
        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = muted,
    )
    Text(
        text.ifEmpty { stringResource(R.string.promo_no_description) },
        Modifier.padding(top = 5.dp),
        style = MaterialTheme.typography.labelSmall,
        fontStyle = if (text.isEmpty()) FontStyle.Italic else FontStyle.Normal,
        color = muted,
    )
}

@Preview(showBackground = true, heightDp = 720)
@Composable
private fun DetailPromoItemScreenPreview() = LaukpaukTheme {
    val promotion = BuyerPromotion().apply {
        name = "Akhir Tahun"
        description = "Selama persediaan masih ada"
        items = listOf(previewPromotionItem())
    }
    DetailPromoItemScreen(LoadState(Resource.success(promotion), isLoading = false), null, {}, {}) {}
}
