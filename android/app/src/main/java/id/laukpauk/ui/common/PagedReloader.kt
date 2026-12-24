package id.laukpauk.ui.common

import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * As [Reloader], for a list that grows a page at a time: [fetch] gets the page at `next` (the previous page's
 * [Paged.next]), or the first one for null. [state] has every row loaded so far.
 */
class PagedReloader<T>(
    private val scope: CoroutineScope,
    private val fetch: suspend (next: String?) -> Resource<Paged<T>>,
) {
    private val rows = Reloader(scope) { firstPage() }
    val state: StateFlow<LoadState<List<T>>> = rows.state

    /** Each new answer once: the first page, then the rows with each further page. */
    val results: Flow<Resource<List<T>>> = rows.results

    private var next: String? = null
    private var more: Job? = null

    private suspend fun firstPage(): Resource<List<T>> {
        val answer = fetch(null)
        val page = answer.data?.takeIf { answer.isSuccess }
        next = page?.following
        return if (page == null) Resource.error(answer.message, answer.code) else Resource.success(page.items)
    }

    /** An empty page is the last. */
    private val Paged<T>.following: String? get() = next.takeIf { items.isNotEmpty() }

    fun start() = rows.start()

    fun refresh() {
        more?.cancel()
        rows.refresh()
    }

    fun load(keepsResult: Boolean = true) {
        more?.cancel()
        rows.load(keepsResult)
    }

    fun clear() {
        more?.cancel()
        next = null
        rows.clear()
    }

    /** The next page, when there is one and none is loading. One that failed can be asked for again. */
    fun loadMore() {
        val from = next ?: return
        if (state.value.isLoading || more?.isActive == true) {
            return
        }
        more = scope.launch {
            val page = fetch(from).data ?: return@launch // the rows shown stay
            next = page.following
            rows.show(Resource.success(state.value.data.orEmpty() + page.items))
        }
    }
}
