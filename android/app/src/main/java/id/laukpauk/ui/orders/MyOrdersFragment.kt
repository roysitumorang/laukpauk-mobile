package id.laukpauk.ui.orders

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.data.model.event.TransactionEvent
import id.laukpauk.data.repository.EventRepository
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AuthGate
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen
import java.time.LocalDate
import java.time.ZoneId

/** The buyer's transactions. Argument: `transactionStatus` (the first [OrderTab], 0..7). */
class MyOrdersFragment : Fragment() {

    private val viewModel: MyOrdersViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        val tab = OrderTab.entries.getOrElse(requireArguments().getInt("transactionStatus", 0)) { OrderTab.TODAY }
        ViewModelFactory.of { MyOrdersViewModel(c.transactionRepository, tab) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val nav = findNavController()
        val isRoot = nav.previousBackStackEntry == null
        return composeScreen {
            val filter by viewModel.filter.collectAsStateWithLifecycle()
            val orders by viewModel.orders.state.collectAsStateWithLifecycle()
            MyOrdersScreen(
                filter,
                orders,
                OrderActions(
                    onBack = { nav.navigateUp(); Unit }.takeUnless { isRoot },
                    onFilter = viewModel::filter,
                    onPickDate = ::pickDate,
                    onOpen = { nav.openOrder(R.id.transactionDetailFragment, it.id) },
                    onOrderAgain = { nav.openOrder(R.id.repeatOrderFragment, it.id) },
                    onReceived = viewModel::confirmReceived,
                    onRefresh = viewModel.orders::refresh,
                    onLoadMore = viewModel::loadMore,
                ),
            )
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.messages.collectWhileStarted(viewLifecycleOwner) { Messages.snack(this, getString(it)) }
        // the buyer's event stream says when an order changes: the list reloads
        val events = AppContainer.from(requireContext()).eventRepository
        events.listen(viewLifecycleOwner, object : EventRepository.Listener {
            override fun onTransaction(event: TransactionEvent) = viewModel.orders.load()
            override fun onReconnected() = viewModel.orders.load()
        })
        AuthGate.require(this) { viewModel.orders.start() }
    }

    private fun pickDate(isStart: Boolean) {
        val today = LocalDate.now()
        val dialog = DatePickerDialog(requireContext(), { _, year, month, day ->
            val date = LocalDate.of(year, month + 1, day)
            val filter = viewModel.filter.value
            viewModel.filter(if (isStart) filter.copy(start = date) else filter.copy(end = date))
        }, today.year, today.monthValue - 1, today.dayOfMonth)
        fun millis(year: Int) = LocalDate.of(year, 1, 1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        dialog.datePicker.minDate = millis(2017)
        dialog.datePicker.maxDate = millis(2050)
        dialog.show()
    }
}

/** Opens a screen about one transaction. */
internal fun NavController.openOrder(destination: Int, transactionId: String?) =
    navigate(destination, Bundle().apply { putString("transactionId", transactionId) })
