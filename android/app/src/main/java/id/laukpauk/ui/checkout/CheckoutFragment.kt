package id.laukpauk.ui.checkout

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import id.laukpauk.R
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AuthGate
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.delivery.DeliveryFlow
import id.laukpauk.util.Currency

/** Recipient form, delivery schedule, payment summary and the "Bayar" bar. Needs a signed-in, verified user. */
class CheckoutFragment : Fragment() {

    private val viewModel: CheckoutViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { CheckoutViewModel(c.checkoutRepository, c.paymentRepository, c.deliveryRepository) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val vouchers by viewModel.vouchers.state.collectAsStateWithLifecycle()
            val channels by viewModel.channels.state.collectAsStateWithLifecycle()
            CheckoutScreen(
                state,
                viewModel.fields,
                vouchers,
                channels,
                CheckoutActions(
                    onBack = { findNavController().navigateUp() },
                    onRefresh = viewModel::load,
                    onEditSchedule = ::confirmNewSchedule,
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
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.events.collectWhileStarted(viewLifecycleOwner, ::handle)
        AuthGate.require(this) { viewModel.start() }
    }

    private fun handle(event: CheckoutEvent) {
        when (event) {
            // the mobile phone is confirmed with a code the buyer sends from its WhatsApp
            CheckoutEvent.ConfirmPhone -> findNavController().navigate(R.id.registrationOtpFragment)
            CheckoutEvent.PhoneNotConfirmed -> findNavController().navigate(R.id.oTPNotCompletedFragment)
            CheckoutEvent.ScheduleClosed -> tellScheduleClosed()
            CheckoutEvent.NothingToOrder -> info(R.string.checkout_insufficient) { restart() }
            is CheckoutEvent.VoucherRejected -> tellRejected(event)
            is CheckoutEvent.Ordered -> openSuccess(event.transaction)
            is CheckoutEvent.OrderFailed -> tellFailed(event.reason)
        }
    }

    private fun info(@StringRes message: Int, afterOk: Runnable? = null) =
        Messages.info(this, getString(R.string.checkout_title), getString(message), afterOk)

    private fun alert() = MaterialAlertDialogBuilder(requireContext())

    private fun tellRejected(event: CheckoutEvent.VoucherRejected) {
        val minimum = Currency.formatRupiah(event.voucher.minimumShopping, 0)
        val message = when {
            // none of the cart's products count for it, or not enough of them
            event.eligible <= 0 -> getString(R.string.checkout_voucher_no_eligible_products)
            event.voucher.excludedProductsCount > 0 -> getString(R.string.checkout_voucher_not_eligible, minimum)
            else -> getString(R.string.checkout_voucher_not, minimum)
        }
        Messages.info(this, getString(R.string.checkout_voucher_not_title), message, null)
    }

    private fun tellFailed(reason: String) {
        alert().setTitle(R.string.checkout_failed_title)
            .setMessage(reason.ifEmpty { getString(R.string.checkout_failed) })
            .setCancelable(false)
            .setPositiveButton(R.string.checkout_try_again, null)
            .show()
    }

    // ------------------------------------------------------------------ schedule

    private fun tellScheduleClosed() {
        alert().setTitle(R.string.checkout_schedule_closed_title)
            .setMessage(R.string.checkout_schedule_closed)
            .setCancelable(false)
            .setPositiveButton(R.string.checkout_choose_other_schedule) { _, _ -> chooseNewSchedule() }
            .setNegativeButton(R.string.checkout_next_time) { _, _ -> restart() }
            .show()
    }

    private fun confirmNewSchedule() = Messages.confirm(
        this, getString(R.string.checkout_edit_address_schedule), getString(R.string.checkout_edit_confirmation),
        getString(R.string.checkout_continue),
    ) { chooseNewSchedule() }

    /** Forgets the address and schedule and asks again; then the app starts again from the splash. */
    private fun chooseNewSchedule() {
        AppContainer.from(requireContext()).deliveryRepository.clear()
        DeliveryFlow.ask(this) { isSaved -> if (isSaved) restart() }
    }

    // ------------------------------------------------------------------ after the order

    /** Checkout leaves the back stack, so Back never returns to it. */
    private fun openSuccess(transaction: BuyerTransaction) {
        val json = AppContainer.from(requireContext()).apiClient.toJson(transaction, BuyerTransaction::class.java)
        val args = Bundle().apply {
            putString(OrderSuccessFragment.ARG_TRANSACTION, json)
            putBoolean("removeTransactionSession", true)
        }
        findNavController().navigate(
            R.id.orderSuccessFragment, args, navOptions { popUpTo(R.id.checkoutFragment) { inclusive = true } },
        )
    }
}

/** Starts the app again from the splash screen, with nothing behind it. */
internal fun Fragment.restart() = findNavController().navigate(
    R.id.splashScreenFragment,
    Bundle().apply { putBoolean("removeTransactionSession", false) },
    navOptions { popUpTo(R.id.nav_graph) { inclusive = true } },
)
