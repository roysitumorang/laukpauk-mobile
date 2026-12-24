package id.laukpauk.data.model.search

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** Responses of `buyer/search_histories`. */
object SearchResponses {
    @JsonClass(generateAdapter = true)
    class Histories {
        @JvmField var data: Page? = null
    }

    @JsonClass(generateAdapter = true)
    class Page {
        @JvmField var rows: List<Row?>? = null
    }

    /** A search of the history: `last_searched_at` is RFC 3339. */
    @JsonClass(generateAdapter = true)
    class Row {
        @JvmField var id: String? = null
        @JvmField var keyword: String? = null
        @Json(name = "last_searched_at") @JvmField var lastSearchedAt: String? = null
    }
}
