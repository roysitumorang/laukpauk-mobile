package id.laukpauk.ui.common

import android.os.Looper
import id.laukpauk.NoNetwork
import id.laukpauk.data.Resource
import id.laukpauk.data.repository.CodeWait
import id.laukpauk.data.repository.FakeBackend
import id.laukpauk.data.repository.WhatsappCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/** Waiting for the code the user sends from WhatsApp or Telegram; its event stream is offline. */
@RunWith(RobolectricTestRunner::class)
class CodeWatcherTest {

    private val scope = MainScope()
    private val backend = FakeBackend().apply { strict = false }
    private val watcher = CodeWatcher(scope, OkHttpClient.Builder().apply(backend.http).build())
    private val told = mutableListOf<CodeResult<String>>()
    private val asked = mutableListOf<CompletableDeferred<Resource<CodeWait<String>>>>()

    @After
    fun stop() = scope.cancel()

    private fun watch(minutes: Long = 5): WhatsappCode {
        val code = WhatsappCode("123456", "ch1", WhatsappCode.CHANNEL_WHATSAPP, "", System.currentTimeMillis() + minutes * 60_000)
        watcher.watch(code, { CompletableDeferred<Resource<CodeWait<String>>>().also { asked += it }.await() }) { told += it }
        return code
    }

    private fun pass(seconds: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))

    private fun answer(result: Resource<CodeWait<String>>) {
        asked.last().complete(result)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun answer(result: CodeWait<String>) = answer(Resource.success(result))

    @Test
    fun `asks every 2 seconds until the code came`() {
        assertSame(watch(), watcher.code.value)
        assertEquals(0, asked.size)
        pass(2)
        assertEquals(1, asked.size)
        pass(10) // no second question before the first is answered
        assertEquals(1, asked.size)
        answer(CodeWait.waiting())
        pass(2)
        answer(Resource.error("offline", 0)) // asked again
        pass(2)
        assertEquals(3, asked.size)
        answer(CodeWait.done("signed in"))
        assertEquals(listOf(CodeResult.Done("signed in")), told)
        assertNull(watcher.code.value)
        pass(60)
        assertEquals(3, asked.size)
    }

    @Test
    fun `an event that the code came asks at once`() {
        backend.answer("GET events/codes/ch1", "event: code\ndata: {\"state\":\"waiting\"}\n\n")
        watch()
        assertEquals(0, asked.size)
        watcher.stop()
        backend.answer("GET events/codes/ch1", "event: code\ndata: {\"state\":\"confirmed\"}\n\n")
        watch()
        pass(0)
        assertEquals(1, asked.size)
        answer(CodeWait.done("signed in"))
        assertEquals(listOf(CodeResult.Done("signed in")), told)
    }

    @Test
    fun `expired and refused codes are told and hidden`() {
        watch()
        pass(2)
        answer(CodeWait.expired())
        watch()
        pass(2)
        answer(CodeWait.refused("Nomor salah"))
        assertEquals(listOf(CodeResult.Expired, CodeResult.Refused("Nomor salah")), told)
        assertNull(watcher.code.value)
    }

    @Test
    fun `a code past its time expires without asking`() {
        watch(minutes = 0)
        pass(2)
        assertEquals(listOf(CodeResult.Expired), told)
        assertEquals(0, asked.size)
    }

    @Test
    fun `an answer for an older or hidden code is ignored`() {
        watch()
        pass(2)
        watch()
        answer(CodeWait.done("old"))
        pass(2)
        watcher.stop()
        answer(CodeWait.done("hidden"))
        assertEquals(emptyList<CodeResult<String>>(), told)
    }

    companion object {
        @BeforeClass
        @JvmStatic
        fun offline() = NoNetwork.install()
    }
}
