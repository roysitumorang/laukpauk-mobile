package id.laukpauk.data.model.search

import com.squareup.moshi.JsonClass

/** One search result: a product of `GET buyer/products?q=`. */
@JsonClass(generateAdapter = true)
class SearchSuggestion {
    @JvmField var id: String? = null

    /** A pack (several products); otherwise a single product. */
    @JvmField var isPackage: Boolean = false

    /** The product type's name (`product_type_name`), shown instead of "Produk"/"Paket" when set. */
    @JvmField var typeName: String? = null
    @JvmField var productPhoto: String? = null
    @JvmField var productName: String? = null
}
