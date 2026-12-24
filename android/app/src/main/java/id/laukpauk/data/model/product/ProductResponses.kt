package id.laukpauk.data.model.product

import com.squareup.moshi.JsonClass

/** Response envelopes of the product endpoints. */
object ProductResponses {
    /** `GET buyer/products`: the backend envelope; the page is in `data`. */
    @JsonClass(generateAdapter = true)
    class BuyerProducts {
        @JvmField var data: Page? = null
    }

    /** `GET buyer/products/:id`: the backend envelope; the product (with its variants) is in `data`. */
    @JsonClass(generateAdapter = true)
    class BuyerProductDetail {
        @JvmField var data: BuyerProduct? = null
    }

    /** `data` of `GET buyer/products`: `next` is the full URL of the next page, null on the last. */
    @JsonClass(generateAdapter = true)
    class Page {
        @JvmField var current: String? = null
        @JvmField var next: String? = null
        @JvmField var limit: Int = 0
        @JvmField var rows: List<BuyerProduct?>? = null
    }
}
