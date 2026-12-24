package id.laukpauk.ui.checkout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.payment.PaymentChannel
import id.laukpauk.data.model.voucher.Voucher
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.Images
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Sheet(onClose: () -> Unit, isLocked: Boolean = false, content: @Composable ColumnScope.() -> Unit) =
    ModalBottomSheet(
        { if (!isLocked) onClose() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetGesturesEnabled = !isLocked,
        containerColor = MaterialTheme.colorScheme.surface,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !isLocked),
        dragHandle = null,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 15.dp, vertical = 20.dp), content = content)
    }

@Composable
private fun ColumnScope.Spinner() =
    CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(15.dp).size(25.dp), strokeWidth = 3.dp)

// ------------------------------------------------------------------ vouchers

/** "Voucher Kamu": tapping one closes the sheet. */
@Composable
internal fun VoucherSheet(
    shoppingTotal: Long,
    vouchers: LoadState<List<Voucher>>,
    used: Voucher?,
    onChoose: (Voucher) -> Unit,
    onClose: () -> Unit,
) = Sheet(onClose) {
    Vouchers(shoppingTotal, vouchers, used) {
        onClose()
        onChoose(it)
    }
}

@Composable
private fun ColumnScope.Vouchers(
    shoppingTotal: Long,
    vouchers: LoadState<List<Voucher>>,
    used: Voucher?,
    onChoose: (Voucher) -> Unit,
) {
    val type = MaterialTheme.typography
    Text(stringResource(R.string.checkout_voucher_you), style = type.titleMedium, fontWeight = FontWeight.Bold)
    Text(
        stringResource(R.string.checkout_voucher_active, Currency.formatRupiah(shoppingTotal, 0)),
        Modifier.padding(bottom = 10.dp), style = type.bodySmall,
    )
    val list = vouchers.data.orEmpty()
    if (vouchers.isLoading) {
        Spinner()
    } else if (list.isEmpty()) {
        Column(Modifier.fillMaxWidth().padding(bottom = 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
            AssetImage("empty.png", null, Modifier.width(112.dp), ContentScale.FillWidth)
            Text(
                stringResource(R.string.checkout_voucher_empty), style = type.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    for (voucher in list) {
        VoucherRow(voucher, voucher.id != null && voucher.id == used?.id) { onChoose(voucher) }
    }
}

@Composable
private fun VoucherRow(voucher: Voucher, isUsed: Boolean, onClick: () -> Unit) {
    val small = MaterialTheme.typography.labelSmall
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
            .background(if (isUsed) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        Arrangement.spacedBy(16.dp),
        Alignment.CenterVertically,
    ) {
        NetworkImage(Images.voucher(voucher.photo), null, Modifier.size(47.dp).clip(CircleShape), small = true)
        Column {
            Text(voucher.name.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Normal)
            Text(stringResource(R.string.checkout_voucher_for, stringResource(voucher.typeLabel())), style = small)
            val deduction = stringResource(
                R.string.checkout_voucher_deduction, Currency.formatRupiah(voucher.value, 0),
                Currency.formatRupiah(voucher.minimumShopping, 0),
            )
            val excluded = voucher.excludedProductsCount
            Text(
                if (excluded > 0) deduction + " · " + stringResource(R.string.voucher_excluded_count, excluded) else deduction,
                Modifier.padding(top = 5.dp), style = small, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ------------------------------------------------------------------ payment

/**
 * "Metode Pembayaran": picking a channel shows "Buat Orderan". While the order is being placed ([isOrdering]) the
 * channels are locked and the sheet can't be closed.
 */
@Composable
internal fun PaymentSheet(
    channels: LoadState<List<PaymentChannel>>,
    isOrdering: Boolean,
    onOrder: (PaymentChannel) -> Unit,
    onClose: () -> Unit,
) = Sheet(onClose, isLocked = isOrdering) { Channels(channels, isOrdering, onOrder) }

@Composable
private fun ColumnScope.Channels(
    channels: LoadState<List<PaymentChannel>>,
    isOrdering: Boolean,
    onOrder: (PaymentChannel) -> Unit,
) {
    val type = MaterialTheme.typography
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val list = channels.data.orEmpty()
    val selected = list.firstOrNull { it.id == selectedId }
    Row(Modifier.padding(bottom = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.checkout_payment_method), style = type.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.checkout_choose_method), style = type.labelSmall)
        }
        if (selected != null) {
            Box(contentAlignment = Alignment.Center) {
                PrimaryButton(
                    stringResource(R.string.checkout_create_order), { onOrder(selected) },
                    Modifier.alpha(if (isOrdering) 0f else 1f), enabled = !isOrdering, shape = CircleShape,
                )
                if (isOrdering) {
                    val label = stringResource(R.string.checkout_creating_order)
                    CircularProgressIndicator(Modifier.size(28.dp).semantics { contentDescription = label })
                }
            }
        }
    }
    if (channels.isLoading) {
        Spinner()
    }
    for (channel in list) {
        Row(
            Modifier.fillMaxWidth().alpha(if (isOrdering) 0.5f else 1f)
                .selectable(channel == selected, enabled = !isOrdering, role = Role.RadioButton) { selectedId = channel.id }
                .padding(vertical = 12.dp),
            Arrangement.spacedBy(14.dp),
            Alignment.CenterVertically,
        ) {
            RadioButton(channel == selected, null, Modifier.padding(start = 6.dp))
            Text(channel.name.orEmpty(), style = type.bodyMedium)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun VouchersPreview() = LaukpaukTheme {
    val voucher = Voucher().apply {
        id = "v1"
        name = "Ongkir Hemat"
        value = 10000
        minimumShopping = 50000
    }
    Column(Modifier.padding(15.dp)) {
        Vouchers(75000, LoadState(Resource.success(listOf(voucher)), isLoading = false), voucher) {}
    }
}

@Preview(showBackground = true)
@Composable
private fun ChannelsPreview() = LaukpaukTheme {
    val channel = PaymentChannel().apply {
        id = "c1"
        name = "BCA Virtual Account"
    }
    Column(Modifier.padding(15.dp)) {
        Channels(LoadState(Resource.success(listOf(channel)), isLoading = false), false) {}
    }
}
