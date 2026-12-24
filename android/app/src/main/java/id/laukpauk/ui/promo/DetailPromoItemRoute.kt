package id.laukpauk.ui.promo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.laukpauk.ui.common.BuyerHeader
import id.laukpauk.ui.nav.Screen
import id.laukpauk.ui.nav.ScreenHost
import id.laukpauk.ui.product.buyProduct

/**
 * A product promotion's item: photo, product, the promo price for its unit, the promotion and its note, and "Beli".
 */
@Composable
fun ScreenHost.DetailPromoItemRoute(screen: Screen.PromotionItem) {
    val viewModel = viewModel { DetailPromoItemViewModel(container.promoRepository, screen.promotionId) }
    val state by viewModel.promotion.state.collectAsStateWithLifecycle()
    DetailPromoItemScreen(
        state,
        screen.itemId,
        onBuy = { buyProduct(it.productId) },
        onRefresh = viewModel.promotion::refresh,
        header = { BuyerHeader(this) },
    )
}
