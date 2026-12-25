package id.laukpauk.ui.promo

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.R
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.common.HeaderSearchField
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.product.buyProduct

/** The Promo tab: the items of the product promotions running now (`GET buyer/promotions`). */
@Composable
fun ScreenHost.PromoRoute() {
    val viewModel = viewModel { PromoViewModel(container.promoRepository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val search = rememberTextFieldState(viewModel.query)
    PromoScreen(
        state,
        onOpen = { open(Screen.PromotionItem(it.promotionId.orEmpty(), it.id)) },
        onBuy = { buyProduct(it.productId) },
        onRefresh = viewModel::refresh,
        header = {
            BuyerHeader(this) {
                HeaderSearchField(search, stringResource(R.string.promo_search_hint), viewModel::search, it)
            }
        },
    )
}
