package id.laukpauk.data.model.orders

import com.squareup.moshi.JsonClass

/** Envelopes of the `buyer/transactions` endpoints (the payload is in `data`). */
object BuyerTransactionResponses {
    /** `POST buyer/transactions` (201) and `GET buyer/transactions/:id`. */
    @JsonClass(generateAdapter = true)
    class One {
        @JvmField var data: BuyerTransaction? = null
    }

    /** `GET buyer/transactions`: page-based (`data.links`, `data.info`), rows in `data.rows`. */
    @JsonClass(generateAdapter = true)
    class Page {
        @JvmField var data: PageData? = null
    }

    @JsonClass(generateAdapter = true)
    class PageData {
        @JvmField var links: Links? = null
        @JvmField var rows: List<BuyerTransaction?>? = null
    }

    @JsonClass(generateAdapter = true)
    class Links {
        /** Full URL of the next page; "" on the last page. */
        @JvmField var next: String? = null
    }
}
