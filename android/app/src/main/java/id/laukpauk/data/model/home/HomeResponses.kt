package id.laukpauk.data.model.home

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import id.laukpauk.data.model.product.BuyerProduct

/** Response envelopes of the home endpoints. */
object HomeResponses {
    @JsonClass(generateAdapter = true)
    class Banners {
        /** `GET buyer/banners`: the backend envelope's `data`. */
        var data: List<Banner?>? = null
    }

    /** `GET buyer/contents`: the backend envelope's `data`, a screen's visible sections. */
    @JsonClass(generateAdapter = true)
    class ContentList {
        var data: List<ContentData?>? = null
    }

    /** `GET buyer/contents/:id`: the backend envelope's `data`, a section with all its items. */
    @JsonClass(generateAdapter = true)
    class ContentOne {
        var data: ContentData? = null
    }

    /** A section as the API sends it; [toContent] is what the screens use. */
    @JsonClass(generateAdapter = true)
    class ContentData {
        var id: String? = null
        var title: String? = null
        @Json(name = "content_type") var contentType: Int = 0
        /** Banner sections: products, promotions, recipes or vouchers. */
        var link: String? = null
        var items: List<ContentItemData?>? = null

        fun toContent(): Content {
            val c = Content()
            c.id = id
            c.divisionName = title
            c.product = contentType == TYPE_PRODUCTS
            c.route = routeOf(link)
            items?.mapNotNullTo(c.items) { it?.toContentItem() }
            return c
        }

        /** The MainRouter route that opens a link's `link_id`: the link itself, for the links it knows. */
        private fun routeOf(link: String?): String? = when (link) {
            "products", "recipes", "promotions", "vouchers" -> link
            else -> null
        }

        companion object {
            /** `content_type` of a products section; banners are 1. */
            const val TYPE_PRODUCTS = 0
        }
    }

    @JsonClass(generateAdapter = true)
    class ContentItemData {
        var id: String? = null
        /** Products sections: the product. */
        var product: BuyerProduct? = null
        /** Banner sections: the picture's full URL (`photo_url`). */
        @Json(name = "photo_url") var photo: String? = null
        @Json(name = "link_id") var linkId: String? = null
        var caption: String? = null

        /** Null for a product item without its product. */
        internal fun toContentItem(): ContentItem? {
            val item = ContentItem()
            val p = product?.toHomeProduct()
            if (p != null) {
                item.id = p.id
                item.name = p.name
                item.photo = p.photo
                item.productCategoryName = p.productCategoryName
                item.shortDescription = p.shortDescription
                item.stockAvailable = p.stockAvailable
            } else if (photo != null) {
                item.id = id
                item.item = photo
                item.choice = linkId
            } else {
                return null
            }
            item.remarks = caption
            return item
        }
    }

    /** `GET buyer/product_categories`: the backend envelope's `data`, a page of categories. */
    @JsonClass(generateAdapter = true)
    class CategoryList {
        var data: CategoryPage? = null
    }

    @JsonClass(generateAdapter = true)
    class CategoryPage {
        var links: CategoryLinks? = null
        var rows: List<ProductCategory?>? = null
    }

    /** `next` is the full URL of the next page; empty on the last one. */
    @JsonClass(generateAdapter = true)
    class CategoryLinks {
        var next: String? = null
    }
}
