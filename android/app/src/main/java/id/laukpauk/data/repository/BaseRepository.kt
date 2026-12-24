package id.laukpauk.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import id.laukpauk.data.Resource
import id.laukpauk.data.local.Prefs
import id.laukpauk.data.local.SessionStore
import id.laukpauk.util.AppExecutors
import id.laukpauk.util.Json
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

/**
 * Common plumbing for repositories: creating Retrofit APIs and turning a [Call] into `LiveData<Resource<T>>` (or a
 * one-shot callback).
 *
 * A repository owns one feature's data: it talks to its Retrofit API, reads/writes the session in [SessionStore] /
 * [Prefs], and never touches the UI (no Context of an Activity, no dialogs, no navigation).
 */
abstract class BaseRepository protected constructor(@JvmField protected val deps: RepositoryDeps) {

    @JvmField protected val session: SessionStore = deps.session
    @JvmField protected val prefs: Prefs = deps.prefs
    @JvmField protected val executors: AppExecutors = deps.executors

    /** Maps a successful response body to the value the UI needs. */
    fun interface Mapper<T, R> {
        fun map(body: T?): R?
    }

    /** One-shot result callback, always invoked on the main thread. */
    fun interface ResultCallback<R> {
        fun onResult(result: Resource<R>)
    }

    /** `api(NotificationApi::class.java)`: the Retrofit implementation of a feature API. */
    protected fun <S> api(service: Class<S>): S = deps.apiClient.retrofit().create(service)

    /**
     * The stored session token (a JWT; "" when logged out). ApiClient sends it as `Authorization: Bearer <token>`;
     * repositories only use it to tell whether someone is signed in.
     */
    protected fun authToken(): String = session.authToken

    /** Enqueues the call and exposes LOADING, then SUCCESS (mapped body) or ERROR. */
    protected fun <T, R> load(call: Call<T>, mapper: Mapper<T, R>): LiveData<Resource<R>> {
        val live = MutableLiveData<Resource<R>>(Resource.loading())
        enqueue(call, mapper) { live.value = it }
        return live
    }

    protected fun <T> load(call: Call<T>): LiveData<Resource<T>> = load(call) { it }

    /** Enqueues the call and reports the result once, on the main thread. */
    protected fun <T, R> enqueue(call: Call<T>, mapper: Mapper<T, R>, callback: ResultCallback<R>) {
        call.enqueue(object : Callback<T> {
            override fun onResponse(call: Call<T>, response: Response<T>) {
                callback.onResult(resourceOf(response, mapper))
            }

            override fun onFailure(call: Call<T>, t: Throwable) {
                callback.onResult(Resource.error(t.message, 0))
            }
        })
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

        /** SUCCESS with the mapped body, or ERROR with the backend's reason (or the mapper's, when it throws). */
        internal fun <T, R> resourceOf(response: Response<T>, mapper: Mapper<T, R>): Resource<R> {
            if (!response.isSuccessful) {
                return Resource.error(errorMessage(response), response.code())
            }
            return try {
                Resource.success(mapper.map(response.body()))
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
