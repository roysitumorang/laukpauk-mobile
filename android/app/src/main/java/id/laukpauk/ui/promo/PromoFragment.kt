package id.laukpauk.ui.promo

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
import id.laukpauk.data.model.promotion.BuyerPromotionItem
import id.laukpauk.di.AppContainer
import id.laukpauk.di.ViewModelFactory
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.composeScreen
import id.laukpauk.ui.product.ProductActions

/** The Promo tab: the items of the product promotions running now (`GET buyer/promotions`). */
class PromoFragment : Fragment() {

    private val viewModel: PromoViewModel by viewModels {
        val c = AppContainer.from(requireContext())
        ViewModelFactory.of { PromoViewModel(c.promoRepository) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        composeScreen {
            val state by viewModel.state.collectAsStateWithLifecycle()
            PromoScreen(
                state,
                viewModel.query,
                onSearch = viewModel::search,
                onOpen = ::open,
                onBuy = { ProductActions.buy(this, it.productId, it.productName) },
                onRefresh = viewModel::refresh,
                header = { BuyerHeader(this) },
            )
        }

    private fun open(item: BuyerPromotionItem) {
        val args = Bundle().apply {
            putString(DetailPromoItemFragment.ARG_PROMOTION_ID, item.promotionId)
            putString(DetailPromoItemFragment.ARG_PROMOTION_ITEM_ID, item.id)
        }
        findNavController().navigate(R.id.detailPromoItemFragment, args)
    }
}
