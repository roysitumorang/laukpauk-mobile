package id.laukpauk.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.laukpauk.data.repository.HomeRepository
import id.laukpauk.ui.common.Reloader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * State of the home page besides the products: hero banners, categories, wallet summary and konten blocks. The search
 * screen uses only its [content].
 *
 * @param contentScreen the screen whose sections to show
 * @param itemLimit items per section (null = all)
 */
class HomeViewModel(
    private val home: HomeRepository,
    contentScreen: Int = HomeRepository.SCREEN_HOME,
    itemLimit: Int? = 8,
) : ViewModel() {

    val banners = Reloader(viewModelScope) { home.getBanner() }
    val categories = Reloader(viewModelScope) { home.getProductCategory() }
    val content = Reloader(viewModelScope) { home.getContents(contentScreen, itemLimit) }

    /** Dompet / voucher / poin; only loaded while [isSignedIn]. */
    val wallet = Reloader(viewModelScope) { home.getWallet() }

    private val _isSignedIn = MutableStateFlow(false)
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    private var isStarted = false

    /** First open: loads everything once (a rotation keeps the loaded data). */
    fun start() {
        if (!isStarted) {
            isStarted = true
            home.clearPriceCache()
            banners.load()
            categories.load()
            content.load()
            loadWallet()
        }
    }

    /** Pull-to-refresh. */
    fun refresh() {
        home.clearPriceCache()
        banners.refresh()
        content.load()
        loadWallet()
    }

    /** The user may have signed in or out meanwhile: reload the wallet when that changed. */
    fun checkSignedIn() {
        if (isStarted && home.isLoggedIn != isSignedIn.value) {
            loadWallet()
        }
    }

    private fun loadWallet() {
        _isSignedIn.value = home.isLoggedIn
        if (home.isLoggedIn) {
            wallet.load()
        }
    }
}
