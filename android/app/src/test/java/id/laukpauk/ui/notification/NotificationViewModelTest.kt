package id.laukpauk.ui.notification

import android.os.Looper
import id.laukpauk.data.repository.FakeBackend
import id.laukpauk.data.repository.awaitFailures
import id.laukpauk.data.repository.NotificationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class NotificationViewModelTest {

    private val backend = FakeBackend()
    private val repository = NotificationRepository(backend.deps)
    private val viewModel = NotificationViewModel(repository)
    private val events = mutableListOf<NotificationEvent>()
    private val scope = CoroutineScope(Dispatchers.Main.immediate)

    private val state: NotificationUiState
        get() {
            awaitFailures()
            shadowOf(Looper.getMainLooper()).idle()
            return viewModel.state.value
        }

    @Before
    fun setUp() {
        backend.signIn()
        backend.answer("GET buyer/users/me", """{"data":{"unread_notifications":1}}""")
        page("""{"id":"n1"},{"id":"n2","read_at":"2026-12-24T10:00:00Z"}""", next = "${backend.base}buyer/notifications?page=2")
        scope.launch { viewModel.events.collect { events += it } }
    }

    @After
    fun tearDown() = scope.cancel()

    private fun page(rows: String, next: String = "") =
        backend.answer("GET buyer/notifications?limit=25", """{"data":{"links":{"next":"$next"},"rows":[$rows]}}""")

    private fun ids() = state.items?.map { it.id }

    @Test
    fun `loads once, and the next page at the end of the list`() {
        assertTrue(state.isLoading)
        assertNull(state.items)
        viewModel.start()
        viewModel.start()
        assertEquals(listOf("n1", "n2"), ids())
        assertFalse(state.isLoading)
        assertTrue(state.hasUnread)
        assertEquals(1, backend.lines.count { it == "GET buyer/notifications?limit=25" })
        assertEquals(1, repository.unreadCount().value)

        backend.answer("GET buyer/notifications?page=2", """{"data":{"links":{"next":""},"rows":[{"id":"n3"}]}}""")
        viewModel.loadMore()
        viewModel.loadMore()
        assertEquals(listOf("n1", "n2", "n3"), ids())
    }

    @Test
    fun `an unread notification is marked read and the list reloaded before it opens`() {
        viewModel.start()
        val unread = state.items!!.first()
        backend.answer("GET buyer/notifications/n1", """{"data":{"id":"n1"}}""")
        page("""{"id":"n1","read_at":"2026-12-24T10:00:00Z"}""")
        viewModel.open(unread)
        assertFalse(state.hasUnread)
        assertEquals(listOf(NotificationEvent.Open(unread)), events)
    }

    @Test
    fun `a read notification opens at once`() {
        viewModel.start()
        val read = state.items!!.last()
        val sent = backend.requests.size
        viewModel.open(read)
        assertEquals(listOf(NotificationEvent.Open(read)), events)
        assertEquals(sent, backend.requests.size)
    }

    @Test
    fun `a failure to mark read is told and opens nothing`() {
        viewModel.start()
        backend.offline("GET buyer/notifications/n1")
        backend.offline("PUT buyer/notifications/read")
        viewModel.open(state.items!!.first())
        viewModel.readAll()
        assertFalse(state.isMarkingAllRead)
        assertTrue(state.hasUnread)
        assertEquals(List(2) { NotificationEvent.StatusChangeFailed }, events)
    }

    @Test
    fun `marking all read reloads the list`() {
        viewModel.start()
        backend.answer("PUT buyer/notifications/read", """{"data":{"read":1}}""")
        page("""{"id":"n1","read_at":"2026-12-24T10:00:00Z"}""")
        viewModel.readAll()
        assertFalse(state.hasUnread)
        assertFalse(state.isMarkingAllRead)
    }

    @Test
    fun `a failed refresh keeps the rows and stops the spinner`() {
        viewModel.start()
        assertEquals(listOf("n1", "n2"), ids())
        backend.offline("GET buyer/notifications?limit=25")
        viewModel.refresh()
        assertEquals(listOf("n1", "n2"), ids())
        assertFalse(state.isRefreshing)
        assertFalse(state.isLoading)
    }
}
