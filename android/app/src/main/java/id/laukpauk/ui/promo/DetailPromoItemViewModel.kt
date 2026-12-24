package id.laukpauk.ui.promo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.repository.PromoRepository
import id.laukpauk.ui.common.Reloader

/** State of the promo detail: the product promotion (`GET buyer/promotions/:id`) with its items. */
class DetailPromoItemViewModel(repository: PromoRepository, promotionId: String) : ViewModel() {

    val promotion = Reloader(viewModelScope) { repository.getPromotion(promotionId) }

    init {
        promotion.start()
    }
}
