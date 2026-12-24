package id.laukpauk.ui.common

import android.net.Uri
import id.laukpauk.data.Resource
import id.laukpauk.data.remote.StreamEvent
import id.laukpauk.data.remote.eventStream
import id.laukpauk.data.repository.CodeWait
import id.laukpauk.data.repository.WhatsappCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import org.json.JSONException
import org.json.JSONObject

/** What became of a code. */
sealed interface CodeResult<out T> {
    data class Done<T>(val value: T?) : CodeResult<T>

    /** Expired, or replaced by a newer code: ask for a new one. */
    data object Expired : CodeResult<Nothing>

    /** Refused for another reason, with the backend's message. */
    data class Refused(val message: String) : CodeResult<Nothing>
}

/**
 * Waits, in a ViewModel's [scope], for a code that the user sends from the account's WhatsApp or Telegram; [CodePanel]
 * shows it. Polls every [POLL_MS] until it came or expired. The code's event stream (`GET /v1/events/codes/:challenge`)
 * says at once when it came, which polls right away; while the stream is open the polls are only every
 * [STREAM_POLL_MS], in case an event is lost. A poll that fails to connect is simply asked again.
 *
 * The code usually comes while the user is still in WhatsApp or Telegram: send the result to the screen as an event
 * (see [OnEach]), which arrives once it is visible again.
 */
class CodeWatcher(private val scope: CoroutineScope, private val client: OkHttpClient) {

    private val _code = MutableStateFlow<WhatsappCode?>(null)

    /** The code being waited for; null when there is none. */
    val code: StateFlow<WhatsappCode?> = _code.asStateFlow()

    private var job: Job? = null

    /** Shows [code] and asks [poll] where it stands until there is a result. */
    fun <T> watch(code: WhatsappCode, poll: suspend () -> Resource<CodeWait<T>>, onResult: (CodeResult<T>) -> Unit) {
        stop()
        _code.value = code
        job = scope.launch {
            val result = waitFor(code, poll)
            _code.value = null
            onResult(result)
        }
    }

    /** Hides the code and stops waiting. */
    fun stop() {
        job?.cancel()
        _code.value = null
    }

    private suspend fun <T> waitFor(
        code: WhatsappCode,
        poll: suspend () -> Resource<CodeWait<T>>,
    ): CodeResult<T> = coroutineScope {
        val events = CodeEvents()
        val listening = launch { events.listen(eventStream(client, "events/codes/" + Uri.encode(code.challenge))) }
        var result: CodeResult<T>? = null
        var pause = POLL_MS
        while (result == null) {
            withTimeoutOrNull(pause) { events.came.receive() }
            result = if (System.currentTimeMillis() >= code.expiresAtMillis) CodeResult.Expired else resultOf(poll())
            // not past the code's expiry, which is told at once
            val untilExpiry = (code.expiresAtMillis - System.currentTimeMillis()).coerceAtLeast(0)
            pause = minOf(if (events.isLive) STREAM_POLL_MS else POLL_MS, untilExpiry)
        }
        listening.cancel()
        result
    }

    /** Null: still waiting, or asked without an answer. */
    private fun <T> resultOf(answer: Resource<CodeWait<T>>): CodeResult<T>? {
        val wait = answer.data?.takeIf { answer.isSuccess } ?: return null
        return when (wait.state) {
            CodeWait.State.WAITING -> null
            CodeWait.State.DONE -> CodeResult.Done(wait.value)
            CodeWait.State.EXPIRED -> CodeResult.Expired
            CodeWait.State.REFUSED -> CodeResult.Refused(wait.message)
        }
    }

    /** What the code's stream says. */
    private class CodeEvents {
        /** The code came: poll at once. */
        val came = Channel<Unit>(Channel.CONFLATED)
        var isLive = false

        suspend fun listen(stream: Flow<StreamEvent>) {
            stream.collect { event ->
                isLive = true
                if (event is StreamEvent.Message && event.name == "code" && stateOf(event.data) != WAITING) {
                    came.trySend(Unit)
                }
            }
            isLive = false
        }

        private fun stateOf(json: String): String = try {
            JSONObject(json).optString("state", WAITING)
        } catch (e: JSONException) {
            WAITING
        }
    }

    private companion object {
        const val WAITING = "waiting"
        const val POLL_MS = 2000L
        const val STREAM_POLL_MS = 15000L
    }
}
