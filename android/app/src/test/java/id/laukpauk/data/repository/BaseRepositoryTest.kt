package id.laukpauk.data.repository

import id.laukpauk.data.Resource
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

/** What a repository makes of the backend's answer. */
class BaseRepositoryTest {

    private fun refused(code: Int, body: String, status: String = "Status"): Resource<Int> {
        val raw = okhttp3.Response.Builder().request(Request.Builder().url("https://api.test/").build())
            .protocol(Protocol.HTTP_1_1).code(code).message(status).build()
        return BaseRepository.resourceOf(Response.error<String>(body.toResponseBody(), raw)) { 1 }
    }

    @Test
    fun aSuccessfulAnswerIsMapped() {
        val r = BaseRepository.resourceOf(Response.success("12")) { body: String? -> body!!.length }
        assertTrue(r.isSuccess)
        assertEquals(2, r.data)
        assertEquals(200, r.code)
    }

    @Test
    fun anEmptyAnswerReachesTheMapperAsNull() {
        val r = BaseRepository.resourceOf(Response.success<String>(204, null)) { body: String? -> body == null }
        assertTrue(r.isSuccess)
        assertEquals(true, r.data)
    }

    @Test
    fun aMapperThatThrowsIsAnError() {
        val r = BaseRepository.resourceOf<String, Int>(Response.success("x")) { throw IllegalStateException("odd answer") }
        assertTrue(r.isError)
        assertEquals("odd answer", r.message)
        assertEquals(200, r.code)
        assertNull(r.data)
    }

    @Test
    fun aRefusedAnswerCarriesTheBackendsReason() {
        val r = refused(422, """{"message":"wallet: not empty"}""")
        assertTrue(r.isError)
        assertEquals(422, r.code)
        assertEquals("wallet: not empty", r.message)
    }

    @Test
    fun withoutAReasonItIsTheHttpStatus() {
        for (body in listOf("", "<html>", "[]", "{}", """{"message":""}""", """{"message":null}""")) {
            assertEquals(body, "Bad Gateway", refused(502, body, "Bad Gateway").message)
        }
    }
}
