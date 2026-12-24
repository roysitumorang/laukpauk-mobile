package id.laukpauk.data.repository

import android.os.Looper
import id.laukpauk.data.model.event.TransactionEvent
import java.time.Duration
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** The buyer's event stream; the fake backend ends each stream after its events. */
@RunWith(RobolectricTestRunner::class)
class EventRepositoryTest {

    private val scope = MainScope()
    private val backend = FakeBackend(scope)
    private val notifications = NotificationRepository(backend.deps)
    private val events = EventRepository(backend.deps, notifications)
    private val told = mutableListOf<String>()

    private val listener = object : EventRepository.Listener {
        override fun onTransaction(event: TransactionEvent) {
            told += "order ${event.id}"
        }

        override fun onReconnected() {
            told += "reconnected"
        }
    }

    @Before
    fun answer() {
        backend.signIn()
        backend.answer(TICKET, """{"data":{"ticket":"t 1"}}""")
        backend.answer(STREAM, "")
    }

    @After
    fun stop() = scope.cancel()

    private fun pass(seconds: Long) {
        awaitFailures()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))
        awaitFailures()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun asked(line: String) = backend.lines.count { it == line }

    @Test
    fun `tells of changed orders and the unread notifications`() {
        backend.answer(
            STREAM,
            """
            event: ping
            data: {}

            event: transaction
            data: {"id":"o1","unread_notifications":3}


            """.trimIndent(),
        )
        events.add(listener)
        pass(0)
        assertEquals(listOf("order o1"), told)
        assertEquals(3, notifications.unreadCount().value)
    }

    @Test
    fun `an ended stream opens again after 3 seconds and tells to reload`() {
        events.add(listener)
        pass(2)
        assertEquals(emptyList<String>(), told)
        assertEquals(1, asked(STREAM))
        pass(1)
        assertEquals(listOf("reconnected"), told)
        assertEquals(2, asked(STREAM))
        pass(3) // it was open, so the wait starts over
        assertEquals(3, asked(STREAM))
    }

    @Test
    fun `waits twice as long after each failure`() {
        backend.offline(TICKET)
        events.add(listener)
        pass(0)
        assertEquals(1, asked(TICKET))
        pass(3)
        assertEquals(2, asked(TICKET))
        pass(5)
        assertEquals(2, asked(TICKET))
        pass(1)
        assertEquals(3, asked(TICKET))
    }

    @Test
    fun `stops when no screen listens and when signed out`() {
        events.add(listener)
        pass(0)
        events.remove(listener)
        pass(120)
        assertEquals(1, asked(TICKET))

        backend.answer(TICKET, "{}", 401)
        events.add(listener)
        pass(120)
        assertEquals(2, asked(TICKET))
        assertEquals(emptyList<String>(), told)
    }

    private companion object {
        const val TICKET = "POST buyer/events/ticket"
        const val STREAM = "GET buyer/events?ticket=t%201"
    }
}
