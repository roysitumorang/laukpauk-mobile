package id.laukpauk.ui.product

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.model.product.BuyerProductVariant
import id.laukpauk.data.repository.CartRepository
import id.laukpauk.data.repository.ProductRepository
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** What the product detail does once. */
sealed interface ProductDetailEvent {
    data object SignIn : ProductDetailEvent
    data object AddedToCart : ProductDetailEvent
    data class NotAdded(val reason: String) : ProductDetailEvent
}

/** State of the product detail (`GET buyer/products/:id`), with "Produk Serupa" in it, and its "Beli". */
class ProductDetailViewModel(
    repository: ProductRepository,
    private val cart: CartRepository,
    private val productId: String,
) : ViewModel() {

    val product = Reloader(viewModelScope) { repository.getBuyerProduct(productId) }

    /** The variant chosen in "Pilihan Satuan" (kept across reloads); null for the first one. */
    private val _variantId = MutableStateFlow<String?>(null)
    val variantId: StateFlow<String?> = _variantId.asStateFlow()

    private val _isAdding = MutableStateFlow(false)
    val isAdding: StateFlow<Boolean> = _isAdding.asStateFlow()

    private val _events = Channel<ProductDetailEvent>(Channel.BUFFERED)
    val events: Flow<ProductDetailEvent> = _events.receiveAsFlow()

    /** The variant "Beli" was tapped for while signed out; added to the cart once the login succeeds. */
    private var pendingVariantId: String? = null

    init {
        product.start()
        repository.recordView(productId) // once per opening of the detail (not on reloads or rotation)
    }

    fun choose(variant: BuyerProductVariant) {
        _variantId.value = variant.id
    }

    /** "Beli": the variant goes to the cart; a signed-out buyer logs in first. */
    fun buy(variant: BuyerProductVariant, isSignedIn: Boolean) {
        val id = variant.id ?: return
        if (isSignedIn) {
            addToCart(id)
        } else {
            pendingVariantId = id
            _events.trySend(ProductDetailEvent.SignIn)
        }
    }

    /** Back from Login after "Beli": adds the variant that was chosen then. */
    fun onSignedIn() {
        val pending = pendingVariantId
        pendingVariantId = null
        if (pending != null) {
            addToCart(pending)
        }
    }

    private fun addToCart(variantId: String) {
        if (isAdding.value) {
            return
        }
        _isAdding.value = true
        viewModelScope.launch {
            val result = cart.addVariant(variantId, 1)
            _isAdding.value = false
            _events.trySend(
                if (result.isSuccess) {
                    ProductDetailEvent.AddedToCart
                } else {
                    ProductDetailEvent.NotAdded(result.message.orEmpty().trim())
                },
            )
        }
    }
}
