package id.laukpauk.ui.orders

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.data.model.event.TransactionEvent
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.data.repository.EventRepository
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.util.Environment

/** One transaction (`GET buyer/transactions/:id`). Argument: `transactionId`. */
class TransactionDetailFragment : Fragment() {

    private val transactionId by lazy { requireArguments().getString("transactionId", "") }

    private val viewModel: TransactionDetailViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { TransactionDetailViewModel(c.transactionRepository, transactionId) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val order by viewModel.order.state.collectAsStateWithLifecycle()
            val isSimulating by viewModel.isSimulating.collectAsStateWithLifecycle()
            TransactionDetailScreen(
                order,
                DetailActions(
                    onBack = { findNavController().navigateUp() },
                    onRefresh = viewModel.order::refresh,
                    onInvoice = ::openInvoice,
                    onOrderAgain = { findNavController().openOrder(R.id.repeatOrderFragment, transactionId) },
                    onReceived = viewModel::confirmReceived,
                    onCopyCode = ::copyPaymentCode,
                    onOpenPage = ::openPaymentPage,
                    onSimulate = viewModel::simulatePayment.takeIf { Environment.isDevelopment() },
                ),
                isSimulating,
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.messages.collectWhileStarted(viewLifecycleOwner) { Messages.snack(this, getString(it.text, it.detail)) }
        // the buyer's event stream says when this order changes (paid, processed, shipped, ...)
        val events = AppContainer.from(requireContext()).eventRepository
        events.listen(viewLifecycleOwner, object : EventRepository.Listener {
            override fun onTransaction(event: TransactionEvent) {
                if (event.id == transactionId) {
                    viewModel.order.load()
                }
            }

            override fun onReconnected() = viewModel.order.load()
        })
    }

    private fun openInvoice(order: BuyerTransaction) {
        val args = Bundle().apply {
            putString("transactionId", transactionId)
            putString("referenceNumber", order.referenceNumber.orEmpty())
        }
        findNavController().navigate(R.id.invoiceFragment, args)
    }
}
