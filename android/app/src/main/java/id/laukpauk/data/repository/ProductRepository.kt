package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import id.laukpauk.data.model.product.BuyerProduct
import id.laukpauk.data.model.product.LowestPrice
import id.laukpauk.data.model.product.ProductResponses
import id.laukpauk.data.model.product.UnitSheetData
import id.laukpauk.data.remote.ProductApi

/** Unit products: the list, detail, prices, "other products" and the data of the unit picker sheet. */
class ProductRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: ProductApi = api(ProductApi::class.java)

    /**
     * Counts a view of the product's detail for "Terakhir dilihat"; only when signed in, and a failure is ignored
     * (the detail doesn't depend on it).
     */
    fun recordView(productId: String) {
        if (authToken().isNotEmpty()) {
            enqueue(api.view(productId), { null }, ResultCallback<Unit> { })
        }
    }

    /** "Sering dibeli bersamaan" of a cart: the products often bought with [productIds], best first. */
    fun getBoughtTogether(productIds: List<String>, callback: ResultCallback<List<BuyerProduct>>) {
        enqueue(api.boughtTogether(productIds.joinToString(",")), { page(it).items }, callback)
    }

    /** The first page of `GET buyer/products`; [q] (trimmed, null or blank = no filter) searches. */
    fun getBuyerProducts(q: String?, limit: Int, callback: ResultCallback<Paged<BuyerProduct>>) {
        getBuyerProducts(q, null, limit, callback)
    }

    /** As above, in the order [sortBy] (see [ProductApi]). */
    fun getBuyerProducts(q: String?, sortBy: String?, limit: Int, callback: ResultCallback<Paged<BuyerProduct>>) {
        val query = q?.trim()?.takeIf { it.isNotEmpty() }
        enqueue(api.buyerProducts(limit, query, sortBy), { page(it) }, callback)
    }

    /** The page at [next] (`data.next` of the previous page). */
    fun getBuyerProductsPage(next: String, callback: ResultCallback<Paged<BuyerProduct>>) {
        enqueue(api.buyerProductsPage(next), { page(it) }, callback)
    }

    /**
     * `GET buyer/products/:id`: the product with its variants. SUCCESS with null data = an empty answer; a missing
     * product answers 404, i.e. ERROR.
     */
    fun getBuyerProduct(productId: String?): LiveData<Resource<BuyerProduct>> =
        load(api.buyerProduct(productId.orEmpty())) { it?.data }

    /**
     * The tile price of a product for the "Lihat semua" grid: `lowest_selling_price` of `GET buyer/products/:id`;
     * SUCCESS with [LowestPrice.NONE] when the product has no price.
     */
    fun getLowestPrice(productId: String?, callback: ResultCallback<LowestPrice>) {
        enqueue(api.buyerProduct(productId.orEmpty()), { it?.data?.gridPrice() ?: LowestPrice.NONE }, callback)
    }

    /**
     * What the "Pilihan Satuan" sheet shows: the product with its variants (`GET buyer/products/:id`). A failed
     * request leaves the product null. Always SUCCESS.
     */
    fun loadUnitSheetData(productId: String?, callback: ResultCallback<UnitSheetData>) {
        enqueue(api.buyerProduct(productId.orEmpty()), { it?.data }) { r ->
            val data = UnitSheetData()
            data.product = r.data
            callback.onResult(Resource.success(data))
        }
    }

    companion object {
        /** Products per page of `GET buyer/products` unless a screen asks for another count. */
        const val DEFAULT_LIMIT = 10

        /** Rows and next-page URL of a `GET buyer/products` response (the payload is in `data`). */
        @JvmStatic
        fun page(body: ProductResponses.BuyerProducts?): Paged<BuyerProduct> =
            Paged(body?.data?.rows.orEmpty().filterNotNull(), body?.data?.next)
    }
}
