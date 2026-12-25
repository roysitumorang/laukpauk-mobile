package id.laukpauk.ui.search

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.data.repository.HomeRepository
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.HeaderSearchField
import id.laukpauk.ui.home.HomeViewModel
import id.laukpauk.ui.home.ProductSectionViewModel
import id.laukpauk.ui.home.openBanner
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/**
 * The product search. While nothing is typed it browses (search history, the first products, the search screen's
 * sections), then it shows the live suggestions. Opening a suggestion replaces this screen.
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
    val term = rememberTextFieldState()
    val field = remember { FocusRequester() }
    var isOpened by rememberSaveable { mutableStateOf(false) }
    SearchScreen(
        term,
        state,
        SearchBrowse(history, product.result?.let { it.data.orEmpty() }, content.data.orEmpty()),
        prices = container.homeRepository::getLowestPrice,
        onTerm = viewModel::setTerm,
        onLoadMore = viewModel::loadMore,
        onOpenResult = { replaceWith(Screen.ProductDetail(it.orEmpty())) },
        onOpenProduct = { open(Screen.ProductDetail(it.orEmpty())) },
        onAllProducts = { open(Screen.AllProducts) },
        onBanner = { section, item -> openBanner(section, item) },
        onRemoveHistory = viewModel::removeHistory,
        onClearHistory = viewModel::clearHistory,
        header = {
            BuyerHeader(this, hasButtons = false) {
                HeaderSearchField(
                    term, stringResource(R.string.home_header_search_hint), viewModel::addHistory, it.focusRequester(field),
                )
            }
        },
    )
    LaunchedEffect(Unit) { sections.content.start() }
    LaunchedEffect(Unit) {
        if (!isOpened) { // the keyboard opens with the screen, but not when coming back to it from a product
            isOpened = true
            field.requestFocus()
        }
    }
    LifecycleResumeEffect(Unit) {
        viewModel.loadHistory() // signed in or out since: the server's or the phone's history
        onPauseOrDispose {}
    }
}
