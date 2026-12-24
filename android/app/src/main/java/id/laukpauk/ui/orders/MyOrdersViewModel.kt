package id.laukpauk.ui.orders

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.R
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.data.repository.PagedList
import id.laukpauk.data.repository.TransactionRepository
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** The tabs of Riwayat Transaksi, with the status each one shows (null: any). */
enum class OrderTab(@StringRes val label: Int, val status: Int?) {
    /** Created today, filtered by [OrderFilter.todayStatus]. */
    TODAY(R.string.orders_tab_today, null),
    ALL(R.string.orders_tab_all, null),
    UNPAID(R.string.orders_tab_unpaid, BuyerTransaction.STATUS_PENDING),
    PAID(R.string.orders_tab_paid, BuyerTransaction.STATUS_PAID),
    PROCESSED(R.string.orders_tab_in_process, BuyerTransaction.STATUS_PROCESSED),
    SHIPPED(R.string.orders_tab_in_transit, BuyerTransaction.STATUS_SHIPPED),
    COMPLETED(R.string.orders_tab_completed, BuyerTransaction.STATUS_COMPLETED),
    CANCELLED(R.string.orders_tab_cancelled, BuyerTransaction.STATUS_CANCELLED),
}

data class OrderFilter(
    val tab: OrderTab = OrderTab.TODAY,
    /** The status chosen under "Hari Ini"; null = all. */
    val todayStatus: Int? = null,
    /** The creation dates of the other tabs. */
    val start: LocalDate? = null,
    val end: LocalDate? = null,
)

/**
 * State of Riwayat Transaksi (`GET buyer/transactions`): the filter and the list, which grows page by page
 * (`data.links.next`).
 */
class MyOrdersViewModel(private val repository: TransactionRepository, initialTab: OrderTab) : ViewModel() {

    private val _filter = MutableStateFlow(OrderFilter(initialTab))
    val filter: StateFlow<OrderFilter> = _filter.asStateFlow()

    private var pages: PagedList<BuyerTransaction>? = null
    val orders = Reloader(viewModelScope) { firstPage(filter.value).also { pages = it }.rows() }

    private val _messages = Channel<Int>(Channel.BUFFERED)

    /** String resources, each told once. */
    val messages: Flow<Int> = _messages.receiveAsFlow()

    fun filter(filter: OrderFilter) {
        if (filter != _filter.value) {
            _filter.value = filter
            orders.load(keepsResult = false)
        }
    }

    private fun firstPage(filter: OrderFilter) = PagedList { next, callback ->
        if (next != null) {
            repository.getBuyerTransactionsPage(next, callback)
        } else if (filter.tab == OrderTab.TODAY) {
            val today = LocalDate.now()
            repository.getBuyerTransactions(filter.todayStatus, dayStart(today), dayEnd(today), callback)
        } else {
            repository.getBuyerTransactions(filter.tab.status, dayStart(filter.start), dayEnd(filter.end), callback)
        }
    }

    /** The next page, when there is one and none is loading. */
    fun loadMore() {
        pages?.loadMore()
    }

    fun confirmReceived(transactionId: String, complaint: String) =
        repository.orderReceived(transactionId, complaint) { result ->
            if (result.isSuccess && result.data == true) {
                orders.load()
            }
            _messages.trySend(receivedMessage(result, complaint))
        }

    companion object {
        /** 00:00:00 of the day in the phone's time zone, as RFC 3339 in UTC (no "+" in the query string). */
        internal fun dayStart(day: LocalDate?): String? = utc(day, LocalTime.MIN)

        /** 23:59:59 of the day. */
        internal fun dayEnd(day: LocalDate?): String? = utc(day, LocalTime.of(23, 59, 59))

        private fun utc(day: LocalDate?, time: LocalTime): String? =
            day?.atTime(time)?.atZone(ZoneId.systemDefault())?.toInstant()?.let { DateTimeFormatter.ISO_INSTANT.format(it) }
    }
}
