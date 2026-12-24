package id.laukpauk.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.repository.HomeRepository
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * The home page's blocks of the signed-in buyer: "Beli lagi" (`GET buyer/products/buy_again`), "Untuk Anda"
 * (`GET buyer/products/for_you`) and "Terakhir dilihat" (`GET buyer/products/recently_viewed`); all empty when signed
 * out. Reloaded when the home page shows again (a product viewed or an order completed meanwhile) and on
 * pull-to-refresh.
 */
class HistoryViewModel(private val home: HomeRepository) : ViewModel() {

    val buyAgain = Reloader(viewModelScope) { home.getBuyAgain() }
    val forYou = Reloader(viewModelScope) { home.getForYou() }
    val recentlyViewed = Reloader(viewModelScope) { home.getRecentlyViewed() }

    private val _clearFailures = Channel<Unit>(Channel.BUFFERED)

    /** "Hapus" of "Terakhir dilihat" failed. */
    val clearFailures: Flow<Unit> = _clearFailures.receiveAsFlow()

    fun reload() {
        buyAgain.load()
        recentlyViewed.load()
        forYou.load()
    }

    /** Forgets "Terakhir dilihat", then hides the block (or keeps it and reports the failure). */
    fun clearRecentlyViewed() {
        viewModelScope.launch {
            if (home.clearRecentlyViewed().isSuccess) {
                reload()
            } else {
                _clearFailures.trySend(Unit)
            }
        }
    }
}
