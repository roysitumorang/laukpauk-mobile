package id.laukpauk.ui.cart

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.data.repository.CheckoutRepository
import id.laukpauk.ui.delivery.askDelivery
import id.laukpauk.ui.nav.OnEach
import id.laukpauk.ui.nav.OnSignedIn
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost

/** Keranjang: the buyer's cart, its changes and the way to checkout. */
@Composable
fun ScreenHost.CartRoute() {
    val viewModel = viewModel {
        CartViewModel(container.cartRepository, container.checkoutRepository, container.productRepository)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CartScreen(
        state,
        CartActions(
            onBack = this::back,
            onRefresh = viewModel::refresh,
            onOpen = { open(Screen.ProductDetail(it.orEmpty())) },
            onOrder = viewModel::order,
            onOrderAll = viewModel::orderAll,
            onQuantity = viewModel::setQuantity,
            onNote = viewModel::setNote,
            onClear = viewModel::clear,
            onShop = this::goHome,
            onCheckout = { checkOut(viewModel) },
        ),
    )
    OnEach(viewModel.messages) { snack(getString(it.text, it.detail)) }
    OnSignedIn { cameBack(viewModel) }
    LaunchedEffect(Unit) { viewModel.load() }
}

private val ScreenHost.isPhoneConfirmed get() = container.session.isMobilePhoneConfirmed

/**
 * Checkout: a signed-out buyer logs in first (Login opens the phone confirmation when needed); a signed-in buyer
 * whose phone is not confirmed confirms it first. Both come back here and continue with the delivery address.
 */
private fun ScreenHost.checkOut(viewModel: CartViewModel) {
    when {
        !CheckoutRepository.hasPositiveTotal(viewModel.state.value.total) ->
            snack(getString(R.string.checkout_insufficient))
        !isSignedIn -> continueAfter(Screen.Login, viewModel)
        !isPhoneConfirmed -> continueAfter(Screen.ConfirmPhone, viewModel)
        else -> openCheckout()
    }
}

private fun ScreenHost.continueAfter(screen: Screen, viewModel: CartViewModel) {
    viewModel.continuesCheckout = true
    open(screen)
}

/** From Login or the phone confirmation: the signed-in buyer's cart, and the next step of the checkout. */
private fun ScreenHost.cameBack(viewModel: CartViewModel) {
    viewModel.load()
    if (viewModel.continuesCheckout) {
        viewModel.continuesCheckout = false
        if (isPhoneConfirmed) {
            openCheckout()
        } else { // "Lewati" on the confirmation screen
            snack(getString(R.string.cart_confirm_phone_first))
        }
    }
}

/** Checkout is where the delivery address and schedule are required: asks for them first. */
private fun ScreenHost.openCheckout() = askDelivery { isSaved -> if (isSaved) open(Screen.Checkout) }

