package id.laukpauk.ui.product

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.R
import id.laukpauk.data.Paged
import id.laukpauk.data.model.product.BuyerProduct
import id.laukpauk.data.repository.ProductRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** An order of the products: the backend's `sort_by` ([DEFAULT]: relevance, familiar products first). */
enum class ProductSort(val sortBy: String?, @StringRes val label: Int) {
    DEFAULT(null, R.string.product_sort_default),
    POPULAR("orders_30_days:desc", R.string.product_sort_popular),
    CHEAPEST("lowest_selling_price:asc", R.string.product_sort_cheapest),
    NEWEST("id:desc", R.string.product_sort_newest),
}

data class AllProductsUiState(
    val products: List<BuyerProduct> = emptyList(),
    val sort: ProductSort = ProductSort.DEFAULT,
    /** [products] are those of a search. */
    val isSearch: Boolean = false,
    /** Something was loaded, so an empty list means that there are no products. */
    val isLoaded: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
)

/**
 * State of the product grid: `GET buyer/products` pages of [ProductRepository.DEFAULT_LIMIT], the next page loaded from
 * `data.next`, and the name search (`q`) with its own pages.
 */
class AllProductsViewModel(private val repository: ProductRepository) : ViewModel() {

    private val _state = MutableStateFlow(AllProductsUiState())
    val state: StateFlow<AllProductsUiState> = _state.asStateFlow()

    /** The unfiltered list loaded so far and the URL of its next page (null = all loaded). */
    private var all = Paged.empty<BuyerProduct>()

    /** The search: its term (null = not searching) and the URL of its next page. */
    private var search: String? = null
    private var searchNext: String? = null

    /** The unfiltered list must load again once the search is cleared (the order changed while searching). */
    private var isAllStale = false

    /** The list, search or page being loaded; a newer one replaces it. */
    private var loading: Job? = null

    init {
        loadFirstPage()
    }

    private fun load(term: String?, take: (Paged<BuyerProduct>) -> Unit) {
        loading?.cancel()
        _state.update { it.copy(isLoadingMore = false) }
        loading = viewModelScope.launch {
            val sortBy = state.value.sort.sortBy
            take(repository.getBuyerProducts(term, ProductRepository.DEFAULT_LIMIT, sortBy).data ?: Paged.empty())
        }
    }

    private fun loadFirstPage() = load(null) { page ->
        all = page
        _state.update {
            it.copy(products = page.items, isSearch = false, isLoaded = true, isRefreshing = false)
        }
    }

    /** Another order chosen: the list (and the search, when searching) loads again from its first page. */
    fun sort(sort: ProductSort) {
        if (sort == state.value.sort) {
            return
        }
        _state.update { it.copy(sort = sort) }
        all = Paged.empty()
        val term = search
        if (term != null) {
            // one request at a time (a newer one drops the older's answer): the unfiltered list reloads when the
            // search is cleared
            isAllStale = true
            search(term)
        } else {
            loadFirstPage()
        }
    }

    /** Pull-to-refresh: reloads the first page of all products. */
    fun refresh() {
        isAllStale = false
        search = null
        _state.update { it.copy(isRefreshing = true) }
        loadFirstPage()
    }

    /** Search submitted; a blank one shows all products again. */
    fun search(text: String) {
        val term = text.trim()
        if (term.isEmpty()) {
            clearSearch()
            return
        }
        load(term) { page ->
            search = term
            searchNext = page.next
            _state.update {
                it.copy(products = page.items, isSearch = true, isLoaded = true, isRefreshing = false)
            }
        }
    }

    fun clearSearch() {
        loading?.cancel()
        search = null
        _state.update { it.copy(products = all.items, isSearch = false, isRefreshing = false, isLoadingMore = false) }
        if (isAllStale || !state.value.isLoaded) {
            isAllStale = false
            loadFirstPage()
        }
    }

    /** The grid reached its end: loads the next page (of the search when searching). */
    fun loadMore() {
        val isSearch = search != null
        val next = (if (isSearch) searchNext else all.next) ?: return
        if (state.value.isLoadingMore) {
            return
        }
        _state.update { it.copy(isLoadingMore = true) }
        loading = viewModelScope.launch {
            val result = repository.getBuyerProductsPage(next)
            _state.update { it.copy(isLoadingMore = false) }
            val page = result.data ?: return@launch // keep the URL: the end of the grid asks again
            if (isSearch) {
                searchNext = page.next
            } else {
                all = Paged(all.items + page.items, page.next)
            }
            _state.update { it.copy(products = it.products + page.items) }
        }
    }
}
