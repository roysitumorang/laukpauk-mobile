package id.laukpauk.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.composeScreen

/** Category grid with a name filter; a tap lists the category's products. */
class AllProductCategoriesFragment : Fragment() {

    private val viewModel: AllProductCategoriesViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { AllProductCategoriesViewModel(c.homeRepository) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val state by viewModel.categories.state.collectAsStateWithLifecycle()
            val query by viewModel.query.collectAsStateWithLifecycle()
            AllCategoriesScreen(
                state,
                query,
                onSearch = viewModel::search,
                onOpen = { HomeNav.openCategory(this, it) },
                onRefresh = viewModel.categories::refresh,
                onBack = { findNavController().navigateUp() },
            )
        }
}
