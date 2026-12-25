package id.laukpauk.ui.home

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.HeaderSearchField
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.nav.extra
import kotlinx.coroutines.flow.filterNotNull

/** A title, a name search, the order (of a category) and a 2 column grid of products. Opened with the products as JSON text. */
@Composable
fun ScreenHost.ProductListRoute(screen: Screen.ProductList) {
    val viewModel = viewModel {
        val api = container.apiClient
        val products: List<HomeProduct?>? = api.fromJson(entry.extra, PRODUCTS)
        ProductListViewModel(products.orEmpty().filterNotNull(), screen.categoryId, container.homeRepository)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val search = rememberTextFieldState(state.query)
    val failed = stringResource(R.string.home_sort_failed)
    OnEach(viewModel.sortFailed) { snack(failed) }
    ProductListScreen(
        screen.title,
        state,
        container.homeRepository::getLowestPrice,
        onSort = if (screen.categoryId == null) null else viewModel::sort,
        onOpen = { open(Screen.ProductDetail(it.id.orEmpty())) },
        header = {
            BuyerHeader(this) {
                HeaderSearchField(search, stringResource(R.string.home_list_search_hint, screen.title), viewModel::search, it)
            }
        },
    )
}

