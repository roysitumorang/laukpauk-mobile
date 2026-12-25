package id.laukpauk.ui.orders

import android.app.DatePickerDialog
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.data.model.event.TransactionEvent
import id.laukpauk.data.repository.EventRepository
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.HeaderSearchField
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.RequireSignIn
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import java.time.LocalDate
import java.time.ZoneId

/** The buyer's transactions. */
@Composable
fun ScreenHost.MyOrdersRoute(screen: Screen.Orders) {
    val viewModel = viewModel {
        val tab = OrderTab.entries.getOrElse(screen.tab) { OrderTab.ALL }
        val day = if (screen.isToday) LocalDate.now() else null
        MyOrdersViewModel(container.transactionRepository, OrderFilter(tab, start = day, end = day))
    }
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val search = rememberTextFieldState(filter.query)
    val orders by viewModel.orders.state.collectAsStateWithLifecycle()
    MyOrdersScreen(
        filter,
        orders,
        OrderActions(
            onFilter = viewModel::filter,
            onPickDate = { pickDate(it, viewModel) },
            onOpen = { open(Screen.OrderDetail(it.id.orEmpty())) },
            onOrderAgain = { open(Screen.RepeatOrder(it.id.orEmpty())) },
            onReceived = viewModel::confirmReceived,
            onRefresh = viewModel.orders::refresh,
            onLoadMore = viewModel::loadMore,
        ),
        header = {
            BuyerHeader(this) {
                HeaderSearchField(search, stringResource(R.string.orders_search_hint), viewModel::search, it)
            }
        },
    )
    OnEach(viewModel.messages) { snack(getString(it)) }
    // the buyer's event stream says when an order changes: the list reloads
    OnOrderEvent { viewModel.orders.load() }
    RequireSignIn { viewModel.orders.start() }
}

private fun ScreenHost.pickDate(isStart: Boolean, viewModel: MyOrdersViewModel) {
    val today = LocalDate.now()
    val dialog = DatePickerDialog(activity, { _, year, month, day ->
        val date = LocalDate.of(year, month + 1, day)
        val filter = viewModel.filter.value
        viewModel.filter(if (isStart) filter.copy(start = date) else filter.copy(end = date))
    }, today.year, today.monthValue - 1, today.dayOfMonth)
    fun millis(year: Int) = LocalDate.of(year, 1, 1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    dialog.datePicker.minDate = millis(2017)
    dialog.datePicker.maxDate = millis(2050)
    dialog.show()
}

/** Runs [action] when the buyer's event stream says that the order with that ID changed; null: any may have. */
@Composable
internal fun ScreenHost.OnOrderEvent(action: (id: String?) -> Unit) {
    val current by rememberUpdatedState(action)
    LifecycleStartEffect(Unit) {
        val listener = object : EventRepository.Listener {
            override fun onTransaction(event: TransactionEvent) = current(event.id)

            override fun onReconnected() = current(null)
        }
        container.eventRepository.add(listener)
        onStopOrDispose { container.eventRepository.remove(listener) }
    }
}
