package id.laukpauk.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.Loading
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/** The Beranda tab: hero slider, wallet, categories, products, the buyer's histories and konten blocks. */
@Composable
fun ScreenHost.HomePageRoute() {
    val home = viewModel { HomeViewModel(container.homeRepository) }
    val products = viewModel { ProductSectionViewModel(container.homeRepository, container.deliveryRepository) }
    val history = viewModel { HistoryViewModel(container.homeRepository) }
    val giftAlert = viewModel { GiftAlertViewModel(container.giftRepository) }
    val banners by home.banners.state.collectAsStateWithLifecycle()
    val hasAccount by home.isSignedIn.collectAsStateWithLifecycle()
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
                !hasAccount -> WalletState.SignedOut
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
        prices = container.homeRepository::getLowestPrice,
        onWallet = { open(it.screen) },
        onCategory = { openCategory(it) },
        onOpen = { open(Screen.ProductDetail(it.id.orEmpty())) },
        onAllProducts = { open(Screen.AllProducts) },
        onClearRecentlyViewed = history::clearRecentlyViewed,
        onSection = { openSection(it) },
        onBanner = { section, banner -> openBanner(section, banner) },
        onRefresh = {
            home.refresh()
            products.products.load()
            history.reload()
        },
        header = { BuyerHeader(this) },
    )
    if (gifts.isNotEmpty()) {
        GiftAlert(gifts, giftAlert::close)
    }
    OnEach(history.clearFailures) { toast(R.string.home_recently_viewed_clear_failed) }
    LaunchedEffect(Unit) { home.start() }
    LifecycleResumeEffect(Unit) {
        home.checkSignedIn()
        history.reload() // a product viewed, an order completed or a sign-in/out since the page last showed
        onPauseOrDispose {}
    }
}
