package id.laukpauk.data.remote

import java.util.UUID
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The headers of a backend request, and what a 401 does to the session. */
class BackendInterceptorTest {

    private class FakeSession(var stored: String) : BackendInterceptor.Session {
        val refused = mutableListOf<String>()

        override fun token(): String = stored

        override fun expire(sentToken: String): Boolean {
            refused += sentToken
            val had = stored.isNotEmpty()
            stored = ""
            return had
        }
    }

    private val session = FakeSession("jwt")
    private var expired = 0
    private var status = 200
    private lateinit var sent: Request

    /** Answers every request with [status], without a network. */
    private val client = OkHttpClient.Builder()
        .addInterceptor(BackendInterceptor("api.test", "60000", session) { expired++ })
        .addInterceptor { chain ->
            sent = chain.request()
            Response.Builder().request(sent).protocol(Protocol.HTTP_1_1).code(status).message("m")
                .body("{}".toResponseBody()).build()
        }
        .build()

    private fun call(url: String = "https://api.test/v1/buyer/cart", vararg headers: Pair<String, String>) {
        val request = Request.Builder().url(url)
        headers.forEach { (name, value) -> request.header(name, value) }
        client.newCall(request.build()).execute().close()
    }

    @Test
    fun aBackendRequestCarriesTheHeaders() {
        call()
        assertEquals("60000", sent.header("X-Version-Code"))
        assertEquals("application/json", sent.header("Accept"))
        assertEquals("Bearer jwt", sent.header("Authorization"))
        val id = sent.header("X-Request-Id")!!
        assertEquals(4, UUID.fromString(id).version())
        call()
        assertNotEquals(id, sent.header("X-Request-Id"))
    }

    @Test
    fun otherHostsGetNoneOfThem() {
        status = 401
        call("https://elsewhere.test/v1/buyer/cart")
        assertEquals(0, sent.headers.size)
        assertEquals(0, expired)
        assertEquals("jwt", session.stored)
    }

    @Test
    fun signedOutSendsNoAuthorization() {
        session.stored = ""
        call()
        assertNull(sent.header("Authorization"))
    }

    @Test
    fun aRequestKeepsItsOwnAccept() {
        call(headers = arrayOf("Accept" to "text/event-stream"))
        assertEquals("text/event-stream", sent.header("Accept"))
    }

    @Test
    fun a401ForgetsTheSessionOnce() {
        status = 401
        call()
        assertEquals(listOf("jwt"), session.refused)
        assertEquals(1, expired)
        call() // signed out by now: nothing left to forget
        assertEquals(listOf("jwt", ""), session.refused)
        assertEquals(1, expired)
    }

    @Test
    fun a401ToARequestWithItsOwnAuthorizationLeavesTheSession() {
        status = 401
        call(headers = arrayOf("Authorization" to "Bearer other"))
        assertEquals("Bearer other", sent.header("Authorization"))
        assertFalse(session.refused.isNotEmpty())
        assertEquals(0, expired)
    }

    @Test
    fun otherErrorsLeaveTheSession() {
        for (code in listOf(400, 403, 404, 500)) {
            status = code
            call()
        }
        assertEquals("jwt", session.stored)
        assertEquals(0, expired)
    }
}
