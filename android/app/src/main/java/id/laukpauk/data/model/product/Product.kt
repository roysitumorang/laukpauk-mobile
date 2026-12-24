package id.laukpauk.data.model.product

/** A unit product as listed in the product list / the detail screen (fields vary per endpoint). */
class Product {
    @JvmField var id: String? = null
    @JvmField var name: String? = null
    @JvmField var photo: String? = null
    @JvmField var productCategoryName: String? = null
    @JvmField var remarks: String? = null
    @JvmField var shortDescription: String? = null
    /** null when the endpoint doesn't send it (= available). */
    @JvmField var stockAvailable: Boolean? = null
    /** The completed orders of the last 30 days holding the product ("N pesanan dalam 30 hari"). */
    @JvmField var orders30Days: Long = 0
    /** Active promos; only the size matters (dynamic payload). */
    @JvmField var promo: List<Any?>? = null

    val isStockAvailable: Boolean
        get() = stockAvailable ?: true

    val isInActivePromo: Boolean
        get() = !promo.isNullOrEmpty()
}
