package id.laukpauk.ui.recipe

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import id.laukpauk.R
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen

/** The recipe list (`GET buyer/recipes`; a bottom navigation tab). */
class RecipeFragment : Fragment() {

    private val viewModel: RecipeViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { RecipeViewModel(c.recipeRepository) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val state by viewModel.recipes.state.collectAsStateWithLifecycle()
            RecipeScreen(
                state,
                viewModel.query,
                onSearch = viewModel::search,
                onOpen = { recipe ->
                    val args = Bundle().apply { putString("recipeId", recipe.id) }
                    findNavController().navigate(R.id.recipeDetailFragment, args)
                },
                onLink = { openLink(it, R.string.recipe_url_invalid) },
                onRefresh = viewModel.recipes::refresh,
                onLoadMore = viewModel::loadMore,
                header = { BuyerHeader(this) },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.errors.collectWhileStarted(viewLifecycleOwner) {
            Messages.info(this, getString(R.string.recipe_error_title), it, null)
        }
    }
}
