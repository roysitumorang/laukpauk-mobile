package id.laukpauk.ui.product

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.OnSignedIn
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.orders.AddedToCart

/** One product (`GET buyer/products/:id`), with "Beli" for the chosen unit. */
@Composable
fun ScreenHost.ProductDetailRoute(screen: Screen.ProductDetail) {
    val viewModel = viewModel { ProductDetailViewModel(container.productRepository, container.cartRepository, screen.id) }
    val state by viewModel.product.state.collectAsStateWithLifecycle()
    val variantId by viewModel.variantId.collectAsStateWithLifecycle()
    val isAdding by viewModel.isAdding.collectAsStateWithLifecycle()
    ProductDetailScreen(
        state,
        variantId,
        isAdding,
        onChoose = viewModel::choose,
        onBuy = { viewModel.buy(it, isSignedIn) },
        onOpen = { replaceWith(Screen.ProductDetail(it.id.orEmpty())) },
        onRefresh = viewModel.product::refresh,
        header = { BuyerHeader(this) },
    )
    OnEach(viewModel.events) { event ->
        when (event) {
            ProductDetailEvent.SignIn -> open(Screen.Login)
            ProductDetailEvent.AddedToCart -> cartSnack(getString(R.string.product_cart_success))
            is ProductDetailEvent.NotAdded ->
                snack("${getString(R.string.product_cart_failed)} ${event.reason}".trim())
        }
    }
    OnSignedIn(viewModel::onSignedIn)
}
