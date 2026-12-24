package id.laukpauk.ui.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import id.laukpauk.R
import id.laukpauk.data.repository.HomeRepository
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.home.HomeNav
import id.laukpauk.ui.home.HomeViewModel
import id.laukpauk.ui.home.ProductSectionViewModel
import id.laukpauk.ui.product.ProductActions

/**
 * The full screen search. Unfocused and empty it browses (search history, the first products, the search screen's
 * sections); focused or with text it shows the live suggestions. Opening a suggestion replaces this screen.
 */
class SearchFragment : Fragment() {

    private val container by lazy { AppContainer.from(requireContext()) }

    private val viewModel: SearchViewModel by viewModels {
        val c = container
        ViewModelFactory.of { SearchViewModel(c.searchRepository) }
    }
    private val products: ProductSectionViewModel by viewModels {
        val c = container
        ViewModelFactory.of { ProductSectionViewModel(c.homeRepository, c.deliveryRepository) }
    }
    private val sections: HomeViewModel by viewModels {
        val c = container
        ViewModelFactory.of { HomeViewModel(c.homeRepository, HomeRepository.SCREEN_SEARCH, null) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val history by viewModel.history.collectAsStateWithLifecycle()
            val product by products.product.observeAsState()
            val content by sections.content.observeAsState()
            SearchScreen(
                state,
                SearchBrowse(
                    history,
                    product?.takeIf { !it.isLoading }?.let { it.data.orEmpty() },
                    content?.data.orEmpty(),
                ),
                prices = this.container.homeRepository::getLowestPrice,
                onTerm = viewModel::setTerm,
                onSubmit = viewModel::addHistory,
                onLoadMore = viewModel::loadMore,
                onOpenResult = ::replaceWithProduct,
                onOpenProduct = { ProductActions.open(this, it) },
                onAllProducts = { HomeNav.openAllProducts(this) },
                onBanner = { section, item -> HomeNav.openBanner(this, section, item) },
                onRemoveHistory = viewModel::removeHistory,
                onClearHistory = viewModel::clearHistory,
                onBack = { findNavController().navigateUp() },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        products.start()
        sections.startContent()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadHistory() // signed in or out since: the server's or the phone's history
    }

    /** The search closes, so back from the detail returns to the previous screen. */
    private fun replaceWithProduct(productId: String?) {
        val args = Bundle().apply { putString("productId", productId) }
        val replace = navOptions { popUpTo(R.id.searchFragment) { inclusive = true } }
        findNavController().navigate(R.id.productDetailFragment, args, replace)
    }
}
