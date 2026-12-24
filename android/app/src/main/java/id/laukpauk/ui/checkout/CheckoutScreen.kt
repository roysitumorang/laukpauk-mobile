package id.laukpauk.ui.checkout

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.model.checkout.CheckoutInit
import id.laukpauk.data.model.payment.PaymentChannel
import id.laukpauk.data.model.checkout.ShippingSchedule
import id.laukpauk.data.model.voucher.Voucher
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.FormField
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.ReadOnlyField
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.RefreshableEmptyState
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency
import kotlinx.coroutines.flow.drop
import java.util.Locale

class CheckoutActions(
    val onBack: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onEditSchedule: () -> Unit = {},
    /** The voucher sheet opened: load it. */
    val onOpenVouchers: () -> Unit = {},
    val onChooseVoucher: (Voucher) -> Unit = {},
    val onRemoveVoucher: () -> Unit = {},
    val onUsePoints: (Boolean) -> Unit = {},
    val onPromoCode: (String) -> Unit = {},
    /** "Bayar" can't go on yet; gets why. */
    val onRefuse: (Int) -> Unit = {},
    /** The payment sheet opened: load it. */
    val onOpenPayment: () -> Unit = {},
    val onOrder: (PaymentChannel) -> Unit = {},
)

private enum class Sheet { VOUCHERS, PAYMENT }

/** The total with "Bayar" above the recipient, the schedule and the payment summary, and the two sheets. */
@Composable
fun CheckoutScreen(
    state: CheckoutUiState,
    fields: CheckoutFields,
    vouchers: LoadState<List<Voucher>>,
    channels: LoadState<List<PaymentChannel>>,
    actions: CheckoutActions,
) {
    var sheet by rememberSaveable { mutableStateOf<Sheet?>(null) }
    val init = state.init
    val summary = state.summary
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.checkout_title), actions.onBack)
        if (init != null && summary != null) {
            val isComplete = listOf(fields.name.text, fields.phone.text, init.address.orEmpty()).none { it.isBlank() }
            PayBar(summary.total, isComplete) {
                when {
                    !isComplete -> actions.onRefuse(R.string.checkout_form_incomplete)
                    state.schedule == null -> Unit
                    summary.total <= 0 -> actions.onRefuse(R.string.checkout_insufficient)
                    else -> {
                        actions.onOpenPayment()
                        sheet = Sheet.PAYMENT
                    }
                }
            }
        }
        RefreshBox(state.isLoading, false, actions.onRefresh, Modifier.weight(1f)) {
            if (init != null && summary != null) {
                Content(state, init, summary, fields, actions) {
                    actions.onOpenVouchers()
                    sheet = Sheet.VOUCHERS
                }
            } else if (!state.isLoading) {
                RefreshableEmptyState(stringResource(R.string.checkout_load_failed))
            }
        }
    }
    val close = { sheet = null }
    if (init != null) {
        when (sheet) {
            Sheet.VOUCHERS -> VoucherSheet(init.shoppingTotal, vouchers, state.voucher, actions.onChooseVoucher, close)
            Sheet.PAYMENT -> PaymentSheet(channels, state.isOrdering, actions.onOrder, close)
            null -> Unit
        }
    }
}

@Composable
private fun PayBar(total: Long, isComplete: Boolean, onPay: () -> Unit) = Surface(shadowElevation = 8.dp) {
    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.checkout_total), style = MaterialTheme.typography.bodyLarge, fontSize = 19.sp)
            Text(
                rupiah(total), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        // tapped while pale, it says what is missing
        PrimaryButton(
            stringResource(R.string.checkout_pay), onPay, Modifier.alpha(if (isComplete) 1f else 0.35f),
            shape = CircleShape,
        )
    }
}

private fun rupiah(amount: Long) = Currency.formatRupiah(amount, 0)

@Composable
private fun Content(
    state: CheckoutUiState,
    init: CheckoutInit,
    summary: CheckoutSummary,
    fields: CheckoutFields,
    actions: CheckoutActions,
    onVouchers: () -> Unit,
) = Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 7.dp, top = 9.dp, end = 7.dp, bottom = 19.dp)) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(5.dp),
    ) {
        Column(Modifier.padding(20.dp)) {
            Title(R.string.checkout_title)
            Text(
                stringResource(R.string.checkout_heading), Modifier.padding(top = 5.dp),
                style = MaterialTheme.typography.labelSmall,
            )
            HorizontalDivider(Modifier.padding(vertical = 15.dp), color = MaterialTheme.colorScheme.primary)
            Recipient(init, fields)
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Delivery(state, actions.onEditSchedule)
            Title(R.string.checkout_summary, Modifier.padding(top = 20.dp))
            AmountRow(stringResource(R.string.checkout_total_price, summary.goodsCount.toString()), rupiah(summary.shoppingTotal))
            if (init.voucherEnabled) {
                VoucherPicker(summary, onVouchers, actions.onRemoveVoucher)
            }
            Points(init.point, state.usesPoints, summary.pointsDiscount, actions.onUsePoints)
            PromoCode(fields, state.promo, summary.promotionDiscount, actions.onPromoCode)
            Totals(summary, state.usesPoints, init.shippingFeeExplanation.orEmpty())
        }
    }
}

@Composable
private fun Title(@StringRes text: Int, modifier: Modifier = Modifier) =
    Text(stringResource(text), modifier, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

@Composable
private fun Recipient(init: CheckoutInit, fields: CheckoutFields) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    FormField(
        fields.name, label = stringResource(R.string.checkout_name),
        keyboard = KeyboardOptions(KeyboardCapitalization.Words),
    )
    FormField(
        fields.phone, label = stringResource(R.string.checkout_phone),
        keyboard = KeyboardOptions(keyboardType = KeyboardType.Phone),
    )
    ReadOnlyField(init.address.orEmpty(), stringResource(R.string.checkout_address))
    FormField(
        fields.note, label = stringResource(R.string.checkout_note),
        keyboard = KeyboardOptions(KeyboardCapitalization.Sentences),
        lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 5),
    )
}

// ------------------------------------------------------------------ delivery

@Composable
private fun Delivery(state: CheckoutUiState, onEdit: () -> Unit) {
    val type = MaterialTheme.typography
    Row(verticalAlignment = Alignment.CenterVertically) {
        Title(R.string.checkout_shipping_schedule, Modifier.weight(1f))
        Link(R.string.checkout_edit_address_schedule, onEdit)
    }
    state.schedule?.let {
        TintedBox(colorResource(R.color.text_warning)) {
            Text(
                stringResource(R.string.checkout_delivery, it.day.orEmpty(), it.session.orEmpty()),
                style = type.bodyMedium, fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(R.string.checkout_estimate, it.timeRange.orEmpty()),
                style = type.labelSmall, fontSize = 10.sp, fontStyle = FontStyle.Italic,
            )
        }
    }
    TintedBox(colorResource(R.color.text_info)) {
        Text(stringResource(R.string.checkout_shipping_address), style = type.bodyMedium, fontWeight = FontWeight.Bold)
        Text(state.deliveryAddress.orEmpty(), style = type.labelSmall, fontSize = 10.sp)
    }
}

@Composable
private fun Link(@StringRes text: Int, onClick: () -> Unit) = Text(
    stringResource(text),
    Modifier.clickable(role = Role.Button, onClick = onClick).padding(4.dp),
    style = MaterialTheme.typography.labelSmall,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.primary,
)

@Composable
private fun TintedBox(color: Color, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.padding(top = 8.dp).fillMaxWidth().background(color.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
        .padding(horizontal = 15.dp, vertical = 10.dp),
    content = content,
)

// ------------------------------------------------------------------ voucher, points, promo code

@Composable
private fun OutlinedRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) = Surface(
    Modifier.padding(top = 10.dp),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 10.dp), Arrangement.spacedBy(10.dp),
        Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun VoucherPicker(summary: CheckoutSummary, onChoose: () -> Unit, onRemove: () -> Unit) = OutlinedRow {
    val type = MaterialTheme.typography
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val voucher = summary.voucher
    AssetImage("icons/buyer/voucher.png", null, Modifier.size(22.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.checkout_voucher), style = type.bodyMedium, fontSize = 14.sp)
            if (voucher != null) {
                Text("${voucher.code.orEmpty()}  ${voucher.name.orEmpty()}", style = type.labelSmall)
                if (summary.voucherExcludedItems > 0) {
                    Text(
                        stringResource(R.string.checkout_voucher_excluded_items, summary.voucherExcludedItems),
                        style = type.labelSmall, color = muted,
                    )
                }
                Text(
                    stringResource(R.string.checkout_cancel_voucher),
                    Modifier.clickable(role = Role.Button, onClick = onRemove).padding(vertical = 5.dp),
                    style = type.labelSmall, color = muted,
                )
            }
        }
        Link(if (voucher != null) R.string.checkout_change else R.string.checkout_use_voucher, onChoose)
    }
}

@Composable
private fun Points(balance: Long, isUsed: Boolean, discount: Long, onUse: (Boolean) -> Unit) = OutlinedRow(
    Modifier.toggleable(isUsed, role = Role.Checkbox, onValueChange = onUse),
) {
    val type = MaterialTheme.typography
    Checkbox(isUsed, null)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.checkout_use_points), Modifier.weight(1f), style = type.bodyMedium, fontSize = 14.sp,
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(
                rupiah(balance), style = type.bodyMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            if (isUsed && discount < balance) {
                Text(stringResource(R.string.checkout_points_used, rupiah(discount)), style = type.labelSmall, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun PromoCode(fields: CheckoutFields, promo: PromoState, discount: Long, onCode: (String) -> Unit) {
    LaunchedEffect(fields) {
        snapshotFlow { fields.promoCode.text.toString() }.drop(1).collect { onCode(it) }
    }
    Column(Modifier.padding(top = 10.dp)) {
        FormField(
            fields.promoCode, label = stringResource(R.string.checkout_promo_code),
            keyboard = KeyboardOptions(KeyboardCapitalization.Characters, autoCorrectEnabled = false),
        )
        val (text, color) = when (promo) {
            PromoState.None -> return@Column
            PromoState.Checking -> stringResource(R.string.checkout_promo_checking) to MaterialTheme.colorScheme.onSurfaceVariant
            is PromoState.Valid ->
                stringResource(R.string.checkout_promo_valid, rupiah(discount)) to colorResource(R.color.text_success)
            is PromoState.Invalid -> {
                val reason = promo.message.orEmpty().ifEmpty { stringResource(R.string.checkout_promo_invalid) }
                reason to MaterialTheme.colorScheme.error
            }
        }
        Text(text, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelSmall, color = color)
    }
}

// ------------------------------------------------------------------ totals

@Composable
private fun Totals(summary: CheckoutSummary, usesPoints: Boolean, explanation: String) {
    val type = MaterialTheme.typography
    val voucher = summary.voucher
    if (summary.walletDiscount > 0) {
        DiscountRow(R.string.checkout_wallet_deduction, summary.walletDiscount)
    }
    if (summary.promotionDiscount > 0) {
        DiscountRow(R.string.checkout_promo_discount, summary.promotionDiscount)
    }
    if (usesPoints) {
        DiscountRow(R.string.checkout_points_discount, summary.pointsDiscount)
    }
    if (voucher != null) {
        if (voucher.isDeliveryCost) {
            AmountRow(stringResource(R.string.checkout_normal_shipping_fee), rupiah(summary.shippingFee))
        }
        DiscountRow(R.string.checkout_voucher_discount, summary.voucherDiscount)
        val status = if (summary.isVoucherUsable) "aktif" else "tidak berlaku"
        Text(
            stringResource(
                R.string.checkout_voucher_discount_remark, stringResource(voucher.typeLabel()), status.uppercase(Locale.ROOT),
            ),
            Modifier.fillMaxWidth(), textAlign = TextAlign.End, style = type.labelSmall,
            fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val feeDiscount = if (voucher?.isDeliveryCost == true) summary.voucherDiscount else 0
    AmountRow(stringResource(R.string.checkout_total_shipping_fee), rupiah(summary.shippingFee - feeDiscount))
    if (explanation.isNotEmpty()) {
        Text(
            explanation, Modifier.padding(vertical = 10.dp), style = type.labelSmall, fontSize = 10.sp,
            fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.error,
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.primary)
    Row(Modifier.padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.checkout_total_paid), Modifier.weight(1f), style = type.bodyMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            rupiah(summary.total), style = type.titleLarge, fontSize = 17.sp, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** What is taken off, in brackets. */
@Composable
private fun DiscountRow(@StringRes label: Int, amount: Long) =
    AmountRow(stringResource(label), stringResource(R.string.checkout_minus, rupiah(amount)))

@Composable
private fun AmountRow(label: String, amount: String) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.padding(top = 5.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = muted)
        Text(amount, style = MaterialTheme.typography.bodyMedium, color = muted)
    }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun CheckoutScreenPreview() = LaukpaukTheme {
    val init = CheckoutInit().apply {
        goodsCount = 5
        shoppingTotal = 50000
        totalShippingFee = 10000
        myWalletTotal = 15000
        voucherEnabled = true
        address = "Jl. Melati 1, Medan"
        shippingFeeExplanation = "Ongkir dihitung dari jarak pengantaran 5 KM."
    }
    val schedule = ShippingSchedule().apply {
        day = "Besok"
        session = "Pagi"
        timeRange = "07:00 - 09:00"
    }
    CheckoutScreen(
        CheckoutUiState(false, init, schedule, "Jl. Melati 1"), CheckoutFields(), LoadState(), LoadState(), CheckoutActions(),
    )
}
