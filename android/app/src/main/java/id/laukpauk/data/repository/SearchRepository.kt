package id.laukpauk.data.repository

import com.squareup.moshi.Types
import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import id.laukpauk.data.model.product.ProductResponses
import id.laukpauk.data.model.search.SearchHistory
import id.laukpauk.data.model.search.SearchResponses
import id.laukpauk.data.model.search.SearchSuggestion
import id.laukpauk.data.remote.ProductApi
import id.laukpauk.data.remote.SearchApi
import java.lang.reflect.Type
import java.util.Calendar

/**
 * Product search (`GET buyer/products?q=`) and the search history: a signed-in buyer's on the server
 * (`buyer/search_histories`, on every device), a guest's on the phone. Both are listed last first, at most
 * [HISTORY_LIMIT].
 */
class SearchRepository(deps: RepositoryDeps) : BaseRepository(deps) {

    private val api: ProductApi = api(ProductApi::class.java)
    private val searchApi: SearchApi = api(SearchApi::class.java)

    private fun signedIn(): Boolean = authToken().isNotEmpty()

    /** The history, last first: the server's when signed in, else the phone's. */
    fun loadHistory(callback: ResultCallback<List<SearchHistory>>) {
        if (signedIn()) {
            enqueue(searchApi.histories(), { histories(it) }, callback)
        } else {
            callback.onResult(Resource.success(localHistory()))
        }
    }

    /** Keeps a submitted search, then answers the history. */
    fun addHistory(search: String, callback: ResultCallback<List<SearchHistory>>) {
        if (signedIn()) {
            enqueue(searchApi.keep(body("keyword", search.trim())), { histories(it) }, callback)
            return
        }
        addSearchHistory(search)
        callback.onResult(Resource.success(localHistory()))
    }

    /** Forgets one search, then answers the history. */
    fun removeHistory(item: SearchHistory, callback: ResultCallback<List<SearchHistory>>) {
        val id = item.id
        if (id != null) {
            enqueue(searchApi.remove(id), { null }, ResultCallback<Unit> { loadHistory(callback) })
            return
        }
        val list = getSearchHistory()
        val at = list.indexOfLast { it.title == item.title && it.onTime == item.onTime }
        if (at >= 0) {
            list.removeAt(at)
        }
        store(list)
        callback.onResult(Resource.success(localHistory()))
    }

    /** Forgets every search, then answers the (empty, unless it failed) history. */
    fun clearHistory(callback: ResultCallback<List<SearchHistory>>) {
        if (signedIn()) {
            enqueue(searchApi.clear(), { null }, ResultCallback<Unit> { loadHistory(callback) })
            return
        }
        store(emptyList())
        callback.onResult(Resource.success(localHistory()))
    }

    /** The phone's history, last first, at most [HISTORY_LIMIT]. */
    private fun localHistory(): List<SearchHistory> = getSearchHistory().asReversed().take(HISTORY_LIMIT)

    /** The first page of products matching [term] (`GET buyer/products?q=`). */
    fun search(term: String, callback: ResultCallback<Paged<SearchSuggestion>>) {
        enqueue(api.buyerProducts(ProductRepository.DEFAULT_LIMIT, term.trim()), { suggestions(it) }, callback)
    }

    /** The next page of a search: [next] is `data.next` of the previous page. */
    fun searchPage(next: String, callback: ResultCallback<Paged<SearchSuggestion>>) {
        enqueue(api.buyerProductsPage(next), { suggestions(it) }, callback)
    }

    /** The phone's saved searches, oldest first. */
    fun getSearchHistory(): MutableList<SearchHistory> {
        val list: List<SearchHistory?>? = deps.apiClient.fromJson(prefs.getString(HISTORY_KEY), HISTORY_TYPE)
        return list.orEmpty().filterNotNull().toMutableList()
    }

    /** Appends a search with the time as "H:m:s d/M/yyyy". */
    fun addSearchHistory(search: String) {
        val now = Calendar.getInstance()
        val time = "${now[Calendar.HOUR_OF_DAY]}:${now[Calendar.MINUTE]}:${now[Calendar.SECOND]}"
        val date = "${now[Calendar.DAY_OF_MONTH]}/${now[Calendar.MONTH] + 1}/${now[Calendar.YEAR]}"
        store(getSearchHistory() + SearchHistory(search, "$time $date"))
    }

    private fun store(list: List<SearchHistory>) {
        prefs.setString(HISTORY_KEY, deps.apiClient.toJson(list, HISTORY_TYPE))
    }

    companion object {
        private val HISTORY_TYPE: Type = Types.newParameterizedType(List::class.java, SearchHistory::class.java)

        /** Renamed from an older version's key by SessionStore. */
        const val HISTORY_KEY = "searchHistory"

        /** Searches the history lists (the server keeps as many). */
        const val HISTORY_LIMIT = 20

        private fun histories(body: SearchResponses.Histories?): List<SearchHistory> =
            body?.data?.rows.orEmpty().filterNotNull().filter { it.keyword != null }
                .map { SearchHistory(it.id, it.keyword, it.lastSearchedAt) }

        private fun suggestions(body: ProductResponses.BuyerProducts?): Paged<SearchSuggestion> {
            val page = ProductRepository.page(body)
            return Paged(page.items.map { it.toSuggestion() }, page.next)
        }
    }
}
