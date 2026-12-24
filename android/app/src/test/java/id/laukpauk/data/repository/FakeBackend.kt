package id.laukpauk.data.repository

import android.app.Application
import id.laukpauk.data.Resource
import id.laukpauk.data.local.FakeSharedPreferences
import id.laukpauk.data.local.Prefs
import id.laukpauk.data.local.SessionStore
import id.laukpauk.data.remote.ApiClient
import id.laukpauk.util.Json
import id.laukpauk.util.ServerPath
import java.io.IOException
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import okhttp3.Dispatcher
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer

/**
 * A backend in memory for testing repositories: `answer("GET buyer/cart", json)`, then call the repository made with
 * [deps] and look at its result and at [requests]. Everything runs at once, on the test's thread.
 */
class FakeBackend(scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined)) {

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
            if (chain.call().isCanceled()) {
                throw IOException("canceled")
            }
            val request = chain.request()
            val line = request.method + " " + request.url.toString().removePrefix(chainBase(request.url.toString()))
            val text = request.body?.let { b -> Buffer().also { b.writeTo(it) }.readUtf8() }
            requests += Sent(line, Json.parse(text))
            val key = line.takeIf { it in answers }
                ?: answers.keys.firstOrNull { it.endsWith("*") && line.startsWith(it.dropLast(1)) }
            if (key == null && strict) {
                throw AssertionError("no answer for $line") // an exception would count as being offline
            }
            val (code, json) = answers[key] ?: throw IOException("offline")
            val type = "text/event-stream".toMediaType().takeIf { "text/event-stream" in request.headers("Accept") }
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code).message("HTTP $code")
                .body(json.toResponseBody(type)).build()
        })
    }

    private val client = ApiClient(session, http)
    val deps = RepositoryDeps(Application(), client, session, prefs, scope)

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

    /** While true requests wait for [release]. */
    var isHeld = false
    private val held = mutableListOf<Runnable>()

    /** Answers the requests that waited. */
    fun release() {
        isHeld = false
        held.toList().also { held.clear() }.forEach { it.run() }
    }

    private inner class SameThread : AbstractExecutorService() {
        override fun execute(command: Runnable) {
            if (isHeld) held += command else command.run()
        }

        override fun shutdown() = Unit
        override fun shutdownNow(): List<Runnable> = emptyList()
        override fun isShutdown() = false
        override fun isTerminated() = false
        override fun awaitTermination(timeout: Long, unit: TimeUnit) = true
    }
}

/** What a repository's request answers. */
fun <T> resultOf(request: suspend () -> T): T = runBlocking(Dispatchers.Unconfined) { request() }

/**
 * Lets requests that failed go on: Retrofit throws their exception from another thread. Then idle the main looper. The
 * other threads of coroutines are only one in tests (see build.gradle), so what was started before is done after this.
 */
fun awaitFailures() = runBlocking(Dispatchers.Default) { }
