package id.laukpauk.data.repository

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import id.laukpauk.data.Paged
import id.laukpauk.data.Resource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PagedListTest {

    @get:Rule
    val liveDataHere = InstantTaskExecutorRule()

    private val asked = mutableListOf<String?>()
    private lateinit var answer: BaseRepository.ResultCallback<Paged<Int>>
    private val list = PagedList<Int> { next, callback ->
        asked += next
        answer = callback
    }

    private fun page(items: List<Int>, next: String?) = answer.onResult(Resource.success(Paged(items, next)))

    private val shown: Resource<List<Int>>
        get() = list.rows().value!!

    @Test
    fun growsPageByPage() {
        assertTrue(shown.isLoading)
        page(listOf(1, 2), "p2")
        assertEquals(listOf(1, 2), shown.data)
        list.loadMore()
        page(listOf(3), "")
        assertEquals(listOf(1, 2, 3), shown.data)
        list.loadMore() // that was the last page
        assertEquals(listOf(null, "p2"), asked)
    }

    @Test
    fun asksForAPageOnce() {
        list.loadMore() // the first page is still loading
        page(listOf(1), "p2")
        list.loadMore()
        list.loadMore()
        assertEquals(listOf(null, "p2"), asked)
    }

    @Test
    fun anEmptyPageIsTheLast() {
        page(emptyList(), "p2")
        list.loadMore()
        assertEquals(emptyList<Int>(), shown.data)
        assertEquals(listOf<String?>(null), asked)
    }

    @Test
    fun aFailedFirstPageIsTheListsError() {
        answer.onResult(Resource.error("offline", 0))
        assertTrue(shown.isError)
        assertEquals("offline", shown.message)
    }

    @Test
    fun aFailedLaterPageKeepsTheRowsAndCanBeAskedAgain() {
        page(listOf(1), "p2")
        list.loadMore()
        answer.onResult(Resource.error("offline", 0))
        assertEquals(listOf(1), shown.data)
        list.loadMore()
        page(listOf(2), null)
        assertEquals(listOf(1, 2), shown.data)
        assertEquals(listOf(null, "p2", "p2"), asked)
    }
}
