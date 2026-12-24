package id.laukpauk.ui.product

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import id.laukpauk.R
import id.laukpauk.data.model.product.BuyerProduct
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AuthGate
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.NavResults
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen

/** One product (`GET buyer/products/:id`), with "Beli" for the chosen unit. Argument: `productId`. */
class ProductDetailFragment : Fragment() {

    private val viewModel: ProductDetailViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        val id = requireArguments().getString("productId", "")
        ViewModelFactory.of { ProductDetailViewModel(c.productRepository, c.cartRepository, id) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val state by viewModel.product.state.collectAsStateWithLifecycle()
            val variantId by viewModel.variantId.collectAsStateWithLifecycle()
            val isAdding by viewModel.isAdding.collectAsStateWithLifecycle()
            ProductDetailScreen(
                state,
                variantId,
                isAdding,
                onChoose = viewModel::choose,
                onBuy = { viewModel.buy(it, AuthGate.isSignedIn(this)) },
                onOpen = ::replaceWith,
                onRefresh = viewModel.product::refresh,
                header = { BuyerHeader(this) },
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.events.collectWhileStarted(viewLifecycleOwner) { event ->
            when (event) {
                ProductDetailEvent.SignIn -> findNavController().navigate(R.id.loginFragment)
                ProductDetailEvent.AddedToCart -> Messages.cartSnack(this, getString(R.string.product_cart_success))
                is ProductDetailEvent.NotAdded ->
                    Messages.snack(this, "${getString(R.string.product_cart_failed)} ${event.reason}".trim())
            }
        }
        NavResults.observe<Boolean>(this, AuthGate.LOGIN_RESULT) { viewModel.onSignedIn(it) }
    }

    /** Another product's detail, in place of this one. */
    private fun replaceWith(product: BuyerProduct) {
        val args = Bundle().apply { putString("productId", product.id) }
        val replace = navOptions { popUpTo(R.id.productDetailFragment) { inclusive = true } }
        findNavController().navigate(R.id.productDetailFragment, args, replace)
    }
}
