package id.laukpauk.ui.recipe

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/** The recipe list (`GET buyer/recipes`; a bottom navigation tab). */
@Composable
fun ScreenHost.RecipeRoute() {
    val viewModel = viewModel { RecipeViewModel(container.recipeRepository) }
    val state by viewModel.recipes.state.collectAsStateWithLifecycle()
    RecipeScreen(
        state,
        viewModel.query,
        onSearch = viewModel::search,
        onOpen = { open(Screen.RecipeDetail(it.id.orEmpty())) },
        onLink = { openLink(it, R.string.recipe_url_invalid) },
        onRefresh = viewModel.recipes::refresh,
        onLoadMore = viewModel::loadMore,
        header = { BuyerHeader(this) },
    )
    OnEach(viewModel.errors) { info(getString(R.string.recipe_error_title), it) }
}

