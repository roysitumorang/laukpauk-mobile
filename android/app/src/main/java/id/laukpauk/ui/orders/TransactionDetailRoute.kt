package id.laukpauk.ui.orders

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.util.Environment

/** One transaction (`GET buyer/transactions/:id`). */
@Composable
fun ScreenHost.TransactionDetailRoute(screen: Screen.OrderDetail) {
    val viewModel = viewModel { TransactionDetailViewModel(container.transactionRepository, screen.id) }
    val order by viewModel.order.state.collectAsStateWithLifecycle()
    val isSimulating by viewModel.isSimulating.collectAsStateWithLifecycle()
    TransactionDetailScreen(
        order,
        DetailActions(
            onBack = this::back,
            onRefresh = viewModel.order::refresh,
            onInvoice = { open(Screen.Invoice(screen.id, it.referenceNumber.orEmpty())) },
            onOrderAgain = { open(Screen.RepeatOrder(screen.id)) },
            onReceived = viewModel::confirmReceived,
            onCopyCode = this::copyPaymentCode,
            onOpenPage = this::openPaymentPage,
            onSimulate = viewModel::simulatePayment.takeIf { Environment.isDevelopment() },
        ),
        isSimulating,
    )
    OnEach(viewModel.messages) { snack(getString(it.text, it.detail)) }
    // the buyer's event stream says when this order changes (paid, processed, shipped, ...)
    OnOrderEvent { id ->
        if (id == null || id == screen.id) {
            viewModel.order.load()
        }
    }
}
