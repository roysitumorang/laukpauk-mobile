package id.laukpauk.data.repository

import id.laukpauk.util.Json
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

/**
 * A code for the user to send from the account's WhatsApp or Telegram, as the backend answers it: the code, the
 * channel ([CHANNEL_WHATSAPP] or [CHANNEL_TELEGRAM], the backend's MESSAGING_CHANNEL), a link that opens the app with
 * it (a wa.me message, or the store's bot started with the code), the challenge to poll with, and when it expires.
 */
class WhatsappCode(
    @JvmField val code: String,
    @JvmField val challenge: String,
    @JvmField val channel: String,
    @JvmField val link: String,
    @JvmField val expiresAtMillis: Long,
) {

    /** The code goes through Telegram rather than WhatsApp. */
    val isTelegram: Boolean
        get() = channel == CHANNEL_TELEGRAM

    companion object {
        const val CHANNEL_WHATSAPP = "whatsapp"
        const val CHANNEL_TELEGRAM = "telegram"

        /**
         * From the backend's data (`code, challenge, channel, link, expired_at`); an older backend answers only
         * `whatsapp` for the link, meaning WhatsApp. Null when it isn't one.
         */
        @JvmStatic
        fun from(data: Map<String, *>?): WhatsappCode? {
            val code = Json.str(data, "code")
            val challenge = Json.str(data, "challenge")
            val link = Json.str(data, "link").ifEmpty { Json.str(data, "whatsapp") }
            if (code.isEmpty() || challenge.isEmpty() || link.isEmpty()) {
                return null
            }
            val channel = if (Json.str(data, "channel") == CHANNEL_TELEGRAM) CHANNEL_TELEGRAM else CHANNEL_WHATSAPP
            val expiresAt = try {
                OffsetDateTime.parse(Json.str(data, "expired_at")).toInstant().toEpochMilli()
            } catch (e: DateTimeParseException) {
                return null
            }
            return WhatsappCode(code, challenge, channel, link, expiresAt)
        }
    }
}
