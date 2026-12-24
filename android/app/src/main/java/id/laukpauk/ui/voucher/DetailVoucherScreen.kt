package id.laukpauk.ui.voucher

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.voucher.Voucher
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.RefreshableEmptyState
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency
import java.util.Locale

/** One voucher: picture, name, what it reduces, its value and conditions, and the button to use it or stop using it. */
@Composable
fun DetailVoucherScreen(
    state: LoadState<Voucher>,
    isUsed: Boolean,
    onToggle: (Voucher) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.voucher_detail_title), onBack)
        RefreshBox(state.isLoading, state.isRefreshing, onRefresh, Modifier.weight(1f)) {
            val voucher = state.data
            if (voucher != null) {
                Content(voucher, isUsed, onToggle)
            } else if (state.result != null) {
                RefreshableEmptyState(stringResource(R.string.voucher_not_found))
            }
        }
    }
}

@Composable
private fun Content(voucher: Voucher, isUsed: Boolean, onToggle: (Voucher) -> Unit) {
    val type = MaterialTheme.typography
    val green = MaterialTheme.colorScheme.primary
    Column(Modifier.verticalScroll(rememberScrollState())) {
        NetworkImage(
            Images.voucher(voucher.photo), null, Modifier.fillMaxWidth().height(225.dp),
            contentScale = ContentScale.FillBounds,
        )
        Column(Modifier.padding(15.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(voucher.name.orEmpty(), style = type.bodyLarge, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = green)
                    Text(
                        stringResource(voucher.typeLabel()).uppercase(Locale.ROOT),
                        Modifier.padding(top = 5.dp),
                        style = type.bodyMedium,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(
                            if (voucher.isDeliveryCost) R.string.voucher_shipping_type else R.string.voucher_shopping_type,
                        ),
                        style = type.bodySmall,
                    )
                }
                Text(
                    Currency.formatRupiah(voucher.value, 0),
                    Modifier.padding(start = 10.dp),
                    style = type.bodyLarge,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = green,
                )
            }
            HorizontalDivider(Modifier.padding(top = 15.dp, bottom = 5.dp), 0.5.dp, colorResource(R.color.nearly_black))
            Detail(R.string.voucher_label_code, voucher.code.orEmpty().uppercase(Locale.ROOT))
            Detail(R.string.voucher_label_min, Currency.formatRupiah(voucher.minimumShopping, 0))
            Detail(
                R.string.voucher_label_max_usage,
                stringResource(R.string.voucher_times_used, Currency.formatUnit(voucher.quotaPerBuyer)),
            )
            Detail(
                R.string.voucher_label_valid,
                with(voucher) {
                    stringResource(
                        R.string.voucher_valid_range_time, validFrom(), validUntil(), timeFrom(), timeUntil(), zone(),
                    )
                }.trim(),
            )
            val excluded = excludedProductsText(voucher)
            if (excluded.isNotEmpty()) {
                Detail(R.string.voucher_label_excluded, excluded)
            }
            Detail(R.string.voucher_label_description, voucher.description.orEmpty())
            PrimaryButton(
                stringResource(if (isUsed) R.string.voucher_cancel_use else R.string.voucher_use),
                { onToggle(voucher) },
                Modifier.fillMaxWidth().padding(top = 15.dp),
                color = if (isUsed) colorResource(R.color.text_danger) else green,
            )
        }
    }
}

@Composable
private fun Detail(label: Int, text: String) {
    Text(
        stringResource(label),
        Modifier.padding(top = 10.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
    Text(text, Modifier.padding(top = 3.dp), style = MaterialTheme.typography.bodySmall)
}

/** The products the voucher doesn't apply to, one "• name" per line (empty when none). */
private fun excludedProductsText(voucher: Voucher): String =
    voucher.excludedProducts.orEmpty()
        .mapNotNull { it?.productName?.trim()?.ifEmpty { null } }
        .joinToString("\n") { "• $it" }

@Preview(showBackground = true, heightDp = 720)
@Composable
private fun DetailVoucherScreenPreview() = LaukpaukTheme {
    DetailVoucherScreen(LoadState(Resource.success(previewVoucher()), isLoading = false), false, {}, {}, {})
}
