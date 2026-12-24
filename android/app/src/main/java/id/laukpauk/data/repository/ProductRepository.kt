package id.laukpauk.data.repository

import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import id.laukpauk.data.model.product.BuyerProduct
import id.laukpauk.data.model.product.ProductResponses
import id.laukpauk.data.remote.ProductApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/** Unit products: the list, detail, prices, "other products" and the data of the unit picker sheet. */
class ProductRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: ProductApi = api(ProductApi::class.java)

    /**
     * Counts a view of the product's detail for "Terakhir dilihat"; only when signed in, and a failure is ignored
     * (the detail doesn't depend on it).
     */
    fun recordView(productId: String) {
        if (authToken().isNotEmpty()) {
            scope.launch { load({ api.view(productId) }) { } }
        }
    }

    /** "Sering dibeli bersamaan" of a cart: the products often bought with [productIds], best first. */
    suspend fun getBoughtTogether(productIds: List<String>): Resource<List<BuyerProduct>> =
        load({ api.boughtTogether(productIds.joinToString(",")) }) { page(it).items }

    /**
     * The first page of `GET buyer/products`; [q] (trimmed, null or blank = no filter) searches, [sortBy] orders (see
     * [ProductApi]).
     */
    suspend fun getBuyerProducts(q: String?, limit: Int, sortBy: String? = null): Resource<Paged<BuyerProduct>> =
        load({ api.buyerProducts(limit, q?.trim()?.takeIf { it.isNotEmpty() }, sortBy) }) { page(it) }

    /** The page at [next] (`data.next` of the previous page). */
    suspend fun getBuyerProductsPage(next: String): Resource<Paged<BuyerProduct>> =
        load({ api.buyerProductsPage(next) }) { page(it) }

    /**
     * `GET buyer/products/:id`: the product with its variants. SUCCESS with null data = an empty answer; a missing
     * product answers 404, i.e. ERROR.
     */
    suspend fun getBuyerProduct(productId: String?): Resource<BuyerProduct> =
        load({ api.buyerProduct(productId.orEmpty()) }) { it?.data }

    companion object {
        /** Products per page of `GET buyer/products` unless a screen asks for another count. */
        const val DEFAULT_LIMIT = 10

        /** Rows and next-page URL of a `GET buyer/products` response (the payload is in `data`). */
        fun page(body: ProductResponses.BuyerProducts?): Paged<BuyerProduct> =
            Paged(body?.data?.rows.orEmpty().filterNotNull(), body?.data?.next)
    }
}
