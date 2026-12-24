package id.laukpauk.ui.common

import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import id.laukpauk.LaukpaukApp
import id.laukpauk.NoNetwork
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.repository.BaseRepository.ResultCallback
import id.laukpauk.data.repository.CodeWait
import id.laukpauk.data.repository.WhatsappCode
import id.laukpauk.databinding.ViewWhatsappCodeBinding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** Waiting for the code the user sends from WhatsApp or Telegram. */
@RunWith(RobolectricTestRunner::class)
@Config(application = LaukpaukApp::class)
class WhatsappCodePanelTest {

    class Host : Fragment() {
        lateinit var binding: ViewWhatsappCodeBinding

        override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
            binding = ViewWhatsappCodeBinding.inflate(inflater, container, false)
            return binding.root
        }
    }

    private val controller = Robolectric.buildActivity(AppCompatActivity::class.java)
    private val host = Host()
    private lateinit var panel: WhatsappCodePanel
    private val told = mutableListOf<String>()
    private val asked = mutableListOf<ResultCallback<CodeWait<String>>>()

    @Before
    fun open() {
        controller.get().setTheme(R.style.AppTheme)
        controller.setup()
        controller.get().supportFragmentManager.beginTransaction().add(android.R.id.content, host).commitNow()
        panel = WhatsappCodePanel(host, host.binding)
    }

    private fun show(channel: String = WhatsappCode.CHANNEL_WHATSAPP, minutes: Long = 5) {
        val code = WhatsappCode("123456", "ch1", channel, "https://wa.me/1", System.currentTimeMillis() + minutes * 60_000)
        panel.show(code, { asked += it }, object : WhatsappCodePanel.Listener<String> {
            override fun onDone(value: String?) {
                told += "done $value"
            }

            override fun onExpired() {
                told += "expired"
            }

            override fun onRefused(message: String) {
                told += "refused $message"
            }
        })
    }

    private fun pass(seconds: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))

    private fun answer(result: CodeWait<String>) = asked.last().onResult(Resource.success(result))

    @Test
    fun `asks every 2 seconds until the code came`() {
        show()
        assertTrue(panel.isShown)
        assertEquals("123 456", host.binding.whatsappCodeDigits.text.toString())
        assertEquals("Kirim lewat WhatsApp", host.binding.whatsappCodeSend.text.toString())
        assertEquals(0, asked.size)
        pass(2)
        assertEquals(1, asked.size)
        pass(10) // no second question before the first is answered
        assertEquals(1, asked.size)
        answer(CodeWait.waiting())
        pass(2)
        asked.last().onResult(Resource.error("offline", 0)) // asked again
        pass(2)
        assertEquals(3, asked.size)
        answer(CodeWait.done("signed in"))
        assertEquals(listOf("done signed in"), told)
        assertFalse(panel.isShown)
        pass(60)
        assertEquals(3, asked.size)
    }

    @Test
    fun `expired and refused codes are told and hidden`() {
        show()
        pass(2)
        answer(CodeWait.expired())
        show()
        pass(2)
        answer(CodeWait.refused("Nomor salah"))
        assertEquals(listOf("expired", "refused Nomor salah"), told)
        assertFalse(panel.isShown)
    }

    @Test
    fun `a code past its time expires without asking`() {
        show(minutes = 0)
        pass(2)
        assertEquals(listOf("expired"), told)
        assertEquals(0, asked.size)
    }

    @Test
    fun `an answer for an older or hidden code is ignored`() {
        show()
        pass(2)
        show()
        answer(CodeWait.done("old"))
        pass(2)
        panel.hide()
        answer(CodeWait.done("hidden"))
        assertEquals(emptyList<String>(), told)
    }

    @Test
    fun `the result waits until the user is back in the app`() {
        show()
        pass(2)
        controller.pause().stop()
        answer(CodeWait.done("signed in"))
        assertEquals(emptyList<String>(), told)
        controller.restart().start()
        assertEquals(listOf("done signed in"), told)
    }

    @Test
    fun `Telegram's button also copies the code`() {
        show(WhatsappCode.CHANNEL_TELEGRAM)
        host.binding.whatsappCodeSend.performClick()
        val clipboard = controller.get().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("123456", clipboard.primaryClip!!.getItemAt(0).text.toString())
        assertEquals("https://wa.me/1", shadowOf(controller.get()).nextStartedActivity.dataString)
    }

    companion object {
        @BeforeClass
        @JvmStatic
        fun offline() = NoNetwork.install()
    }
}
