package id.laukpauk.ui.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.data.model.orders.BuyerTransactionItem
import id.laukpauk.data.repository.CartRepository
import id.laukpauk.data.repository.TransactionRepository
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** What "Masukkan ke keranjang" did. */
sealed interface AddedToCart {
    data object Failed : AddedToCart

    /** Everything is gone or out of stock. */
    data object NoneAvailable : AddedToCart

    /** Saved, without the items named [skipped], which are not available any more. */
    data class Added(val skipped: List<String>) : AddedToCart
}

/** The items that can be bought again: those with a variant. */
internal val BuyerTransaction.repeatableItems: List<BuyerTransactionItem>
    get() = items.orEmpty().filterNotNull().filter { it.productVariantId != null && it.quantity > 0 }

/**
 * State of Repeat Order: the old transaction (`GET buyer/transactions/:id`), and adding its items to the cart
 * (`POST buyer/cart`).
 */
class RepeatOrderViewModel(
    transactions: TransactionRepository,
    private val cart: CartRepository,
    transactionId: String,
) : ViewModel() {

    val order = Reloader(viewModelScope) { transactions.getBuyerTransaction(transactionId) }.apply { start() }

    private val _isAdding = MutableStateFlow(false)
    val isAdding: StateFlow<Boolean> = _isAdding.asStateFlow()

    private val _added = Channel<AddedToCart>(Channel.BUFFERED)
    val added: Flow<AddedToCart> = _added.receiveAsFlow()

    /**
     * Adds every item of the transaction to the cart, its quantity on top of what is already there and its note; items
     * that are gone or out of stock are left out (`skip_unavailable`).
     */
    fun addToCart() {
        val variants = order.state.value.data?.repeatableItems.orEmpty().groupBy { it.productVariantId.orEmpty() }
        if (variants.isEmpty() || isAdding.value) {
            return
        }
        val quantities = variants.mapValues { (_, items) -> items.sumOf { it.quantity } }
        val notes = variants.mapValues { (_, items) -> items.mapNotNull { it.buyerNote?.trim()?.ifEmpty { null } }.lastOrNull() }
            .filterValues { it != null }
        _isAdding.value = true
        viewModelScope.launch {
            val result = cart.addAvailableVariants(quantities, notes)
            _isAdding.value = false
            val skipped = result.data?.skippedProductVariantIds.orEmpty().mapNotNull { variants[it] }
            _added.trySend(
                when {
                    !result.isSuccess -> AddedToCart.Failed
                    skipped.size >= variants.size -> AddedToCart.NoneAvailable
                    else -> AddedToCart.Added(
                        skipped.map { it.last().productName.orEmpty() }.filter { it.isNotEmpty() }.distinct(),
                    )
                },
            )
        }
    }
}
