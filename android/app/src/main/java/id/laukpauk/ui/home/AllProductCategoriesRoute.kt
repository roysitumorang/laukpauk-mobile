package id.laukpauk.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.ui.nav.ScreenHost

/** Category grid with a name filter; a tap lists the category's products. */
@Composable
fun ScreenHost.AllProductCategoriesRoute() {
    val viewModel = viewModel { AllProductCategoriesViewModel(container.homeRepository) }
    val state by viewModel.categories.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    AllCategoriesScreen(
        state,
        query,
        onSearch = viewModel::search,
        onOpen = { openCategory(it) },
        onRefresh = viewModel.categories::refresh,
        onBack = this::back,
    )
}

