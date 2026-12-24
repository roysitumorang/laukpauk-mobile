package id.laukpauk.ui.orders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.ui.common.ChoiceChip
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.OnScrolledToEnd
import id.laukpauk.ui.common.PrimaryButton
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.RefreshableEmptyState
import id.laukpauk.ui.common.SecondaryButton
import id.laukpauk.ui.common.TopBar
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency
import id.laukpauk.util.Dates
import java.time.LocalDate
import java.util.Locale

class OrderActions(
    /** Null: the first screen. */
    val onBack: (() -> Unit)? = null,
    val onFilter: (OrderFilter) -> Unit = {},
    /** True for the first day, false for the last. */
    val onPickDate: (Boolean) -> Unit = {},
    val onOpen: (BuyerTransaction) -> Unit = {},
    val onOrderAgain: (BuyerTransaction) -> Unit = {},
    /** The transaction's ID and the complaint ("" without one). */
    val onReceived: (String, String) -> Unit = { _, _ -> },
    val onRefresh: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
)

/** Status tabs with the status chips (Hari Ini) or a date range, then the orders as cards. */
@Composable
fun MyOrdersScreen(filter: OrderFilter, orders: LoadState<List<BuyerTransaction>>, actions: OrderActions) {
    var receiving by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant)) {
        TopBar(stringResource(R.string.orders_transaction_records), actions.onBack)
        Filter(filter, actions)
        RefreshBox(orders.isLoading && orders.result == null, orders.isRefreshing, actions.onRefresh, Modifier.weight(1f)) {
            val rows = orders.data.orEmpty()
            if (rows.isNotEmpty()) {
                key(filter) {
                    val list = rememberLazyListState()
                    OnScrolledToEnd(list, actions.onLoadMore)
                    LazyColumn(
                        Modifier.fillMaxSize(), list, PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(rows) { order ->
                            OrderCard(
                                order, { actions.onOpen(order) }, { actions.onOrderAgain(order) }, { receiving = order.id },
                            )
                        }
                    }
                }
            } else if (orders.result != null) {
                RefreshableEmptyState(stringResource(R.string.orders_records_empty))
            }
        }
    }
    receiving?.let { id -> ReceiveDialog({ actions.onReceived(id, it) }, { receiving = null }) }
}

@Composable
private fun Filter(filter: OrderFilter, actions: OrderActions) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(bottom = 12.dp)) {
        SecondaryScrollableTabRow(
            filter.tab.ordinal, containerColor = MaterialTheme.colorScheme.surface, edgePadding = 16.dp, divider = {},
        ) {
            for (tab in OrderTab.entries) {
                Tab(
                    tab == filter.tab,
                    { actions.onFilter(filter.copy(tab = tab)) },
                    text = { Text(stringResource(tab.label), style = MaterialTheme.typography.labelLarge, fontSize = 13.sp) },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (filter.tab == OrderTab.TODAY) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(start = 16.dp, top = 8.dp, end = 16.dp),
                Arrangement.spacedBy(8.dp),
            ) {
                for (status in listOf(null) + BuyerTransaction.STATUSES.toList()) {
                    ChoiceChip(
                        if (status == null) stringResource(R.string.orders_status_all) else statusLabel(status),
                        status == filter.todayStatus,
                        { actions.onFilter(filter.copy(todayStatus = status)) },
                    )
                }
            }
        } else {
            DateRange(filter, actions)
        }
    }
}

@Composable
private fun DateRange(filter: OrderFilter, actions: OrderActions) {
    val shape = MaterialTheme.shapes.medium
    Row(
        Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp).fillMaxWidth().height(48.dp)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), shape).padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Day(filter.start, R.string.orders_start_date, { actions.onPickDate(true) }, Modifier.weight(1f))
        Day(filter.end, R.string.orders_end_date, { actions.onPickDate(false) }, Modifier.weight(1f))
        if (filter.start != null || filter.end != null) {
            Icon(
                painterResource(R.drawable.ic_close), stringResource(R.string.orders_clear_dates),
                Modifier.clickable(role = Role.Button) { actions.onFilter(filter.copy(start = null, end = null)) }.size(21.dp),
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Day(day: LocalDate?, hint: Int, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Text(
        day?.toString() ?: stringResource(hint),
        modifier.clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp),
        style = MaterialTheme.typography.bodySmall,
        color = if (day == null) colors.onSurfaceVariant else colors.onSurface,
    )
}

/** Number / ETA, status / total, then the steps with the button of an order that arrived or can be ordered again. */
@Composable
private fun OrderCard(order: BuyerTransaction, onOpen: () -> Unit, onOrderAgain: () -> Unit, onReceived: () -> Unit) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    val isCancelled = order.isCancelled
    Surface(
        onOpen,
        shape = MaterialTheme.shapes.large,
        // greyed, with an outline
        color = if (isCancelled) colors.surfaceVariant else colors.surface,
        border = if (isCancelled) BorderStroke(1.dp, colors.outline) else null,
    ) {
        Column(Modifier.padding(12.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.orders_no_invoice),
                        style = type.labelSmall, fontSize = 10.sp, color = colors.onSurfaceVariant,
                    )
                    Text(order.referenceNumber.orEmpty(), style = type.labelMedium)
                    Text(
                        order.paymentChannelName.orEmpty().uppercase(Locale.ROOT),
                        Modifier.padding(top = 4.dp), style = type.labelSmall, color = colors.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    val time = order.deliveryDatetime
                    val day = Dates.format(time, "EEEE").uppercase(Locale.ROOT)
                    Text(
                        stringResource(R.string.orders_eta_format, day, Dates.format(time, "HH:mm")),
                        style = type.labelSmall, fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        Dates.format(order.createdAt, "d MMMM yyyy HH:mm"),
                        Modifier.padding(top = 2.dp), style = type.labelSmall, fontSize = 10.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.orders_order_status_format, statusLabel(order.displayStatus())),
                    Modifier.weight(1f), style = type.labelSmall, fontWeight = FontWeight.SemiBold,
                    color = if (isCancelled) colors.error else colors.primary,
                )
                Text(
                    Currency.formatRupiah(order.revisedPaymentAmount, 0),
                    style = type.titleLarge, fontWeight = FontWeight.Bold,
                    color = if (isCancelled) colors.onSurfaceVariant else colors.onSurface,
                )
            }
            if (!isCancelled) {
                Row(Modifier.padding(top = 5.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    OrderSteps(order.status, showsLabels = true)
                    val fill = Modifier.weight(1f)
                    val shape = MaterialTheme.shapes.small
                    if (order.canOrderAgain()) {
                        SecondaryButton(stringResource(R.string.orders_order_again), onOrderAgain, fill, shape = shape, isSmall = true)
                    }
                    if (order.canConfirmReceived) {
                        PrimaryButton(stringResource(R.string.orders_received), onReceived, fill, shape = shape, isSmall = true)
                    }
                }
            }
        }
    }
}

internal fun previewOrder(status: Int = BuyerTransaction.STATUS_SHIPPED) = BuyerTransaction().apply {
    id = "1"
    referenceNumber = "LP-2026-1"
    this.status = status
    subStatus = status
    paymentChannelName = "QRIS"
    deliveryDatetime = "2026-11-26T07:00:00+07:00"
    createdAt = "2026-11-25T10:01:00+07:00"
    deliveryStreetAddress = "Jl. Melati 1, Medan"
    shoppingCost = 50000
    deliveryEstimatedCost = 10000
    paymentAmount = 60000
    revisedPaymentAmount = 60000
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun MyOrdersScreenPreview() = LaukpaukTheme {
    val orders = listOf(previewOrder(), previewOrder(BuyerTransaction.STATUS_CANCELLED))
    MyOrdersScreen(OrderFilter(), LoadState(Resource.success(orders), isLoading = false), OrderActions())
}
