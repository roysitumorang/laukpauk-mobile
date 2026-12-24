package id.laukpauk.ui.product

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.composeScreen

/** Every product: an endless grid with a name search. */
class AllProductsFragment : Fragment() {

    private val viewModel: AllProductsViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { AllProductsViewModel(c.productRepository) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val state by viewModel.state.collectAsStateWithLifecycle()
            AllProductsScreen(
                state,
                onSearch = viewModel::search,
                onClearSearch = viewModel::clearSearch,
                onSort = viewModel::sort,
                onOpen = { ProductActions.open(this, it.id) },
                onRefresh = viewModel::refresh,
                onLoadMore = viewModel::loadMore,
                header = { BuyerHeader(this) },
            )
        }
}
