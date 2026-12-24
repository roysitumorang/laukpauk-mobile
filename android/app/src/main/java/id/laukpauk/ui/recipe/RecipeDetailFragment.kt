package id.laukpauk.ui.recipe

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.laukpauk.R
import id.laukpauk.data.model.recipe.BuyerRecipe
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen
import java.util.Locale

/** The recipe detail (`GET buyer/recipes/:id`): photo, description, guides and ingredients. Argument: `recipeId`. */
class RecipeDetailFragment : Fragment() {

    private val viewModel: RecipeDetailViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        val id = requireArguments().getString("recipeId", "")
        ViewModelFactory.of { RecipeDetailViewModel(c.recipeRepository, id) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val detail by viewModel.detail.collectAsStateWithLifecycle()
            val shopping by viewModel.shopping.collectAsStateWithLifecycle()
            RecipeDetailScreen(
                detail,
                shopping,
                onLink = { openLink(it, R.string.recipe_url_invalid_detail) },
                onShare = ::share,
                onPickVariant = viewModel::pickVariant,
                onPickQuantity = viewModel::pickQuantity,
                onToggle = viewModel::toggle,
                onShop = viewModel::shop,
                onRefresh = viewModel::refresh,
                header = { BuyerHeader(this) },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.results.collectWhileStarted(viewLifecycleOwner) { result ->
            when (result) {
                ShoppingResult.Saved -> {
                    AppContainer.from(requireContext()).cartRepository.refreshCartCount()
                    Messages.cartSnack(this, getString(R.string.recipe_cart_success))
                }
                is ShoppingResult.Failed -> Messages.snack(this, result.message)
            }
        }
    }

    private fun share(recipe: BuyerRecipe) {
        val name = recipe.name.orEmpty().uppercase(Locale.ROOT)
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, getString(R.string.recipe_share_text, name))
            .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.recipe_share_subject, name))
        startActivity(Intent.createChooser(send, null))
    }
}
