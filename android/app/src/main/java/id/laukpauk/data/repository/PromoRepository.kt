package id.laukpauk.data.repository

import id.laukpauk.data.Resource
import id.laukpauk.data.model.promotion.BuyerPromotion
import id.laukpauk.data.model.promotion.BuyerPromotionItem
import id.laukpauk.data.remote.PromoApi
import kotlinx.coroutines.flow.filterNotNull

/** The Promo tab: the product promotions running now (`GET buyer/promotions`) and one of them. */
class PromoRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: PromoApi = api(PromoApi::class.java)

    /** Every item of the running product promotions, for the Promo grid, each with its promotion's name. */
    suspend fun getPromotionItems(): Resource<List<BuyerPromotionItem>> = load({ api.promotions() }) { items(it?.data) }

    /** One product promotion with its items; SUCCESS with null data when it has ended or doesn't exist. */
    suspend fun getPromotion(id: String): Resource<BuyerPromotion> =
        load({ api.promotion(id) }) { body -> body?.data?.takeIf { it.promotionType == BuyerPromotion.TYPE_PRODUCT } }

    companion object {
        internal fun items(promotions: List<BuyerPromotion?>?): List<BuyerPromotionItem> =
            promotions.orEmpty().flatMap { promotion ->
                promotion?.items.orEmpty().filterNotNull().onEach { it.promotionName = promotion?.name }
            }
    }
}
