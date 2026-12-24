package id.laukpauk.data.model.product

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import id.laukpauk.data.model.home.HomeProduct
import id.laukpauk.data.model.home.LowestPrice as TilePrice
import id.laukpauk.data.model.search.SearchSuggestion

/**
 * A product of `GET buyer/products` (`data.rows`) and `GET buyer/products/:id` (`data`).
 * Only the keys the app uses are declared.
 */
@JsonClass(generateAdapter = true)
class BuyerProduct {
    var id: String? = null
    @Json(name = "category_id") var categoryId: String? = null
    @Json(name = "category_name") var categoryName: String? = null
    @Json(name = "product_type") var productType: Int = 0
    @Json(name = "product_type_name") var productTypeName: String? = null
    var name: String? = null
    /** Full image URL (`photo_url`; `photo` is its file name). */
    @Json(name = "photo_url") var photo: String? = null
    var description: String? = null
    @Json(name = "ready_stock") var readyStock: Boolean = false
    var pinned: Boolean = false
    /** Cheapest selling price of the product's variants (0 = no price). */
    @Json(name = "lowest_selling_price") var lowestSellingPrice: Long = 0
    /** The completed orders of the last 30 days holding the product (popularity, refreshed daily). */
    @Json(name = "orders_30_days") var orders30Days: Long = 0
    /** Selling units with their prices; filled by `GET buyer/products/:id` (empty in the lists). */
    var variants: List<BuyerProductVariant?>? = null
    /**
     * Up to 10 ready-stock products most similar to this one, then of its category ("Produk Serupa"); only in
     * `GET buyer/products/:id`, missing when there are none.
     */
    @Json(name = "other_products") var otherProducts: List<BuyerProduct?>? = null
    /**
     * Up to 10 ready-stock products most often in the same completed orders ("Sering dibeli bersamaan"); only in
     * `GET buyer/products/:id`, missing when there are none.
     */
    @Json(name = "bought_together") var boughtTogether: List<BuyerProduct?>? = null

    val isPack: Boolean
        get() = productType == TYPE_PACK

    /** Tile model of the home page / konten. */
    fun toHomeProduct(): HomeProduct {
        val p = HomeProduct()
        p.id = id
        p.name = name
        p.photo = photo
        p.productCategoryName = categoryName
        p.shortDescription = description
        p.stockAvailable = readyStock
        return p
    }

    /** Row of the search suggestions. */
    fun toSuggestion(): SearchSuggestion {
        val s = SearchSuggestion()
        s.id = id
        s.productName = name
        s.productPhoto = photo
        s.isPackage = isPack
        s.typeName = productTypeName?.takeIf { it.isNotEmpty() }
        return s
    }

    /** [lowestSellingPrice] as a home tile price; null when there is none. */
    fun tilePrice(): TilePrice? {
        if (lowestSellingPrice <= 0) {
            return null
        }
        val price = TilePrice()
        price.price = lowestSellingPrice
        price.netPrice = lowestSellingPrice
        return price
    }

    companion object {
        /** `product_type` of a pack (paket); other values are unit products. */
        const val TYPE_PACK = 1
    }
}
