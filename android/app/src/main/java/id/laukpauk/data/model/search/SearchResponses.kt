package id.laukpauk.data.model.search

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** Responses of `buyer/search_histories`. */
object SearchResponses {
    @JsonClass(generateAdapter = true)
    class Histories {
        var data: Page? = null
    }

    @JsonClass(generateAdapter = true)
    class Page {
        var rows: List<Row?>? = null
    }

    /** A search of the history: `last_searched_at` is RFC 3339. */
    @JsonClass(generateAdapter = true)
    class Row {
        var id: String? = null
        var keyword: String? = null
        @Json(name = "last_searched_at") var lastSearchedAt: String? = null
    }
}
