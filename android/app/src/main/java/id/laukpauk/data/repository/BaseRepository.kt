package id.laukpauk.data.repository

import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.local.Prefs
import id.laukpauk.data.local.SessionStore
import id.laukpauk.util.Json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import retrofit2.Response

/**
 * Common plumbing for repositories: creating Retrofit APIs and turning an answer into
 * a [Resource]. Every request is a `suspend` function, called on the main thread.
 *
 * A repository owns one feature's data: it talks to its Retrofit API, reads/writes the session in [SessionStore] /
 * [Prefs], and never touches the UI (no Context of an Activity, no dialogs, no navigation).
 */
abstract class BaseRepository protected constructor(protected val deps: RepositoryDeps) {

    protected val session: SessionStore = deps.session
    protected val prefs: Prefs = deps.prefs

    /** Ends with the app: for what no screen waits for. */
    protected val scope: CoroutineScope = deps.scope

    /** `api(NotificationApi::class.java)`: the Retrofit implementation of a feature API. */
    protected fun <S> api(service: Class<S>): S = deps.apiClient.retrofit().create(service)

    /**
     * The stored session token (a JWT; "" when logged out). ApiClient sends it as `Authorization: Bearer <token>`;
     * repositories only use it to tell whether someone is signed in.
     */
    protected fun authToken(): String = session.authToken

    /**
     * Asks the backend something: SUCCESS with what [map] makes of the answer's body, or ERROR. Stops when the screen
     * that asked is closed.
     */
    protected suspend fun <T, R> load(call: suspend () -> Response<T>, map: (T?) -> R?): Resource<R> = try {
        resourceOf(call(), map)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Resource.error(e.message, 0)
    }

    /**
     * As [load], for a request that changes something: it ends, and [map] stores what it answered, also when the
     * screen that asked is closed meanwhile.
     */
    protected suspend fun <T, R> send(call: suspend () -> Response<T>, map: (T?) -> R?): Resource<R> =
        toTheEnd { load(call, map) }

    /** Runs all of [block], also when the screen that asked is closed meanwhile; only the screen's part stops then. */
    protected suspend fun <T> toTheEnd(block: suspend () -> T): T {
        val result = withContext(NonCancellable) { block() }
        currentCoroutineContext().ensureActive()
        return result
    }

    companion object {

        /**
         * A JSON request body from alternating keys and values: `body("user_id", id, "code", code)`. Keys with a null
         * value are left out.
         */
        @JvmStatic
        protected fun body(vararg keysAndValues: Any?): MutableMap<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            for (i in 0 until keysAndValues.size - 1 step 2) {
                val value = keysAndValues[i + 1]
                if (value != null) {
                    map[keysAndValues[i].toString()] = value
                }
            }
            return map
        }

        /** SUCCESS with the mapped body, or ERROR with the backend's reason (or [map]'s, when it throws). */
        internal fun <T, R> resourceOf(response: Response<T>, map: (T?) -> R?): Resource<R> {
            if (!response.isSuccessful) {
                return Resource.error(errorMessage(response), response.code())
            }
            return try {
                Resource.success(map(response.body()))
            } catch (e: RuntimeException) {
                Resource.error(e.message, response.code())
            }
        }

        /**
         * The reason of a failed (non-2xx) response: the `message` of the backend's JSON error body when there is
         * one, otherwise the HTTP status text.
         */
        private fun errorMessage(response: Response<*>): String {
            val message = try {
                response.errorBody()?.use { Json.str(Json.obj(Json.parse(it.string())), "message") }
            } catch (e: Exception) {
                null // fall through to the status text
            }
            return if (message.isNullOrEmpty()) response.message() else message
        }
    }
}
