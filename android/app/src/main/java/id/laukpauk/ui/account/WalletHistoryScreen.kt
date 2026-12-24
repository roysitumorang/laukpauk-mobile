package id.laukpauk.ui.account

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.account.BuyerPayout
import id.laukpauk.data.model.account.BuyerWallet
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency
import id.laukpauk.util.Dates
import java.util.Locale

/** The latest payout with "Tarik Dana", and the wallet history in tabs. */
@Composable
fun WalletHistoryScreen(
    tab: Int,
    state: LoadState<List<BuyerWallet>>,
    payout: PayoutState,
    onSelect: (Int) -> Unit,
    onPayout: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.account_wallet_title), onBack)
        Column(Modifier.weight(1f).padding(9.dp), Arrangement.spacedBy(8.dp)) {
            AccountCard {
                Row(Modifier.padding(15.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    Text(payoutText(payout.latest), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    PrimaryButton(
                        stringResource(R.string.account_payout_button),
                        onPayout,
                        enabled = payout.latest?.status != BuyerPayout.STATUS_PENDING, // one at a time
                    )
                }
            }
            AccountCard(Modifier.weight(1f)) {
                HistoryTabs(
                    listOf(
                        R.string.account_wallet_tab_all, R.string.account_wallet_tab_deduction,
                        R.string.account_wallet_tab_refund,
                    ),
                    tab, state, R.string.account_wallet_empty, onSelect, onRefresh, onLoadMore,
                ) { index, item -> WalletRow(index + 1, item) }
            }
        }
    }
}

/** The latest payout: waiting, transferred or rejected. */
@Composable
private fun payoutText(payout: BuyerPayout?): String {
    if (payout == null) {
        return stringResource(R.string.account_payout_none)
    }
    val amount = Currency.formatRupiah(payout.amount, 0)
    val account = "${payout.bankName} ${payout.bankAccountNumber}"
    return when (payout.status) {
        BuyerPayout.STATUS_PENDING -> stringResource(R.string.account_payout_pending, amount, account)
        BuyerPayout.STATUS_APPROVED ->
            stringResource(R.string.account_payout_approved, amount, account, payout.transferReference ?: "-")
        else -> stringResource(R.string.account_payout_rejected, amount, payout.rejectionReason ?: "-")
    }
}

@Composable
private fun WalletRow(number: Int, item: BuyerWallet) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Row(Modifier.padding(start = 25.dp, end = 25.dp, bottom = 15.dp), Arrangement.spacedBy(15.dp)) {
        Text("$number.", style = type.titleSmall)
        Column(Modifier.weight(1f), Arrangement.spacedBy(5.dp)) {
            Text(stringResource(typeLabel(item.walletTransferType)).uppercase(Locale.ROOT), style = type.titleSmall)
            val description = item.description.orEmpty()
            if (description.isNotEmpty()) {
                Text(description, style = type.bodySmall)
            } else {
                Text(
                    stringResource(R.string.account_wallet_without_description),
                    style = type.bodySmall,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    color = colors.onSurfaceVariant,
                )
            }
            Text("Pada " + Dates.dateTime(item.createdAt), style = type.bodySmall)
        }
        Text(
            Currency.formatRupiah(item.amount, 0),
            style = type.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (item.amount >= 0) colors.primary else colors.error,
        )
    }
}

/** The label of a `wallet_transfer_type`. */
@StringRes
private fun typeLabel(type: Int): Int = when (type) {
    BuyerWallet.TYPE_PAYMENT -> R.string.account_wallet_type_payment
    BuyerWallet.TYPE_CANCELLATION_REFUND -> R.string.account_wallet_type_cancellation_refund
    BuyerWallet.TYPE_REVISION_REFUND -> R.string.account_wallet_type_revision_refund
    BuyerWallet.TYPE_PAYOUT -> R.string.account_wallet_type_payout
    BuyerWallet.TYPE_PAYOUT_REJECTED -> R.string.account_wallet_type_payout_rejected
    else -> R.string.account_wallet_without_type
}

@Preview(showBackground = true, heightDp = 560)
@Composable
private fun WalletHistoryScreenPreview() = LaukpaukTheme {
    val item = BuyerWallet().apply {
        amount = -5000
        createdAt = "2026-01-02T03:04:05+07:00"
    }
    WalletHistoryScreen(0, LoadState(Resource.success(listOf(item)), isLoading = false), PayoutState(), {}, {}, {}, {}, {})
}
