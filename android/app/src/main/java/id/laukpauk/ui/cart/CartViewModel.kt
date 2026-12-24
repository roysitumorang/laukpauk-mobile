package id.laukpauk.ui.cart

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.model.cart.BuyerCart
import id.laukpauk.data.model.cart.BuyerCartItem
import id.laukpauk.data.model.gift.Gift
import id.laukpauk.data.model.product.BuyerProduct
import id.laukpauk.data.repository.CartRepository
import id.laukpauk.data.repository.CheckoutRepository
import id.laukpauk.data.repository.ProductRepository
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A cart line and whether checkout orders it. */
data class CartLine(val item: BuyerCartItem, val isOrdered: Boolean)

data class CartUiState(
    /** Null until the cart was loaded. */
    val lines: List<CartLine>? = null,
    /** The gift the cart reached (it goes with the order). */
    val gift: Gift? = null,
    /** Products often bought with the cart's. */
    val together: List<BuyerProduct> = emptyList(),
    val isRefreshing: Boolean = false,
) {
    private val ordered get() = lines.orEmpty().filter { it.isOrdered }

    /** What the ordered lines cost; checkout needs it above 0. */
    val total: Long get() = ordered.sumOf { it.item.lineTotal() }
    val quantity: Long get() = ordered.sumOf { it.item.quantity }

    /** Out-of-stock lines can't be ordered. */
    val canOrder: Boolean get() = lines.orEmpty().any { it.item.productReadyStock }
    val isAllOrdered: Boolean get() = canOrder && lines.orEmpty().all { it.isOrdered || !it.item.productReadyStock }
}

/** Shown once; [detail] is the text's %1$s. */
data class CartMessage(@StringRes val text: Int, val detail: String = "")

/** State of Keranjang: the buyer's cart (`GET buyer/cart`); every change is saved at once (`POST buyer/cart`). */
class CartViewModel(
    private val repository: CartRepository,
    private val checkout: CheckoutRepository,
    private val products: ProductRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CartUiState())
    val state: StateFlow<CartUiState> = _state.asStateFlow()

    private val cart = Reloader(viewModelScope, repository::buyerCart)

    private var together: Job? = null

    private val _messages = Channel<CartMessage>(Channel.BUFFERED)
    val messages: Flow<CartMessage> = _messages.receiveAsFlow()

    /** Set while the buyer went to Login or the phone confirmation from the Checkout button. */
    var continuesCheckout = false

    init {
        viewModelScope.launch { cart.results.collect(::take) }
    }

    /** Each time the screen is shown. */
    fun load() = cart.load()

    fun refresh() {
        _state.update { it.copy(isRefreshing = true) }
        cart.load()
    }

    private fun take(answer: Resource<BuyerCart>) {
        _state.update { it.copy(isRefreshing = false) }
        if (answer.isSuccess) {
            show(answer.data)
        } else {
            _state.update { it.copy(lines = it.lines.orEmpty()) }
            _messages.trySend(CartMessage(R.string.cart_load_failed))
        }
    }

    private fun show(cart: BuyerCart?) {
        val items = cart?.items.orEmpty().filterNotNull().filter { it.quantity > 0 }
        _state.update { it.copy(lines = lines(items), gift = cart?.gift?.takeIf { items.isNotEmpty() }) }
        loadTogether(items.mapNotNull { it.productId }.distinct())
    }

    private fun lines(items: List<BuyerCartItem>) = items.map { CartLine(it, checkout.isOrdered(it)) }

    private fun loadTogether(productIds: List<String>) {
        together?.cancel()
        if (productIds.isEmpty()) {
            _state.update { it.copy(together = emptyList()) }
            return
        }
        together = viewModelScope.launch {
            val products = products.getBoughtTogether(productIds).data.orEmpty()
            _state.update { it.copy(together = products) }
        }
    }

    // ------------------------------------------------------------------ what is ordered

    fun order(item: BuyerCartItem, isOrdered: Boolean) = order(listOf(item), isOrdered)

    fun orderAll(isOrdered: Boolean) = order(state.value.lines.orEmpty().map { it.item }, isOrdered)

    private fun order(items: List<BuyerCartItem>, isOrdered: Boolean) {
        items.forEach { checkout.setOrdered(it.productVariantId, isOrdered) }
        _state.update { state -> state.copy(lines = state.lines?.let { lines -> lines(lines.map { it.item }) }) }
    }

    // ------------------------------------------------------------------ changes

    /** 0 removes the line. */
    fun setQuantity(item: BuyerCartItem, quantity: Long) =
        save { repository.setVariantQuantity(item.productVariantId, quantity) }

    /** "" removes the note. */
    fun setNote(item: BuyerCartItem, note: String) = save { repository.setVariantNote(item.productVariantId, note) }

    fun clear() = save { repository.clearBuyerCart() }

    /** The saved cart replaces the shown one; a failure shows the backend's reason. */
    private fun save(change: suspend () -> Resource<BuyerCart>) {
        viewModelScope.launch {
            val answer = change()
            if (answer.isSuccess) {
                show(answer.data)
            } else {
                _messages.trySend(CartMessage(R.string.cart_edit_failed, answer.message.orEmpty().trim()))
            }
        }
    }
}
