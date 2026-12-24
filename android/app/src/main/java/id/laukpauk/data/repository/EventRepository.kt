package id.laukpauk.data.repository

import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import id.laukpauk.data.model.event.TransactionEvent
import id.laukpauk.data.remote.EventApi
import id.laukpauk.data.remote.EventStream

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
    private val main = Handler(Looper.getMainLooper())
    private val listeners = LinkedHashSet<Listener>()
    private var stream: EventStream? = null

    /** counts the streams asked for, so the callbacks of a stream closed meanwhile are ignored */
    private var generation = 0
    private var retryMillis = FIRST_RETRY_MILLIS

    /** a stream was open, then dropped: tell the listeners to reload once it is back */
    private var dropped = false

    /** Listens while owner is started (a fragment's view lifecycle owner), until it is destroyed. */
    fun listen(owner: LifecycleOwner, listener: Listener) {
        owner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = add(listener)

            override fun onStop(owner: LifecycleOwner) = remove(listener)

            override fun onDestroy(owner: LifecycleOwner) = owner.lifecycle.removeObserver(this)
        })
    }

    private fun add(listener: Listener) {
        listeners.add(listener)
        if (stream == null && listeners.size == 1) {
            retryMillis = FIRST_RETRY_MILLIS
            dropped = false
            open()
        }
    }

    private fun remove(listener: Listener) {
        listeners.remove(listener)
        if (listeners.isEmpty()) {
            close()
        }
    }

    private fun close() {
        generation++
        main.removeCallbacksAndMessages(null)
        stream?.close()
        stream = null
    }

    private fun open() {
        if (listeners.isEmpty() || authToken().isEmpty()) {
            return
        }
        val asked = ++generation
        enqueue(api.buyerTicket(), { it?.data?.ticket }) { r ->
            val ticket = r.data
            when {
                asked != generation -> Unit
                // signed out meanwhile; the next listening screen tries again
                r.code == 401 || r.code == 403 -> Unit
                ticket.isNullOrEmpty() -> retry()
                else -> stream = EventStream.open(
                    deps.apiClient.okHttp(), "buyer/events?ticket=" + Uri.encode(ticket), streamListener(asked),
                )
            }
        }
    }

    /** What the stream asked for as number [asked] says; ignored once another one was asked for. */
    private fun streamListener(asked: Int) = object : EventStream.Listener {

        override fun onEvent(name: String, data: String) {
            if (asked != generation || name != "transaction") {
                return
            }
            val event: TransactionEvent? = deps.apiClient.fromJson(data, TransactionEvent::class.java)
            if (event?.id == null) {
                return
            }
            notificationRepository.setUnreadCount(event.unreadNotifications.toInt())
            listeners.toList().forEach { it.onTransaction(event) }
        }

        override fun onLive(live: Boolean) {
            if (asked != generation) {
                return
            }
            if (!live) {
                dropped = true
                stream = null
                retry()
                return
            }
            retryMillis = FIRST_RETRY_MILLIS
            if (dropped) {
                dropped = false
                listeners.toList().forEach { it.onReconnected() }
            }
        }
    }

    /** Opens the stream again later, waiting twice as long as last time (at most a minute). */
    private fun retry() {
        if (listeners.isEmpty()) {
            return
        }
        val asked = ++generation
        main.postDelayed({
            if (asked == generation) {
                open()
            }
        }, retryMillis)
        retryMillis = (retryMillis * 2).coerceAtMost(MAX_RETRY_MILLIS)
    }

    private companion object {
        const val FIRST_RETRY_MILLIS = 3000L
        const val MAX_RETRY_MILLIS = 60000L
    }
}
