package id.laukpauk.ui.recipe

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.data.model.recipe.BuyerRecipe
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import java.util.Locale

/** The recipe detail (`GET buyer/recipes/:id`): photo, description, guides and ingredients. */
@Composable
fun ScreenHost.RecipeDetailRoute(screen: Screen.RecipeDetail) {
    val viewModel = viewModel { RecipeDetailViewModel(container.recipeRepository, screen.id) }
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val shopping by viewModel.shopping.collectAsStateWithLifecycle()
    RecipeDetailScreen(
        detail,
        shopping,
        onLink = { openLink(it, R.string.recipe_url_invalid_detail) },
        onShare = this::share,
        onPickVariant = viewModel::pickVariant,
        onPickQuantity = viewModel::pickQuantity,
        onToggle = viewModel::toggle,
        onShop = viewModel::shop,
        onRefresh = viewModel::refresh,
        header = { BuyerHeader(this) },
    )
    OnEach(viewModel.results) { result ->
        when (result) {
            ShoppingResult.Saved -> {
                container.cartRepository.refreshCartCount()
                cartSnack(getString(R.string.recipe_cart_success))
            }
            is ShoppingResult.Failed -> snack(result.message)
        }
    }
}

private fun ScreenHost.share(recipe: BuyerRecipe) {
    val name = recipe.name.orEmpty().uppercase(Locale.ROOT)
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, getString(R.string.recipe_share_text, name))
        .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.recipe_share_subject, name))
    activity.startActivity(Intent.createChooser(send, null))
}

