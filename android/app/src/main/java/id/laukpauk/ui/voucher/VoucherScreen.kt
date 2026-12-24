package id.laukpauk.ui.voucher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.voucher.Voucher
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.RefreshableEmptyState
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency

/** The buyer's vouchers as ticket-like cards. */
@Composable
fun VoucherScreen(
    title: String,
    state: LoadState<List<Voucher>>,
    onOpen: (Voucher) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(colorResource(R.color.alice_blue))) {
        TopBar(title, onBack)
        RefreshBox(state.isLoading, state.isRefreshing, onRefresh, Modifier.weight(1f)) {
            val vouchers = state.data.orEmpty()
            if (state.result != null && vouchers.isEmpty()) {
                RefreshableEmptyState(stringResource(R.string.voucher_empty))
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(5.dp)) {
                    items(vouchers) { Ticket(it, onOpen = { onOpen(it) }) }
                }
            }
        }
    }
}

/** The voucher's picture (a fifth of the screen's height), until when and from which amount; a notch on both sides. */
@Composable
private fun Ticket(voucher: Voucher, onOpen: () -> Unit) {
    val photoHeight = with(LocalDensity.current) { (LocalWindowInfo.current.containerSize.height * 0.2f).toDp() }
    val background = colorResource(R.color.alice_blue)
    Box(
        Modifier.padding(bottom = 5.dp).drawWithContent {
            drawContent()
            val radius = 15.dp.toPx()
            val y = photoHeight.toPx() / 2 + radius
            drawCircle(background, radius, Offset(0f, y))
            drawCircle(background, radius, Offset(size.width, y))
        },
    ) {
        Card(
            Modifier.padding(4.dp),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(1.dp),
        ) {
            NetworkImage(
                Images.voucher(voucher.photo),
                voucher.name,
                Modifier.fillMaxWidth().height(photoHeight).clickable(onClick = onOpen),
                small = true,
            )
            Row(
                Modifier.padding(horizontal = 10.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val minimum = stringResource(
                    R.string.voucher_min_purchase_short, Currency.formatRupiah(voucher.minimumShopping, 0),
                )
                val excluded = voucher.excludedProductsCount
                Text(
                    stringResource(R.string.voucher_valid_until, voucher.validUntil()),
                    Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    if (excluded > 0) {
                        minimum + " · " + stringResource(R.string.voucher_excluded_count, excluded)
                    } else {
                        minimum
                    },
                    Modifier.weight(1f).padding(start = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

internal fun previewVoucher() = Voucher().apply {
    id = "v1"
    name = "Ongkir Hemat"
    code = "hemat"
    value = 10000
    minimumShopping = 50000
    quotaPerBuyer = 2
    description = "Syarat dan ketentuan berlaku"
    effectiveStartDate = "2026-12-01T00:00:00+07:00"
    effectiveEndDate = "2026-12-31T00:00:00+07:00"
}

@Preview(showBackground = true, heightDp = 480)
@Composable
private fun VoucherScreenPreview() = LaukpaukTheme {
    VoucherScreen("Voucher Saya", LoadState(Resource.success(listOf(previewVoucher())), isLoading = false), {}, {}, {})
}
