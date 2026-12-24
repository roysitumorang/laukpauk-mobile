package id.laukpauk.ui.promo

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
import id.laukpauk.ui.product.ProductActions

/**
 * A product promotion's item: photo, product, the promo price for its unit, the promotion and its note, and "Beli".
 * Arguments: [ARG_PROMOTION_ID], and [ARG_PROMOTION_ITEM_ID] (its first item when missing, e.g. from a banner).
 */
class DetailPromoItemFragment : Fragment() {

    private val viewModel: DetailPromoItemViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        val id = requireArguments().getString(ARG_PROMOTION_ID, "")
        ViewModelFactory.of { DetailPromoItemViewModel(c.promoRepository, id) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val state by viewModel.promotion.state.collectAsStateWithLifecycle()
            DetailPromoItemScreen(
                state,
                requireArguments().getString(ARG_PROMOTION_ITEM_ID),
                onBuy = { ProductActions.buy(this, it.productId.orEmpty(), it.productName.orEmpty()) },
                onRefresh = viewModel.promotion::refresh,
                header = { BuyerHeader(this) },
            )
        }

    companion object {
        const val ARG_PROMOTION_ID = "promotionId"
        const val ARG_PROMOTION_ITEM_ID = "idPromotionItem"
    }
}
