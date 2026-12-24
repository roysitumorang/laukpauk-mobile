package id.laukpauk.data.model.search

import com.squareup.moshi.JsonClass

/**
 * A search in the history: on the server for a signed-in buyer (`GET buyer/search_histories`: `id`, `keyword`,
 * `last_searched_at`), else on the phone (SharedPreferences "searchHistory", with `title` and `onTime` only).
 */
@JsonClass(generateAdapter = true)
class SearchHistory() {
    /** The server's id; null on the phone. */
    @JvmField var id: String? = null
    @JvmField var title: String? = null
    @JvmField var onTime: String? = null

    constructor(title: String?, onTime: String?) : this(null, title, onTime)

    constructor(id: String?, title: String?, onTime: String?) : this() {
        this.id = id
        this.title = title
        this.onTime = onTime
    }
}
