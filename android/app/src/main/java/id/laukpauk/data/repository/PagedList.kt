package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import id.laukpauk.data.Paged
import id.laukpauk.data.Resource

/**
 * A list loaded a page at a time: the first page as soon as it is made, the next one on [loadMore] (the screen calls
 * it when the buyer scrolls to the end). [rows] holds every row loaded so far.
 */
class PagedList<T>(private val loader: PageLoader<T>) {

    /** Loads the first page (`next` null) or the page at `next` (`data.links.next`). */
    fun interface PageLoader<T> {
        fun load(next: String?, callback: BaseRepository.ResultCallback<Paged<T>>)
    }

    private val rows = MutableLiveData<Resource<List<T>>>(Resource.loading())
    private val loaded = ArrayList<T>()
    private var next: String? = null
    private var loading = true

    init {
        loader.load(null) { take(it) }
    }

    fun rows(): LiveData<Resource<List<T>>> = rows

    /** The next page, when there is one and none is loading. A failed page can be asked for again. */
    fun loadMore() {
        if (next == null || loading) {
            return
        }
        loading = true
        loader.load(next) { take(it) }
    }

    private fun take(r: Resource<Paged<T>>) {
        loading = false
        val page = r.data
        if (!r.isSuccess || page == null) {
            // a failed first page is the list's error; a failed later page keeps the rows already shown
            if (loaded.isEmpty()) {
                rows.value = Resource.error(r.message, r.code)
            }
            return
        }
        loaded.addAll(page.items)
        next = if (page.items.isEmpty()) null else page.next
        rows.value = Resource.success(ArrayList(loaded))
    }
}
