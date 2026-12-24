package id.laukpauk.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.product.ProductActions

/** A title, a name search and a 2 column grid of products. Arguments: `title` and `products` (JSON text). */
class ProductListFragment : Fragment() {

    private val viewModel: ProductListViewModel by viewModels {
        val api = AppContainer.from(requireContext()).apiClient
        val products: List<HomeProduct?>? = api.fromJson(requireArguments().getString("products"), HomeNav.PRODUCTS)
        ViewModelFactory.of { ProductListViewModel(products.orEmpty().filterNotNull()) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val query by viewModel.query.collectAsStateWithLifecycle()
            ProductListScreen(
                requireArguments().getString("title", ""),
                viewModel.products,
                query,
                AppContainer.from(requireContext()).homeRepository::getLowestPrice,
                onSearch = viewModel::search,
                onOpen = { ProductActions.open(this, it.id) },
                header = { BuyerHeader(this) },
            )
        }
}
