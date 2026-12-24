package id.laukpauk.data.repository

import android.app.Application
import id.laukpauk.data.Resource
import id.laukpauk.data.local.FakeSharedPreferences
import id.laukpauk.data.local.Prefs
import id.laukpauk.data.local.SessionStore
import id.laukpauk.data.remote.ApiClient
import id.laukpauk.util.AppExecutors
import id.laukpauk.util.Json
import id.laukpauk.util.ServerPath
import java.io.IOException
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.TimeUnit
import okhttp3.Dispatcher
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer

/**
 * A backend in memory for testing repositories: `answer("GET buyer/cart", json)`, then call the repository made with
 * [deps] and look at its result and at [requests]. Everything runs at once, on the test's thread.
 */
class FakeBackend {

    /** A request without an answer fails the test; otherwise it is offline. */
    var strict = true

    /** A request the app sent: `POST buyer/cart`, its body as an untyped tree (null when it had none). */
    data class Sent(val line: String, val body: Any?)

    /** Where the app's API is; full URLs (next pages) start with it. */
    val base = ServerPath.apiBaseURL.removeSuffix("/") + "/"
    val requests = mutableListOf<Sent>()
    val lines: List<String>
        get() = requests.map { it.line }

    /** The phone's stored values. */
    val stored = FakeSharedPreferences()
    val prefs = Prefs(stored, FakeSharedPreferences())
    val session = SessionStore(prefs)
    private val answers = mutableMapOf<String, Pair<Int, String>?>()

    /** Makes an HTTP client talk to this backend. */
    val http: OkHttpClient.Builder.() -> Unit = {
        dispatcher(Dispatcher(SameThread()))
        addInterceptor(Interceptor { chain ->
            val request = chain.request()
            val line = request.method + " " + request.url.toString().removePrefix(chainBase(request.url.toString()))
            val text = request.body?.let { b -> Buffer().also { b.writeTo(it) }.readUtf8() }
            requests += Sent(line, Json.parse(text))
            val key = line.takeIf { it in answers }
                ?: answers.keys.firstOrNull { it.endsWith("*") && line.startsWith(it.dropLast(1)) }
            check(key != null || !strict) { "no answer for $line" }
            val (code, json) = answers[key] ?: throw IOException("offline")
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code).message("HTTP $code")
                .body(json.toResponseBody()).build()
        })
    }

    private val client = ApiClient(session, http)
    val deps = RepositoryDeps(Application(), client, session, prefs, AppExecutors())

    /** The base as OkHttp writes it (its host in lower case). */
    private fun chainBase(url: String): String = url.take(base.length).takeIf { it.equals(base, true) } ?: ""

    /** Answers [line] (`GET buyer/cart?x=1`; one ending in `*` answers all that start so) with [json] from now on. */
    fun answer(line: String, json: String, code: Int = 200) {
        answers[line] = code to json
    }

    /** [line] fails without an answer. */
    fun offline(line: String) {
        answers[line] = null
    }

    fun signIn(vararg user: Any?) = session.saveSignIn("jwt", null, Json.of("id", "u1", *user))

    private class SameThread : AbstractExecutorService() {
        override fun execute(command: Runnable) = command.run()
        override fun shutdown() = Unit
        override fun shutdownNow(): List<Runnable> = emptyList()
        override fun isShutdown() = false
        override fun isTerminated() = false
        override fun awaitTermination(timeout: Long, unit: TimeUnit) = true
    }
}

/** The one result of a repository call with a callback. */
fun <R> resultOf(call: (BaseRepository.ResultCallback<R>) -> Unit): Resource<R> {
    val results = mutableListOf<Resource<R>>()
    call { results += it }
    return results.single()
}
