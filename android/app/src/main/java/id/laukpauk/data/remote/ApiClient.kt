package id.laukpauk.data.remote

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import id.laukpauk.data.local.SessionStore
import id.laukpauk.util.JsonTreeAdapter
import id.laukpauk.util.ServerPath
import java.io.File
import java.lang.reflect.Type
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import okhttp3.Cache
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

/**
 * Builds the single OkHttp client, Moshi instance and Retrofit for the backend at [ServerPath.apiBaseURL]. Feature
 * APIs are Retrofit interfaces in this package, created by the repositories with `retrofit.create(XxxApi::class.java)`.
 *
 * Request and response bodies are JSON. Every request to the backend automatically carries these headers
 * ([BackendInterceptor]):
 * - `X-Version-Code`: the app's build number;
 * - `X-Request-Id`: a random UUID v4, new for each request;
 * - `Authorization: Bearer <JWT>`: the stored session token, when signed in.
 *
 * Requests to other hosts get none of them.
 *
 * When the backend answers `401` (its JWT check: "missing or invalid API key", "JWT is expired", ...) to a signed-in
 * request, the stored session is forgotten and [sessionExpired] tells MainActivity, which sends the buyer to Login.
 */
class ApiClient internal constructor(session: SessionStore, configure: OkHttpClient.Builder.() -> Unit) {

    constructor(context: Context, session: SessionStore) : this(session, {
        // GET answers are kept with their ETag: unchanged data comes back as an empty 304
        cache(Cache(File(context.cacheDir, "http"), HTTP_CACHE_BYTES))
    })

    private val moshi: Moshi = createMoshi()
    private val sessionExpiredPending = AtomicBoolean()
    private val sessionExpired = MutableLiveData(false)
    private val okHttp: OkHttpClient
    private val retrofit: Retrofit

    init {
        val baseUrl = ServerPath.apiBaseURL.removeSuffix("/") + "/"
        val storedSession = object : BackendInterceptor.Session {
            override fun token(): String = session.authToken

            override fun expire(sentToken: String): Boolean = session.expireSignIn(sentToken)
        }
        okHttp = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(
                BackendInterceptor(baseUrl.toHttpUrlOrNull()?.host, session.buildNumber, storedSession) {
                    sessionExpiredPending.set(true)
                    sessionExpired.postValue(true)
                }
            )
            .apply(configure)
            .build()
        retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi).asLenient())
            .build()
    }

    /** Turns true when the backend refused the stored session; read it with [takeSessionExpired]. */
    fun sessionExpired(): LiveData<Boolean> = sessionExpired

    /** True once per refused session (so a re-created activity doesn't handle it again). */
    fun takeSessionExpired(): Boolean = sessionExpiredPending.getAndSet(false)

    fun retrofit(): Retrofit = retrofit

    fun okHttp(): OkHttpClient = okHttp

    /** Decodes JSON text into [type] (e.g. `Types.newParameterizedType(List::class.java, X::class.java)`); null for bad JSON. */
    fun <T> fromJson(json: String?, type: Type): T? {
        if (json.isNullOrBlank()) {
            return null
        }
        // outside the try: a type Moshi has no adapter for is a bug in the app, not bad JSON
        val adapter: JsonAdapter<T> = moshi.adapter(type)
        return try {
            adapter.lenient().fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    /** Converts an untyped tree (`Map`/`List`, see [id.laukpauk.util.Json]) into [type]; null when it doesn't fit. */
    fun <T> fromTree(tree: Any?, type: Type): T? {
        if (tree == null) {
            return null
        }
        val adapter: JsonAdapter<T> = moshi.adapter(type) // outside the try, as in fromJson
        return try {
            adapter.fromJsonValue(tree)
        } catch (e: Exception) {
            null
        }
    }

    /** Encodes [value] as JSON text using the adapter for [type]. */
    fun <T> toJson(value: T?, type: Type): String = moshi.adapter<T>(type).toJson(value)

    companion object {
        /** Size of the HTTP cache (ETag answers and the backend's photos' cache headers). */
        private const val HTTP_CACHE_BYTES = 20L * 1024 * 1024

        /** The app's Moshi configuration: untyped trees with Long whole numbers, lenient scalars and empty objects. */
        @JvmStatic
        fun createMoshi(): Moshi = Moshi.Builder()
            .add(Any::class.java, JsonTreeAdapter())
            .add(LenientJsonAdapterFactory())
            .build()
    }
}
