package id.laukpauk.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.repository.HomeRepository
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** All product categories and the name they are filtered by. */
class AllProductCategoriesViewModel(home: HomeRepository) : ViewModel() {

    val categories = Reloader(viewModelScope) { home.getProductCategory() }

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    init {
        categories.start()
    }

    fun search(text: String) {
        _query.value = text
    }
}
