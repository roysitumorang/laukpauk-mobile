package id.laukpauk.data.remote

import id.laukpauk.util.ServerPath
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources

/** What an [eventStream] says. */
sealed interface StreamEvent {
    /** The stream is open: events arrive from now on. */
    data object Open : StreamEvent

    data class Message(val name: String, val data: String) : StreamEvent
}

/**
 * An event stream (server-sent events) from the backend at [path], relative to the API's base like the Retrofit APIs
 * (e.g. `events/codes/...`). It opens when collected, closes when the collector is cancelled, and completes when the
 * stream failed or ended.
 *
 * Events only say that something changed; the screen then asks its usual endpoint, and keeps asking now and then as
 * a fallback, so a stream that fails or is missing (an older backend: 404) only makes the screen ask more often.
 */
fun eventStream(client: OkHttpClient, path: String): Flow<StreamEvent> = callbackFlow {
    // API_BASE_URL already holds the version (.../v1)
    val request = Request.Builder()
        .url(ServerPath.apiBaseURL.removeSuffix("/") + "/" + path)
        .header("Accept", "text/event-stream")
        .build()
    val listener = object : EventSourceListener() {
        override fun onOpen(eventSource: EventSource, response: Response) {
            trySend(StreamEvent.Open)
        }

        override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
            trySend(StreamEvent.Message(type ?: "message", data))
        }

        override fun onClosed(eventSource: EventSource) {
            close()
        }

        override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
            close() // without the reason: a failed stream is no error
        }
    }
    val source = EventSources.createFactory(client).newEventSource(request, listener)
    awaitClose { source.cancel() }
}.buffer(Channel.UNLIMITED) // no event is lost
