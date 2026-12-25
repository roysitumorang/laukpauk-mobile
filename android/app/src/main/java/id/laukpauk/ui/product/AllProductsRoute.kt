package id.laukpauk.ui.product

import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.HeaderSearchField
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/** Every product: an endless grid with a name search. */
@Composable
fun ScreenHost.AllProductsRoute() {
    val viewModel = viewModel { AllProductsViewModel(container.productRepository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val search = rememberTextFieldState()
    AllProductsScreen(
        state,
        onSort = viewModel::sort,
        onOpen = { open(Screen.ProductDetail(it.id.orEmpty())) },
        onRefresh = {
            search.clearText() // it shows all products again
            viewModel.refresh()
        },
        onLoadMore = viewModel::loadMore,
        header = {
            BuyerHeader(this) {
                HeaderSearchField(search, stringResource(R.string.home_header_search_hint), viewModel::search, it)
            }
        },
    )
}

