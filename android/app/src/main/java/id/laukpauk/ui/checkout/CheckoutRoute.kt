package id.laukpauk.ui.checkout

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.ui.common.AlertButton
import id.laukpauk.ui.delivery.askDelivery
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.RequireSignIn
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.nav.openWith
import id.laukpauk.util.Currency
import kotlinx.coroutines.cancel

/** Recipient form, delivery schedule, payment summary and the "Bayar" bar. Needs a signed-in, verified user. */
@Composable
fun ScreenHost.CheckoutRoute() {
    val viewModel = viewModel {
        CheckoutViewModel(container.checkoutRepository, container.paymentRepository, container.deliveryRepository)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val vouchers by viewModel.vouchers.state.collectAsStateWithLifecycle()
    val channels by viewModel.channels.state.collectAsStateWithLifecycle()
    CheckoutScreen(
        state,
        viewModel.fields,
        vouchers,
        channels,
        CheckoutActions(
            onBack = this::back,
            onRefresh = viewModel::load,
            onEditSchedule = this::confirmNewSchedule,
            onOpenVouchers = { viewModel.vouchers.load(keepsResult = false) },
            onChooseVoucher = viewModel::chooseVoucher,
            onRemoveVoucher = viewModel::removeVoucher,
            onUsePoints = viewModel::usePoints,
            onPromoCode = viewModel::checkPromoCode,
            onRefuse = { info(it) },
            onOpenPayment = { viewModel.channels.load(keepsResult = false) },
            onOrder = viewModel::placeOrder,
        ),
    )
    OnEach(viewModel.events) { handle(it) }
    RequireSignIn { viewModel.start() }
}

private fun ScreenHost.handle(event: CheckoutEvent) {
    when (event) {
        // the mobile phone is confirmed with a code the buyer sends from its WhatsApp
        CheckoutEvent.ConfirmPhone -> open(Screen.ConfirmPhone)
        CheckoutEvent.PhoneNotConfirmed -> open(Screen.PhoneNotConfirmed)
        CheckoutEvent.ScheduleClosed -> tellScheduleClosed()
        CheckoutEvent.NothingToOrder -> info(R.string.checkout_insufficient) { restart() }
        is CheckoutEvent.VoucherRejected -> tellRejected(event)
        is CheckoutEvent.Ordered -> openSuccess(event.transaction)
        is CheckoutEvent.OrderFailed -> tellFailed(event.reason)
    }
}

private fun ScreenHost.info(@StringRes message: Int, onOk: () -> Unit = {}) =
    info(getString(R.string.checkout_title), getString(message), onOk)

private fun ScreenHost.tellRejected(event: CheckoutEvent.VoucherRejected) {
    val minimum = Currency.formatRupiah(event.voucher.minimumShopping, 0)
    val message = when {
        // none of the cart's products count for it, or not enough of them
        event.eligible <= 0 -> getString(R.string.checkout_voucher_no_eligible_products)
        event.voucher.excludedProductsCount > 0 -> getString(R.string.checkout_voucher_not_eligible, minimum)
        else -> getString(R.string.checkout_voucher_not, minimum)
    }
    info(getString(R.string.checkout_voucher_not_title), message)
}

private fun ScreenHost.tellFailed(reason: String) {
    val message = reason.ifEmpty { getString(R.string.checkout_failed) }
    alert(getString(R.string.checkout_failed_title), message, AlertButton(getString(R.string.checkout_try_again)))
}

// ------------------------------------------------------------------ schedule

private fun ScreenHost.tellScheduleClosed() = alert(
    getString(R.string.checkout_schedule_closed_title), getString(R.string.checkout_schedule_closed),
    AlertButton(getString(R.string.checkout_next_time)) { restart() },
    AlertButton(getString(R.string.checkout_choose_other_schedule)) { chooseNewSchedule() },
)

private fun ScreenHost.confirmNewSchedule() = alert(
    getString(R.string.checkout_edit_address_schedule), getString(R.string.checkout_edit_confirmation),
    AlertButton(getString(R.string.cancel)), AlertButton(getString(R.string.checkout_continue)) { chooseNewSchedule() },
    isCancelable = true,
)

/** Forgets the address and schedule and asks again; then the app starts again from the splash. */
private fun ScreenHost.chooseNewSchedule() {
    container.deliveryRepository.clear()
    askDelivery { isSaved -> if (isSaved) restart() }
}

// ------------------------------------------------------------------ after the order

/** Checkout leaves the back stack, so Back never returns to it. */
private fun ScreenHost.openSuccess(transaction: BuyerTransaction) {
    val json = container.apiClient.toJson(transaction, BuyerTransaction::class.java)
    nav.openWith(json, Screen.OrderSuccess) { popUpTo<Screen.Checkout> { inclusive = true } }
}
