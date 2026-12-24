package id.laukpauk.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.data.repository.HomeRepository
import id.laukpauk.ui.home.HomeViewModel
import id.laukpauk.ui.home.ProductSectionViewModel
import id.laukpauk.ui.home.openBanner
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/**
 * The full screen search. Unfocused and empty it browses (search history, the first products, the search screen's
 * sections); focused or with text it shows the live suggestions. Opening a suggestion replaces this screen.
 */
@Composable
fun ScreenHost.SearchRoute() {
    val viewModel = viewModel { SearchViewModel(container.searchRepository) }
    val products = viewModel { ProductSectionViewModel(container.homeRepository, container.deliveryRepository) }
    val sections = viewModel { HomeViewModel(container.homeRepository, HomeRepository.SCREEN_SEARCH, itemLimit = null) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val product by products.products.state.collectAsStateWithLifecycle()
    val content by sections.content.state.collectAsStateWithLifecycle()
    SearchScreen(
        state,
        SearchBrowse(history, product.result?.let { it.data.orEmpty() }, content.data.orEmpty()),
        prices = container.homeRepository::getLowestPrice,
        onTerm = viewModel::setTerm,
        onSubmit = viewModel::addHistory,
        onLoadMore = viewModel::loadMore,
        onOpenResult = { replaceWith(Screen.ProductDetail(it.orEmpty())) },
        onOpenProduct = { open(Screen.ProductDetail(it.orEmpty())) },
        onAllProducts = { open(Screen.AllProducts) },
        onBanner = { section, item -> openBanner(section, item) },
        onRemoveHistory = viewModel::removeHistory,
        onClearHistory = viewModel::clearHistory,
        onBack = this::back,
    )
    LaunchedEffect(Unit) { sections.content.start() }
    LifecycleResumeEffect(Unit) {
        viewModel.loadHistory() // signed in or out since: the server's or the phone's history
        onPauseOrDispose {}
    }
}
