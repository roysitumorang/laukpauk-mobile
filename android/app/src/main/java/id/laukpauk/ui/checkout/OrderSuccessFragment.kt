package id.laukpauk.ui.checkout

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.data.model.event.TransactionEvent
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.data.repository.EventRepository
import id.laukpauk.data.repository.TransactionRepository
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AssetImage
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.Reloader
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.orders.PaymentPanel
import id.laukpauk.ui.orders.copyPaymentCode
import id.laukpauk.ui.orders.openOrder
import id.laukpauk.ui.orders.openPaymentPage
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The order was placed (`POST buyer/transactions`). Arguments: [ARG_TRANSACTION] (the transaction as JSON text),
 * `removeTransactionSession` (forgets the voucher and the delivery selection).
 */
class OrderSuccessFragment : Fragment() {

    private val viewModel: OrderSuccessViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        val json = requireArguments().getString(ARG_TRANSACTION)
        val order = c.apiClient.fromJson(json, BuyerTransaction::class.java) ?: BuyerTransaction()
        ViewModelFactory.of { OrderSuccessViewModel(order, c.transactionRepository) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null && requireArguments().getBoolean("removeTransactionSession", false)) {
            AppContainer.from(requireContext()).cartRepository.clearTransactionSession {}
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val order by viewModel.order.collectAsStateWithLifecycle()
            OrderSuccessScreen(
                order,
                onCopyCode = ::copyPaymentCode,
                onOpenPage = ::openPaymentPage,
                onShopAgain = ::restart,
                onDetail = { findNavController().openOrder(R.id.transactionDetailFragment, order.id.orEmpty()) },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // the buyer's event stream says when the order is paid (or changes otherwise): the payment is shown again
        val events = AppContainer.from(requireContext()).eventRepository
        events.listen(viewLifecycleOwner, object : EventRepository.Listener {
            override fun onTransaction(event: TransactionEvent) {
                if (event.id == viewModel.order.value.id) {
                    viewModel.reload()
                }
            }

            override fun onReconnected() = viewModel.reload()
        })
    }

    companion object {
        /** The new transaction ([BuyerTransaction]) as JSON text. */
        const val ARG_TRANSACTION = "transaction"
    }
}

class OrderSuccessViewModel(placed: BuyerTransaction, transactions: TransactionRepository) : ViewModel() {

    private val _order = MutableStateFlow(placed)

    /** The order as it was placed, or as it was last loaded: a failed load keeps what is shown. */
    val order: StateFlow<BuyerTransaction> = _order.asStateFlow()

    private val loaded = Reloader(viewModelScope) { transactions.getBuyerTransaction(placed.id.orEmpty()) }

    init {
        viewModelScope.launch { loaded.results.collect { result -> result.data?.let { _order.value = it } } }
    }

    fun reload() {
        if (order.value.id != null) {
            loaded.load()
        }
    }
}

/** Scrolls: the payment panel (a QR code and the gateway's steps) can be taller than the screen. */
@Composable
private fun OrderSuccessScreen(
    order: BuyerTransaction,
    onCopyCode: (String) -> Unit,
    onOpenPage: (String) -> Unit,
    onShopAgain: () -> Unit,
    onDetail: () -> Unit,
) = Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 15.dp, vertical = 25.dp),
    Arrangement.Center,
    Alignment.CenterHorizontally,
) {
    val type = MaterialTheme.typography
    AssetImage("order-success.png", null, Modifier.width(187.dp), ContentScale.FillWidth)
    Text(
        stringResource(R.string.checkout_success), Modifier.padding(horizontal = 71.dp, vertical = 15.dp),
        style = type.bodyMedium, fontSize = 14.sp, textAlign = TextAlign.Center,
    )
    SelectionContainer { Text(paymentInfo(order), style = type.bodyMedium, lineHeight = 24.sp, textAlign = TextAlign.Center) }
    PaymentPanel(order, onCopyCode, onOpenPage)
    FlowRow(Modifier.padding(top = 25.dp), Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)) {
        PrimaryButton(stringResource(R.string.checkout_shop_again), onShopAgain, shape = CircleShape)
        SecondaryButton(stringResource(R.string.checkout_view_detail), onDetail, shape = CircleShape)
    }
}

/** Order number, amount and channel (or "already paid"), one per line; the payment panel shows how to pay. */
@Composable
private fun paymentInfo(order: BuyerTransaction): String {
    val lines = mutableListOf<String>()
    if (!order.referenceNumber.isNullOrBlank()) {
        lines += stringResource(R.string.checkout_success_reference, order.referenceNumber.orEmpty())
    }
    if (order.paymentAmount <= 0) {
        lines += stringResource(R.string.checkout_success_paid)
    } else {
        lines += stringResource(R.string.checkout_success_amount, Currency.formatRupiah(order.paymentAmount, 0))
        if (!order.paymentChannelName.isNullOrBlank()) {
            lines += stringResource(R.string.checkout_success_channel, order.paymentChannelName.orEmpty())
        }
    }
    return lines.joinToString("\n")
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun OrderSuccessScreenPreview() = LaukpaukTheme {
    val order = BuyerTransaction().apply {
        referenceNumber = "LP-2026-1"
        paymentAmount = 60000
        paymentChannelName = "BCA Virtual Account"
        paymentCode = "8808 1234 5678"
    }
    OrderSuccessScreen(order, {}, {}, {}, {})
}
