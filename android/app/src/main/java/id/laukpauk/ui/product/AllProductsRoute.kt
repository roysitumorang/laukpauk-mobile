package id.laukpauk.ui.product

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/** Every product: an endless grid with a name search. */
@Composable
fun ScreenHost.AllProductsRoute() {
    val viewModel = viewModel { AllProductsViewModel(container.productRepository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    AllProductsScreen(
        state,
        onSearch = viewModel::search,
        onClearSearch = viewModel::clearSearch,
        onSort = viewModel::sort,
        onOpen = { open(Screen.ProductDetail(it.id.orEmpty())) },
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        header = { BuyerHeader(this) },
    )
}

