package id.laukpauk.data.model.home

import com.squareup.moshi.JsonClass

/**
 * A product tile (the product list, konten items, category products, ListProduk). Only the keys the tiles use
 * are declared; the screens pass lists of these around as JSON text (`productListFragment.products`).
 */
@JsonClass(generateAdapter = true)
open class HomeProduct {
    @JvmField var id: String? = null
    @JvmField var name: String? = null
    @JvmField var photo: String? = null
    @JvmField var productCategoryName: String? = null
    @JvmField var shortDescription: String? = null
    /** Missing = available. */
    @JvmField var stockAvailable: Boolean? = null
    /** Active promos; only "is there any" matters (dynamic: array, or false/"" when none). */
    @JvmField var promo: Any? = null

    val isStockAvailable: Boolean
        get() = stockAvailable ?: true

    val isInActivePromo: Boolean
        get() = (promo as? List<*>)?.isNotEmpty() == true
}
