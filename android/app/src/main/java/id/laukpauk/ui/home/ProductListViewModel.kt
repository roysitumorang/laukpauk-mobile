package id.laukpauk.ui.home

import androidx.lifecycle.ViewModel
import id.laukpauk.data.model.home.HomeProduct
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** State of the product list: the received products and the name they are filtered by. */
class ProductListViewModel(val products: List<HomeProduct>) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    fun search(text: String) {
        _query.value = text.trim()
    }
}
