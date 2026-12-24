package id.laukpauk.ui.common

import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PagedReloaderTest {

    private val asked = mutableListOf<String?>()
    private lateinit var waiting: CompletableDeferred<Resource<Paged<Int>>>
    private val list = PagedReloader(CoroutineScope(Dispatchers.Unconfined)) { next ->
        asked += next
        CompletableDeferred<Resource<Paged<Int>>>().also { waiting = it }.await()
    }

    private fun page(items: List<Int>, next: String?) = waiting.complete(Resource.success(Paged(items, next)))

    private fun fail() = waiting.complete(Resource.error("offline", 0))

    private val shown: LoadState<List<Int>> get() = list.state.value

    @Test
    fun growsPageByPage() {
        list.start()
        list.start()
        assertTrue(shown.isLoading)
        page(listOf(1, 2), "p2")
        assertEquals(listOf(1, 2), shown.data)
        list.loadMore()
        assertFalse("no spinner for a further page", shown.isLoading)
        page(listOf(3), "")
        assertEquals(listOf(1, 2, 3), shown.data)
        list.loadMore() // that was the last page
        assertEquals(listOf(null, "p2"), asked)
    }

    @Test
    fun asksForAPageOnce() {
        list.load()
        list.loadMore() // the first page is still loading
        page(listOf(1), "p2")
        list.loadMore()
        list.loadMore()
        assertEquals(listOf(null, "p2"), asked)
    }

    @Test
    fun anEmptyPageIsTheLast() {
        list.load()
        page(emptyList(), "p2")
        list.loadMore()
        assertEquals(emptyList<Int>(), shown.data)
        assertEquals(listOf<String?>(null), asked)
    }

    @Test
    fun aFailedFirstPageIsTheListsError() {
        list.load()
        fail()
        assertTrue(shown.result!!.isError)
        assertEquals("offline", shown.result!!.message)
    }

    @Test
    fun aFailedLaterPageKeepsTheRowsAndCanBeAskedAgain() {
        list.load()
        page(listOf(1), "p2")
        list.loadMore()
        fail()
        assertEquals(listOf(1), shown.data)
        list.loadMore()
        page(listOf(2), null)
        assertEquals(listOf(1, 2), shown.data)
        assertEquals(listOf(null, "p2", "p2"), asked)
    }

    @Test
    fun aReloadDropsWhatWasLoadingAndStartsOver() {
        list.load()
        page(listOf(1), "p2")
        list.loadMore()
        val old = waiting
        list.refresh()
        assertTrue(shown.isRefreshing)
        assertEquals("the rows stay meanwhile", listOf(1), shown.data)
        old.complete(Resource.success(Paged(listOf(2), "p3")))
        page(listOf(5), "p6")
        assertEquals(listOf(5), shown.data)
        assertFalse(shown.isRefreshing)
        list.loadMore()
        assertEquals(listOf(null, "p2", null, "p6"), asked)
    }

    @Test
    fun clearingForgetsTheRowsAndTheAnswerStillComing() {
        list.load()
        page(listOf(1), "p2")
        list.load(keepsResult = false)
        assertNull(shown.result)
        list.clear()
        page(listOf(2), "p3")
        assertNull(shown.result)
        list.loadMore()
        assertEquals(listOf<String?>(null, null), asked)
    }
}
