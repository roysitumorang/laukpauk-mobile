package id.laukpauk.ui.promo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.model.promotion.BuyerPromotionItem
import id.laukpauk.data.repository.PromoRepository
import id.laukpauk.ui.common.LoadState
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** [load] has every running promotion's items; [visible] those whose product name contains the searched text. */
data class PromoUiState(
    val load: LoadState<List<BuyerPromotionItem>> = LoadState(),
    val visible: List<BuyerPromotionItem> = emptyList(),
)

/** State of the Promo screen: the items of the running product promotions and the search filter. */
class PromoViewModel(repository: PromoRepository) : ViewModel() {

    private val items = Reloader(viewModelScope) { repository.getPromotionItems() }
    private val _query = MutableStateFlow("")

    /** The text last searched for. */
    val query: String
        get() = _query.value

    val state: StateFlow<PromoUiState> = combine(items.state, _query) { load, query ->
        PromoUiState(load, load.data.orEmpty().filter { it.productName.orEmpty().contains(query, ignoreCase = true) })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PromoUiState())

    init {
        items.start()
    }

    fun search(text: String) {
        _query.value = text.trim()
    }

    fun refresh() = items.refresh()
}
