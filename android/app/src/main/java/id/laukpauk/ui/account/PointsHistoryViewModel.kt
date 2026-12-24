package id.laukpauk.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.model.account.BuyerPoint
import id.laukpauk.data.repository.UserRepository

/** Histori Poin: the points history (`GET buyer/points`) in tabs Semua / Referral / Belanja. */
class PointsHistoryViewModel(repository: UserRepository) : ViewModel() {

    val history = History(viewModelScope) { tab, next -> repository.getPoints(TAB_TYPES[tab], next) }

    private companion object {
        val TAB_TYPES = listOf(null, BuyerPoint.TYPE_REFERRAL, BuyerPoint.TYPE_SHOPPING)
    }
}
