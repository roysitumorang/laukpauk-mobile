package id.laukpauk.ui.recipe

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.HeaderSearchField
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/** The recipe list (`GET buyer/recipes`; a bottom navigation tab). */
@Composable
fun ScreenHost.RecipeRoute() {
    val viewModel = viewModel { RecipeViewModel(container.recipeRepository) }
    val state by viewModel.recipes.state.collectAsStateWithLifecycle()
    val search = rememberTextFieldState(viewModel.query)
    RecipeScreen(
        state,
        onOpen = { open(Screen.RecipeDetail(it.id.orEmpty())) },
        onLink = { openLink(it, R.string.recipe_url_invalid) },
        onRefresh = viewModel.recipes::refresh,
        onLoadMore = viewModel::loadMore,
        header = {
            BuyerHeader(this) {
                HeaderSearchField(search, stringResource(R.string.recipe_search_hint), viewModel::search, it)
            }
        },
    )
    OnEach(viewModel.errors) { info(getString(R.string.recipe_error_title), it) }
}

