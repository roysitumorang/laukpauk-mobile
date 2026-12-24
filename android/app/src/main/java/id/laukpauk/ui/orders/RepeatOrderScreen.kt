package id.laukpauk.ui.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.data.model.orders.BuyerTransactionItem
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.RefreshBox
import id.laukpauk.ui.common.RefreshableEmptyState
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.theme.LaukpaukTheme
import id.laukpauk.util.Currency

/** "Pesan Lagi": a past order's items, to put in the cart again. */
@Composable
fun ScreenHost.RepeatOrderRoute(screen: Screen.RepeatOrder) {
    val viewModel = viewModel { RepeatOrderViewModel(container.transactionRepository, container.cartRepository, screen.id) }
    val order by viewModel.order.state.collectAsStateWithLifecycle()
    val isAdding by viewModel.isAdding.collectAsStateWithLifecycle()
    RepeatOrderScreen(order, isAdding, viewModel::addToCart, viewModel.order::refresh) { BuyerHeader(this) }
    OnEach(viewModel.added) { result ->
        when (result) {
            AddedToCart.Failed -> snack(getString(R.string.orders_ro_failed))
            AddedToCart.NoneAvailable -> snack(getString(R.string.orders_ro_none_available))
            is AddedToCart.Added -> {
                val skipped = result.skipped.joinToString()
                    .let { if (it.isEmpty()) "" else " " + getString(R.string.orders_ro_skipped_format, it) }
                cartSnack(getString(R.string.orders_ro_success) + skipped)
            }
        }
    }
}

/** [header], what the screen is for, then the items as they were bought and the button that puts them in the cart. */
@Composable
private fun RepeatOrderScreen(
    state: LoadState<BuyerTransaction>,
    isAdding: Boolean,
    onAdd: () -> Unit,
    onRefresh: () -> Unit,
    header: @Composable () -> Unit,
) {
    val order = state.data
    val items = order?.repeatableItems.orEmpty()
    Column(Modifier.fillMaxSize()) {
        header()
        if (state.result != null) {
            About(order?.referenceNumber.orEmpty())
        }
        Box(Modifier.weight(1f)) {
            RefreshBox(state.isLoading, state.isRefreshing, onRefresh) {
                if (items.isNotEmpty()) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(9.dp).padding(bottom = 80.dp)) {
                        Items(items)
                    }
                } else if (state.result != null) {
                    RefreshableEmptyState(stringResource(R.string.orders_ro_empty))
                }
            }
            if (items.isNotEmpty()) {
                FloatingActionButton(
                    onAdd,
                    Modifier.align(Alignment.BottomEnd).padding(19.dp),
                    CircleShape,
                    MaterialTheme.colorScheme.primary,
                ) {
                    if (isAdding) {
                        CircularProgressIndicator(Modifier.size(17.dp), MaterialTheme.colorScheme.onPrimary, 2.dp)
                    } else {
                        Icon(
                            painterResource(R.drawable.ic_shopping_cart), stringResource(R.string.orders_ro_add),
                            Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun White(modifier: Modifier = Modifier, content: @Composable () -> Unit) = Card(
    modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(5.dp),
) { Column(Modifier.padding(horizontal = 12.dp, vertical = 15.dp), Arrangement.spacedBy(5.dp)) { content() } }

@Composable
private fun About(number: String) = White(Modifier.padding(start = 9.dp, top = 5.dp, end = 9.dp)) {
    val small = MaterialTheme.typography.labelSmall
    Text(stringResource(R.string.orders_repeat_order), style = MaterialTheme.typography.titleSmall)
    Text(stringResource(R.string.orders_transaction_number_format, "#$number"), style = small)
    Text(stringResource(R.string.orders_ro_info), style = small)
    Text(stringResource(R.string.orders_ro_note), style = small, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Each item as bought: name, quantity and unit, the subtotal it cost then, and the buyer's note. */
@Composable
private fun Items(items: List<BuyerTransactionItem>) = White {
    Text(stringResource(R.string.orders_ro_shopping_items), style = MaterialTheme.typography.bodySmall)
    for (item in items) {
        Column(Modifier.padding(vertical = 3.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    stringResource(
                        R.string.orders_ro_item_format, item.productName.orEmpty(), item.quantity, item.stockUnit.orEmpty(),
                    ),
                    Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    Currency.formatRupiah(item.subtotal, 0),
                    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                )
            }
            ItemNote(listOfNotNull(item.buyerNote?.trim()?.ifEmpty { null }))
        }
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun RepeatOrderScreenPreview() = LaukpaukTheme {
    val item = BuyerTransactionItem().apply {
        productVariantId = "v1"
        productName = "Bayam"
        stockUnit = "ikat"
        quantity = 2
        subtotal = 10000
    }
    val order = previewOrder().apply { items = listOf(item) }
    RepeatOrderScreen(LoadState(Resource.success(order), isLoading = false), false, {}, {}) {}
}
