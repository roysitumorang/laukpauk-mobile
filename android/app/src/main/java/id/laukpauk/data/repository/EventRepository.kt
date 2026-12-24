package id.laukpauk.data.repository

import android.net.Uri
import id.laukpauk.data.model.event.TransactionEvent
import id.laukpauk.data.remote.EventApi
import id.laukpauk.data.remote.StreamEvent
import id.laukpauk.data.remote.eventStream
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The signed-in buyer's event stream (`GET buyer/events`), shared by the screens that listen: it is open while at
 * least one listening screen is started, with a ticket from `POST buyer/events/ticket`. A dropped stream is opened
 * again with a new ticket, waiting longer after each failure; once it is back the listeners are told to reload, as
 * events may have been missed. The backend ends a stream after 30 minutes, which reopens it the same way.
 */
class EventRepository(
    deps: RepositoryDeps,
    private val notificationRepository: NotificationRepository,
) : BaseRepository(deps) {

    /** A screen listening for the buyer's events, on the main thread. */
    interface Listener {
        /** One of the buyer's orders changed: reload it if shown. */
        fun onTransaction(event: TransactionEvent)

        /** The stream came back after a gap: reload what is shown. */
        fun onReconnected() {
        }
    }

    private val api: EventApi = api(EventApi::class.java)
    private val listeners = LinkedHashSet<Listener>()

    /** Runs while screens listen. */
    private var job: Job? = null

    /** For a screen that shows now; [remove] the listener when it is hidden. */
    fun add(listener: Listener) {
        listeners.add(listener)
        if (job?.isActive != true) {
            job = scope.launch { listen() }
        }
    }

    fun remove(listener: Listener) {
        listeners.remove(listener)
        if (listeners.isEmpty()) {
            job?.cancel()
        }
    }

    /** Keeps a stream open until cancelled or signed out; the next listening screen tries again then. */
    private suspend fun listen() {
        var retryMillis = FIRST_RETRY_MILLIS
        var dropped = false // a stream was asked for and ended: events may have been missed
        while (authToken().isNotEmpty()) {
            val answer = load({ api.buyerTicket() }) { it?.data?.ticket }
            if (answer.code == 401 || answer.code == 403) {
                return
            }
            val ticket = answer.data
            if (!ticket.isNullOrEmpty()) {
                eventStream(deps.apiClient.okHttp(), "buyer/events?ticket=" + Uri.encode(ticket)).collect { event ->
                    when (event) {
                        is StreamEvent.Message -> tell(event)
                        StreamEvent.Open -> {
                            retryMillis = FIRST_RETRY_MILLIS
                            if (dropped) {
                                dropped = false
                                listeners.toList().forEach { it.onReconnected() }
                            }
                        }
                    }
                }
                dropped = true
            }
            delay(retryMillis)
            retryMillis = (retryMillis * 2).coerceAtMost(MAX_RETRY_MILLIS)
        }
    }

    private fun tell(message: StreamEvent.Message) {
        if (message.name != "transaction") {
            return
        }
        val event: TransactionEvent? = deps.apiClient.fromJson(message.data, TransactionEvent::class.java)
        if (event?.id == null) {
            return
        }
        notificationRepository.setUnreadCount(event.unreadNotifications.toInt())
        listeners.toList().forEach { it.onTransaction(event) }
    }

    private companion object {
        const val FIRST_RETRY_MILLIS = 3000L
        const val MAX_RETRY_MILLIS = 60000L
    }
}
