package id.laukpauk.ui.common

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import id.laukpauk.R
import id.laukpauk.data.Resource
import id.laukpauk.data.remote.EventStream
import id.laukpauk.data.repository.BaseRepository.ResultCallback
import id.laukpauk.data.repository.CodeWait
import id.laukpauk.data.repository.WhatsappCode
import id.laukpauk.databinding.ViewWhatsappCodeBinding
import id.laukpauk.di.AppContainer
import org.json.JSONException
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shows a code for the user to send from the account's WhatsApp or Telegram, as the code's channel says
 * (`view_whatsapp_code`), and polls every [POLL_MILLIS] until it came, expired or the screen went.
 * The code's event stream (`GET /v1/events/codes/:challenge`) says at once when it came, which polls right
 * away; while the stream is open the polls are only every [STREAM_POLL_MILLIS], in case an event is lost.
 * "Kirim lewat WhatsApp" opens WhatsApp with the message already written; "Kirim lewat Telegram" opens the store's
 * bot started with the code; that copies the code too, to paste when Telegram drops it from the link. A poll that
 * fails to connect is simply asked again. The code usually comes while the user is still in WhatsApp or Telegram,
 * where the screen can't navigate (Navigation ignores it once the state is saved): what became of it is told once
 * the screen is visible again.
 */
class WhatsappCodePanel(private val fragment: Fragment, private val binding: ViewWhatsappCodeBinding) {

    /** Asks the backend once where the code stands. */
    fun interface Poll<T> {
        fun poll(callback: ResultCallback<CodeWait<T>>)
    }

    /** What became of the code. */
    interface Listener<T> {
        fun onDone(value: T?)

        /** expired, or replaced by a newer code: ask for a new one */
        fun onExpired()

        /** refused for another reason, with the backend's message */
        fun onRefused(message: String)
    }

    private val handler = Handler(Looper.getMainLooper())

    /** bumped by every show and hide, so a poll answering for an older code is ignored */
    private var generation = 0

    /** the text above the code, with the app's name as %1$s */
    @StringRes
    private var note = R.string.whatsapp_code_note

    /** the shown code's event stream, while it is open */
    private var events: EventStream? = null
    private var live = false

    val isShown: Boolean
        get() = binding.whatsappCodeRoot.isVisible

    /** Replaces the text above the code; note takes the app's name as %1$s. */
    fun setNote(@StringRes note: Int) {
        this.note = note
    }

    /** Shows [otp] and polls until it came (onDone), expired (onExpired) or was refused (onRefused). */
    fun <T> show(otp: WhatsappCode, poll: Poll<T>, listener: Listener<T>) {
        val shown = ++generation
        handler.removeCallbacksAndMessages(null)
        val app = fragment.getString(
            if (otp.isTelegram) R.string.messaging_app_telegram else R.string.messaging_app_whatsapp,
        )
        val until = SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID")).format(Date(otp.expiresAtMillis))
        binding.whatsappCodeNote.text = fragment.getString(note, app)
        binding.whatsappCodeDigits.text =
            if (otp.code.length == 6) otp.code.substring(0, 3) + " " + otp.code.substring(3) else otp.code
        binding.whatsappCodeSend.text = fragment.getString(R.string.whatsapp_code_send, app)
        binding.whatsappCodeStatus.text = fragment.getString(R.string.whatsapp_code_waiting, app, until)
        binding.whatsappCodeSend.setOnClickListener { send(otp, app) }
        binding.whatsappCodeRoot.isVisible = true
        listen(shown, otp, poll, listener)
        schedule(shown, otp, poll, listener, POLL_MILLIS)
    }

    private fun send(otp: WhatsappCode, app: String) {
        if (otp.isTelegram) {
            fragment.requireContext().getSystemService<ClipboardManager>()?.let {
                it.setPrimaryClip(ClipData.newPlainText(app, otp.code))
                Toast.makeText(fragment.requireContext(), R.string.whatsapp_code_copied, Toast.LENGTH_LONG).show()
            }
        }
        try {
            fragment.startActivity(Intent(Intent.ACTION_VIEW, otp.link.toUri()))
        } catch (e: ActivityNotFoundException) {
            Messages.snack(fragment, fragment.getString(R.string.whatsapp_code_no_app, app))
        }
    }

    /** Hides the code and stops polling; call it from onDestroyView too. */
    fun hide() {
        generation++
        handler.removeCallbacksAndMessages(null)
        closeEvents()
        binding.whatsappCodeRoot.isVisible = false
    }

    /** Opens the code's event stream: a state other than "waiting" polls at once. */
    private fun <T> listen(shown: Int, otp: WhatsappCode, poll: Poll<T>, listener: Listener<T>) {
        closeEvents()
        events = EventStream.open(
            AppContainer.from(fragment.requireContext()).apiClient.okHttp(),
            "events/codes/" + Uri.encode(otp.challenge),
            object : EventStream.Listener {
                override fun onEvent(name: String, data: String) {
                    if (shown != generation || name != "code") {
                        return
                    }
                    live = true
                    val state = try {
                        JSONObject(data).optString("state", "waiting")
                    } catch (e: JSONException) {
                        "waiting"
                    }
                    if (state == "waiting") {
                        return
                    }
                    closeEvents()
                    handler.removeCallbacksAndMessages(null)
                    schedule(shown, otp, poll, listener, 0)
                }

                override fun onLive(live: Boolean) {
                    if (shown == generation) {
                        this@WhatsappCodePanel.live = live
                    }
                }
            },
        )
    }

    private fun closeEvents() {
        events?.close()
        events = null
        live = false
    }

    private fun <T> schedule(shown: Int, otp: WhatsappCode, poll: Poll<T>, listener: Listener<T>, delay: Long) {
        handler.postDelayed({
            if (shown != generation || !fragment.isAdded) {
                return@postDelayed
            }
            if (System.currentTimeMillis() >= otp.expiresAtMillis) {
                hide()
                whenVisible { listener.onExpired() }
                return@postDelayed
            }
            poll.poll { answer(shown, otp, poll, listener, it) }
        }, delay)
    }

    private fun <T> answer(
        shown: Int,
        otp: WhatsappCode,
        poll: Poll<T>,
        listener: Listener<T>,
        answer: Resource<CodeWait<T>>,
    ) {
        if (shown != generation || !fragment.isAdded) {
            return
        }
        val result = answer.data
        if (!answer.isSuccess || result == null || result.state == CodeWait.State.WAITING) {
            // not past the code's expiry, which is told at once
            val untilExpiry = (otp.expiresAtMillis - System.currentTimeMillis()).coerceAtLeast(0)
            schedule(shown, otp, poll, listener, minOf(if (live) STREAM_POLL_MILLIS else POLL_MILLIS, untilExpiry))
            return
        }
        hide()
        whenVisible {
            when (result.state) {
                CodeWait.State.DONE -> listener.onDone(result.value)
                CodeWait.State.EXPIRED -> listener.onExpired()
                else -> listener.onRefused(result.message)
            }
        }
    }

    /**
     * Runs [action] now when the screen is started, otherwise once it starts again (the user back from WhatsApp or
     * Telegram); dropped when the screen goes first.
     */
    private fun whenVisible(action: () -> Unit) {
        if (!fragment.isAdded || fragment.view == null) {
            return
        }
        val lifecycle = fragment.viewLifecycleOwner.lifecycle
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            action()
            return
        }
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                lifecycle.removeObserver(this)
                if (fragment.isAdded) {
                    action()
                }
            }

            override fun onDestroy(owner: LifecycleOwner) {
                lifecycle.removeObserver(this)
            }
        })
    }

    private companion object {
        const val POLL_MILLIS = 2000L
        const val STREAM_POLL_MILLIS = 15000L
    }
}
