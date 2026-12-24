package id.laukpauk.data.remote

import android.os.Handler
import android.os.Looper
import id.laukpauk.util.ServerPath
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources

/**
 * An event stream (server-sent events) from the backend: its events are handed to the listener on the main thread.
 * Events only say that something changed; the screen then asks its usual endpoint, and keeps asking now and then as
 * a fallback, so a stream that fails or is missing (an older backend: 404) only makes the screen ask more often.
 */
class EventStream private constructor(client: OkHttpClient, path: String, listener: Listener) {

    /** What a stream says, on the main thread. */
    interface Listener {
        fun onEvent(name: String, data: String)

        /** the stream is open (`true`) or failed or ended (`false`) */
        fun onLive(live: Boolean) {
        }
    }

    private val main = Handler(Looper.getMainLooper())

    @Volatile
    private var closed = false

    private val source: EventSource

    init {
        // like the Retrofit APIs: path is relative to API_BASE_URL, which already holds the version (.../v1)
        val request = Request.Builder()
            .url(ServerPath.apiBaseURL.removeSuffix("/") + "/" + path)
            .header("Accept", "text/event-stream")
            .build()
        source = EventSources.createFactory(client).newEventSource(request, object : EventSourceListener() {
            override fun onOpen(eventSource: EventSource, response: Response) {
                post { listener.onLive(true) }
            }

            override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
                post { listener.onEvent(type ?: "message", data) }
            }

            override fun onClosed(eventSource: EventSource) {
                post { listener.onLive(false) }
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                post { listener.onLive(false) }
            }
        })
    }

    /** Closes the stream; nothing more reaches the listener. */
    fun close() {
        closed = true
        main.removeCallbacksAndMessages(null)
        source.cancel()
    }

    private fun post(action: () -> Unit) {
        main.post {
            if (!closed) {
                action()
            }
        }
    }

    companion object {
        /** Opens the stream at path, relative to the API's base like the Retrofit APIs (e.g. `events/codes/...`). */
        @JvmStatic
        fun open(client: OkHttpClient, path: String, listener: Listener): EventStream =
            EventStream(client, path, listener)
    }
}
