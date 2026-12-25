package id.laukpauk.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.data.repository.HomeRepository
import id.laukpauk.ui.product.ProductSort
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductListUiState(
    /** All products, in the order [shownSort]. */
    val products: List<HomeProduct>,
    /** The name they are filtered by. */
    val query: String = "",
    /** The chosen order; another than [shownSort] while its products load. */
    val sort: ProductSort = ProductSort.DEFAULT,
    val shownSort: ProductSort = ProductSort.DEFAULT,
) {
    val isLoading: Boolean
        get() = sort != shownSort
}

/** State of the product list: the received products and, for a category ([categoryId]), their order. */
class ProductListViewModel(
    products: List<HomeProduct>,
    private val categoryId: String?,
    private val repository: HomeRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ProductListUiState(products))
    val state: StateFlow<ProductListUiState> = _state.asStateFlow()

    private val _sortFailed = Channel<Unit>(Channel.BUFFERED)

    /** The products in the chosen order couldn't be loaded; the last ones stay. */
    val sortFailed: Flow<Unit> = _sortFailed.receiveAsFlow()

    /** The category's products in each order loaded so far. */
    private val sorted = mutableMapOf(ProductSort.DEFAULT to products)
    private var loading: Job? = null

    fun search(text: String) = _state.update { it.copy(query = text.trim()) }

    fun sort(sort: ProductSort) {
        if (sort == state.value.sort) {
            return
        }
        loading?.cancel()
        _state.update { it.copy(sort = sort) }
        loading = viewModelScope.launch {
            val products = sorted[sort] ?: repository.getProductInThisCategory(categoryId, sort.sortBy).data
            if (products == null) {
                _state.update { it.copy(sort = it.shownSort) }
                _sortFailed.send(Unit)
            } else {
                sorted[sort] = products
                _state.update { it.copy(products = products, shownSort = sort) }
            }
        }
    }
}
