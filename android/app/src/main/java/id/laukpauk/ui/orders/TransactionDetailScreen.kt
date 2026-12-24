package id.laukpauk.ui.orders

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.data.model.orders.BuyerTransactionItem
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.NetworkImage
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.RefreshableEmptyState
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.theme.LaukpaukColors
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency
import id.laukpauk.util.Dates
import java.util.Locale

class DetailActions(
    val onBack: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onInvoice: (BuyerTransaction) -> Unit = {},
    val onOrderAgain: () -> Unit = {},
    /** Gets the complaint, "" without one. */
    val onReceived: (String) -> Unit = {},
    val onCopyCode: (String) -> Unit = {},
    val onOpenPage: (String) -> Unit = {},
    /** Development builds only: pays a test-mode order. */
    val onSimulate: (() -> Unit)? = null,
)

/** The status card, "Daftar Belanjaan" and the card with the delivery, the totals and how to pay. */
@Composable
fun TransactionDetailScreen(state: LoadState<BuyerTransaction>, actions: DetailActions, isSimulating: Boolean) {
    var isReceiving by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant)) {
        TopBar(stringResource(R.string.orders_transaction_detail), actions.onBack)
        RefreshBox(state.isLoading && state.result == null, state.isRefreshing, actions.onRefresh, Modifier.weight(1f)) {
            val order = state.data
            if (order != null) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(9.dp), Arrangement.spacedBy(8.dp)) {
                    StatusCard(order, actions) { isReceiving = true }
                    ItemsCard(order.items.orEmpty().filterNotNull())
                    TotalsCard(order, actions, isSimulating)
                }
            } else if (state.result != null) {
                RefreshableEmptyState(stringResource(R.string.orders_detail_not_found))
            }
        }
    }
    if (isReceiving) {
        ReceiveDialog(actions.onReceived) { isReceiving = false }
    }
}

@Composable
private fun DetailCard(content: @Composable ColumnScope.() -> Unit) = Surface(
    Modifier.fillMaxWidth(), MaterialTheme.shapes.large, MaterialTheme.colorScheme.surface,
) {
    Column(Modifier.padding(horizontal = 15.dp, vertical = 10.dp), content = content)
}

/** A bold name; what it names comes below it. */
@Composable
private fun Label(@StringRes text: Int, modifier: Modifier = Modifier) =
    Text(stringResource(text), modifier, style = MaterialTheme.typography.titleSmall)

@Composable
private fun Value(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurface) =
    Text(text, modifier.padding(top = 5.dp), color, style = MaterialTheme.typography.bodySmall)

/** A tinted box inside a card. */
@Composable
private fun Box(color: Color, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.padding(top = 10.dp).fillMaxWidth().background(color, MaterialTheme.shapes.small)
        .padding(horizontal = 15.dp, vertical = 10.dp),
    content = content,
)

@Composable
private fun RedText(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)

@Composable
private fun StatusCard(order: BuyerTransaction, actions: DetailActions, onReceived: () -> Unit) = DetailCard {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.orders_transaction_detail), Modifier.weight(1f),
            style = type.titleLarge, fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(R.string.orders_view_invoice),
            Modifier.clickable(role = Role.Button) { actions.onInvoice(order) },
            style = type.labelMedium, color = colors.primary,
        )
    }
    if (!order.isCancelled) {
        Row(Modifier.padding(top = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            OrderSteps(order.status, Modifier.weight(1f))
            if (order.canOrderAgain()) {
                PrimaryButton(stringResource(R.string.orders_order_again), actions.onOrderAgain, shape = CircleShape, isSmall = true)
            }
            if (order.canConfirmReceived) {
                SecondaryButton(stringResource(R.string.orders_received), onReceived, shape = CircleShape, isSmall = true)
            }
        }
        val status = statusLabel(order.displayStatus()).uppercase(Locale.ROOT)
        Text(
            stringResource(R.string.orders_status_format, status), Modifier.padding(vertical = 10.dp),
            style = type.bodySmall,
        )
        HorizontalDivider(thickness = 0.5.dp)
    }
    if (order.status == BuyerTransaction.STATUS_SHIPPED) {
        Box(colors.primaryContainer) {
            Text(stringResource(R.string.orders_note_title), style = type.titleSmall, fontSize = 13.sp)
            Text(stringResource(R.string.orders_note_otw), style = type.labelSmall, fontStyle = FontStyle.Italic)
        }
    }
    Label(R.string.orders_order_number, Modifier.padding(top = 10.dp))
    Value(order.referenceNumber.orEmpty())
    Label(R.string.orders_payment_method, Modifier.padding(top = 10.dp))
    Value(order.paymentChannelName.orEmpty())
    if (!order.buyerNote.isNullOrEmpty()) {
        Label(R.string.orders_additional_note, Modifier.padding(top = 10.dp))
        Value(order.buyerNote.orEmpty())
    }
    if (!order.giftName.isNullOrEmpty()) {
        Gift(order)
    }
    if (!order.complaint.isNullOrEmpty()) {
        Box(colors.errorContainer) {
            RedText(stringResource(R.string.orders_complaint))
            Value(order.complaint.orEmpty())
        }
    }
    if (order.isCancelled) {
        Cancellation(order)
    }
}

/** The gift that came with the order. */
@Composable
private fun Gift(order: BuyerTransaction) {
    Label(R.string.orders_gift, Modifier.padding(top = 10.dp))
    Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        if (order.giftPhoto.isNullOrEmpty()) {
            Image(painterResource(R.drawable.ic_gift), null, Modifier.size(40.dp))
        } else {
            NetworkImage(order.giftPhoto, null, Modifier.size(40.dp))
        }
        Column {
            Text(order.giftName.orEmpty(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            Text(order.giftDescription.orEmpty(), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Why the order was cancelled, and what that gave back (nothing for an unpaid order that used no wallet or points). */
@Composable
private fun Cancellation(order: BuyerTransaction) {
    val colors = MaterialTheme.colorScheme
    val italic = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic)
    Box(colors.errorContainer) {
        RedText(stringResource(R.string.orders_reason_cancellation))
        val reason = order.cancellationReason.orEmpty()
        if (reason.isNotEmpty()) {
            Value(reason)
        } else {
            Text(
                stringResource(R.string.orders_without_description), Modifier.padding(top = 5.dp),
                style = italic, color = colors.onSurfaceVariant,
            )
        }
    }
    if (order.cancellationRefund > 0 || order.pointsRefund > 0) {
        Box(colors.errorContainer) {
            if (order.cancellationRefund > 0) {
                val amount = Currency.formatRupiah(order.cancellationRefund, 0)
                RedText(stringResource(R.string.orders_wallet_refund_format, amount))
            }
            if (order.pointsRefund > 0) {
                RedText(stringResource(R.string.orders_points_refund_format, Currency.formatUnit(order.pointsRefund)))
            }
            Text(
                stringResource(R.string.orders_refund_history_hint), Modifier.padding(top = 5.dp),
                style = italic, color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ItemsCard(items: List<BuyerTransactionItem>) = DetailCard {
    if (items.isEmpty()) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 19.dp), Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally,
        ) {
            Image(painterResource(R.drawable.empty), null, Modifier.width(75.dp), contentScale = ContentScale.FillWidth)
            Text(
                stringResource(R.string.orders_item_empty),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    } else {
        Label(R.string.orders_shopping_list, Modifier.padding(bottom = 10.dp))
        items.forEach { ItemRow(it) }
    }
}

/**
 * Name, line total (after revisions), whether it is being processed, out of stock or revised, and the buyer's and the
 * seller's notes.
 */
@Composable
private fun ItemRow(item: BuyerTransactionItem) = Column(Modifier.padding(vertical = 5.dp)) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    val unit = item.stockUnit.orEmpty()
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            stringResource(R.string.orders_item_name_format, item.productName.orEmpty(), item.quantity, unit),
            Modifier.weight(1f), style = type.bodySmall,
        )
        Text(
            Currency.formatRupiah(if (item.outOfStock) item.subtotal else item.revisedSubtotal, 0),
            style = type.bodySmall,
            color = if (item.outOfStock) colors.onSurfaceVariant else colors.onSurface,
            textDecoration = TextDecoration.LineThrough.takeIf { item.outOfStock },
        )
    }
    val isRevised = !item.outOfStock && item.revisedQuantity != item.quantity
    Text(
        when {
            isRevised -> stringResource(R.string.orders_revised_quantity_format, item.revisedQuantity, unit)
            item.outOfStock -> stringResource(R.string.orders_product_unavailable)
            else -> stringResource(R.string.orders_product_processed)
        },
        style = type.labelSmall,
        fontSize = 9.sp,
        color = if (isRevised || item.outOfStock) colors.error else colors.onSurfaceVariant,
    )
    ItemNote(listOf(item.buyerNote, item.revisionNote).map { it.orEmpty().trim() }.filter { it.isNotEmpty() })
}

/** "Catatan : …" in a light green pill; nothing without [notes]. */
@Composable
internal fun ItemNote(notes: List<String>) {
    if (notes.isNotEmpty()) {
        Text(
            stringResource(R.string.orders_note_format, notes.joinToString(" · ")),
            Modifier.padding(top = 6.dp).fillMaxWidth()
                .background(LaukpaukColors.Brand.copy(alpha = 1f / 3), MaterialTheme.shapes.medium)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
        )
    }
}

@Composable
private fun TotalsCard(order: BuyerTransaction, actions: DetailActions, isSimulating: Boolean) = DetailCard {
    Label(R.string.orders_shipping_address)
    Value(order.deliveryStreetAddress.orEmpty())
    val addressNote = order.deliveryStreetAddressNote.orEmpty().trim()
    if (addressNote.isNotEmpty()) {
        Label(R.string.orders_address_detail, Modifier.padding(top = 15.dp))
        Value(addressNote)
    }
    Label(R.string.orders_delivery_schedule, Modifier.padding(top = 15.dp))
    val day = Dates.format(order.deliveryDatetime, stringResource(R.string.orders_time_format))
    Value(stringResource(R.string.orders_schedule_format, day, Dates.format(order.deliveryDatetime, "HH:mm")))
    HorizontalDivider(Modifier.padding(vertical = 15.dp))
    Breakdown(order)
    PaymentPanel(order, actions.onCopyCode, actions.onOpenPage)
    // the backend refuses unless the gateway is in test mode
    val isUnpaid = order.status == BuyerTransaction.STATUS_PENDING && order.paymentGateway != null && order.paymentAmount > 0
    if (actions.onSimulate != null && isUnpaid) {
        SecondaryButton(
            stringResource(R.string.orders_simulate_payment), actions.onSimulate,
            Modifier.fillMaxWidth().padding(top = 10.dp), enabled = !isSimulating,
        )
    }
}

@Composable
private fun Breakdown(order: BuyerTransaction) {
    val isDeliveryVoucher = order.isDeliveryVoucher
    AmountRow(R.string.orders_shopping_total, order.shoppingCost)
    if (!isDeliveryVoucher) {
        DiscountRow(R.string.orders_shopping_voucher_discount, order.voucherDiscount)
    }
    AmountRow(R.string.orders_delivery_fee, order.deliveryEstimatedCost)
    if (isDeliveryVoucher) {
        DiscountRow(R.string.orders_shipping_voucher_discount, order.voucherDiscount)
    }
    DiscountRow(R.string.orders_points_discount, order.pointsDiscount)
    DiscountRow(R.string.orders_wallet_deduction, order.walletDiscount)
    AmountRow(R.string.orders_total_paid, order.paymentAmount, FontWeight.Bold)
    if (order.revisedPaymentAmount != order.paymentAmount) {
        AmountRow(R.string.orders_revised_total, order.revisedPaymentAmount, FontWeight.Bold)
    }
    if (order.revisionRefund > 0) {
        AmountRow(R.string.orders_revision_refund, order.revisionRefund)
    }
}

/** What was taken off, in brackets; nothing for 0. */
@Composable
private fun DiscountRow(@StringRes label: Int, amount: Long) {
    if (amount > 0) {
        BreakdownRow(label, stringResource(R.string.orders_minus_format, Currency.formatRupiah(amount, 0)))
    }
}

@Composable
private fun AmountRow(@StringRes label: Int, amount: Long, weight: FontWeight = FontWeight.Normal) =
    BreakdownRow(label, Currency.formatRupiah(amount, 0), weight)

@Composable
private fun BreakdownRow(@StringRes label: Int, value: String, weight: FontWeight = FontWeight.Normal) {
    val style = MaterialTheme.typography.bodySmall
    Row(Modifier.padding(bottom = 7.dp)) {
        Text(stringResource(label), Modifier.weight(1f), style = style, fontWeight = weight)
        Text(value, style = style, fontWeight = weight)
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun TransactionDetailScreenPreview() = LaukpaukTheme {
    val item = BuyerTransactionItem().apply {
        productName = "Bayam"
        stockUnit = "ikat"
        quantity = 2
        revisedQuantity = 1
        revisedSubtotal = 5000
        buyerNote = "Yang segar"
    }
    val order = previewOrder().apply { items = listOf(item) }
    TransactionDetailScreen(LoadState(Resource.success(order), isLoading = false), DetailActions(), false)
}
