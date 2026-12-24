package id.laukpauk.data.model.home

import com.squareup.moshi.JsonClass

/**
 * A product tile (the product list, konten items, category products, ListProduk). Only the keys the tiles use
 * are declared; the screens pass lists of these around as JSON text (`Screen.ProductList`).
 */
@JsonClass(generateAdapter = true)
open class HomeProduct {
    var id: String? = null
    var name: String? = null
    var photo: String? = null
    var productCategoryName: String? = null
    var shortDescription: String? = null
    /** Missing = available. */
    var stockAvailable: Boolean? = null
    /** Active promos; only "is there any" matters (dynamic: array, or false/"" when none). */
    var promo: Any? = null

    val isStockAvailable: Boolean
        get() = stockAvailable ?: true

    val isInActivePromo: Boolean
        get() = (promo as? List<*>)?.isNotEmpty() == true
}
