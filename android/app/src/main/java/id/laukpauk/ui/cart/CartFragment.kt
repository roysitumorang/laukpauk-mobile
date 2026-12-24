package id.laukpauk.ui.cart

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
import id.laukpauk.data.repository.CheckoutRepository
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.AuthGate
import id.laukpauk.ui.common.Messages
import id.laukpauk.ui.common.NavResults
import id.laukpauk.ui.common.collectWhileStarted
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.delivery.DeliveryFlow
import id.laukpauk.ui.product.ProductActions

/** Keranjang: the buyer's cart, its changes and the way to checkout. */
class CartFragment : Fragment() {

    private val viewModel: CartViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { CartViewModel(c.cartRepository, c.checkoutRepository, c.productRepository) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val state by viewModel.state.collectAsStateWithLifecycle()
            CartScreen(
                state,
                CartActions(
                    onBack = { findNavController().navigateUp() },
                    onRefresh = viewModel::refresh,
                    onOpen = { ProductActions.open(this, it) },
                    onOrder = viewModel::order,
                    onOrderAll = viewModel::orderAll,
                    onQuantity = viewModel::setQuantity,
                    onNote = viewModel::setNote,
                    onClear = viewModel::clear,
                    onShop = ::openHome,
                    onCheckout = ::checkOut,
                ),
            )
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel.messages.collectWhileStarted(viewLifecycleOwner) { Messages.snack(this, getString(it.text, it.detail)) }
        NavResults.observe<Boolean>(this, AuthGate.LOGIN_RESULT) { if (it) cameBack() }
        viewModel.load()
    }

    private fun openHome() {
        val nav = findNavController()
        if (!nav.popBackStack(R.id.homePageFragment, false)) {
            nav.navigate(R.id.homePageFragment)
        }
    }

    private val isPhoneConfirmed get() = AppContainer.from(requireContext()).session.isMobilePhoneConfirmed

    /**
     * Checkout: a signed-out buyer logs in first (Login opens the phone confirmation when needed); a signed-in buyer
     * whose phone is not confirmed confirms it first. Both come back here and continue with the delivery address.
     */
    private fun checkOut() {
        when {
            !CheckoutRepository.hasPositiveTotal(viewModel.state.value.total) ->
                Messages.snack(this, getString(R.string.checkout_insufficient))
            !AuthGate.isSignedIn(this) -> continueAfter(R.id.loginFragment)
            !isPhoneConfirmed -> continueAfter(R.id.registrationOtpFragment)
            else -> openCheckout()
        }
    }

    private fun continueAfter(destination: Int) {
        viewModel.continuesCheckout = true
        findNavController().navigate(destination)
    }

    /** From Login or the phone confirmation: the signed-in buyer's cart, and the next step of the checkout. */
    private fun cameBack() {
        viewModel.load()
        if (viewModel.continuesCheckout) {
            viewModel.continuesCheckout = false
            if (isPhoneConfirmed) {
                openCheckout()
            } else { // "Lewati" on the confirmation screen
                Messages.snack(this, getString(R.string.cart_confirm_phone_first))
            }
        }
    }

    /** Checkout is where the delivery address and schedule are required: asks for them first. */
    private fun openCheckout() = DeliveryFlow.ensureForCheckout(this) { findNavController().navigate(R.id.checkoutFragment) }
}
