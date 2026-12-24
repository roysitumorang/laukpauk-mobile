package id.laukpauk.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.product.ProductActions

/** The Beranda tab: hero slider, wallet, categories, products, the buyer's histories and konten blocks. */
class HomePageFragment : Fragment() {

    private val container by lazy { AppContainer.from(requireContext()) }

    private val home: HomeViewModel by viewModels {
        val c = container
        ViewModelFactory.of { HomeViewModel(c.homeRepository) }
    }
    private val products: ProductSectionViewModel by viewModels {
        val c = container
        ViewModelFactory.of { ProductSectionViewModel(c.homeRepository, c.deliveryRepository) }
    }
    private val history: HistoryViewModel by viewModels {
        val c = container
        ViewModelFactory.of { HistoryViewModel(c.homeRepository) }
    }
    private val giftAlert: GiftAlertViewModel by viewModels {
        val c = container
        ViewModelFactory.of { GiftAlertViewModel(c.giftRepository) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val banners by home.banners.state.collectAsStateWithLifecycle()
            val isSignedIn by home.isSignedIn.collectAsStateWithLifecycle()
            val wallet by home.wallet.state.collectAsStateWithLifecycle()
            val categories by home.categories.state.collectAsStateWithLifecycle()
            val product by products.products.state.collectAsStateWithLifecycle()
            val buyAgain by history.buyAgain.state.collectAsStateWithLifecycle()
            val forYou by history.forYou.state.collectAsStateWithLifecycle()
            val recentlyViewed by history.recentlyViewed.state.collectAsStateWithLifecycle()
            val sections by home.content.state.collectAsStateWithLifecycle()
            val gifts by giftAlert.gifts.collectAsStateWithLifecycle()
            HomeScreen(
                HomeUiState(
                    banners = banners.result?.let { it.data.orEmpty() },
                    wallet = when {
                        !isSignedIn -> WalletState.SignedOut
                        wallet.isLoading -> WalletState.Loading
                        else -> wallet.data?.let { WalletState.Loaded(it) } ?: WalletState.Loading
                    },
                    categories = categories.data.orEmpty(),
                    buyAgain = buyAgain.data.orEmpty(),
                    forYou = forYou.data.orEmpty(),
                    products = product.result?.let { it.data.orEmpty() },
                    recentlyViewed = recentlyViewed.data.orEmpty(),
                    sections = sections.result?.let { it.data.orEmpty() },
                    isRefreshing = banners.isRefreshing,
                ),
                prices = this.container.homeRepository::getLowestPrice,
                onWallet = { findNavController().navigate(it.destination) },
                onCategory = { HomeNav.openCategory(this, it) },
                onOpen = { ProductActions.open(this, it.id) },
                onAllProducts = { HomeNav.openAllProducts(this) },
                onClearRecentlyViewed = history::clearRecentlyViewed,
                onSection = { HomeNav.openSection(this, it) },
                onBanner = { section, banner -> HomeNav.openBanner(this, section, banner) },
                onRefresh = ::refresh,
                header = { BuyerHeader(this) },
            )
            if (gifts.isNotEmpty()) {
                GiftAlert(gifts, giftAlert::close)
            }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        history.clearFailures.collectWhileStarted(viewLifecycleOwner) {
            Toast.makeText(requireContext(), R.string.home_recently_viewed_clear_failed, Toast.LENGTH_SHORT).show()
        }
        home.start()
    }

    override fun onResume() {
        super.onResume()
        home.checkSignedIn()
        history.reload() // a product viewed, an order completed or a sign-in/out since the page last showed
    }

    private fun refresh() {
        home.refresh()
        products.products.load()
        history.reload()
    }
}
