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
    @JvmField var id: String? = null
    @Json(name = "category_id") @JvmField var categoryId: String? = null
    @Json(name = "category_name") @JvmField var categoryName: String? = null
    @Json(name = "product_type") @JvmField var productType: Int = 0
    @Json(name = "product_type_name") @JvmField var productTypeName: String? = null
    @JvmField var name: String? = null
    /** Full image URL (`photo_url`; `photo` is its file name). */
    @Json(name = "photo_url") @JvmField var photo: String? = null
    @JvmField var description: String? = null
    @Json(name = "ready_stock") @JvmField var readyStock: Boolean = false
    @JvmField var pinned: Boolean = false
    /** Cheapest selling price of the product's variants (0 = no price). */
    @Json(name = "lowest_selling_price") @JvmField var lowestSellingPrice: Long = 0
    /** The completed orders of the last 30 days holding the product (popularity, refreshed daily). */
    @Json(name = "orders_30_days") @JvmField var orders30Days: Long = 0
    /** Selling units with their prices; filled by `GET buyer/products/:id` (empty in the lists). */
    @JvmField var variants: List<BuyerProductVariant?>? = null
    /**
     * Up to 10 ready-stock products most similar to this one, then of its category ("Produk Serupa"); only in
     * `GET buyer/products/:id`, missing when there are none.
     */
    @Json(name = "other_products") @JvmField var otherProducts: List<BuyerProduct?>? = null
    /**
     * Up to 10 ready-stock products most often in the same completed orders ("Sering dibeli bersamaan"); only in
     * `GET buyer/products/:id`, missing when there are none.
     */
    @Json(name = "bought_together") @JvmField var boughtTogether: List<BuyerProduct?>? = null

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

    /** Tile model of the product grid. */
    fun toProduct(): Product {
        val p = Product()
        p.id = id
        p.name = name
        p.photo = photo
        p.productCategoryName = categoryName
        p.remarks = description
        p.shortDescription = description
        p.stockAvailable = readyStock
        p.orders30Days = orders30Days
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

    /** [lowestSellingPrice] as a grid price; [LowestPrice.NONE] when there is none. */
    fun gridPrice(): LowestPrice {
        if (lowestSellingPrice <= 0) {
            return LowestPrice.NONE
        }
        val price = LowestPrice()
        price.price = lowestSellingPrice.toInt()
        price.netPrice = lowestSellingPrice.toInt()
        return price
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
