package id.laukpauk.data.repository;

import androidx.annotation.Nullable;

import java.time.OffsetDateTime;
import java.util.Map;

import id.laukpauk.util.Json;

/**
 * A code for the user to send from the account's WhatsApp or Telegram, as the backend answers it: the code, the
 * channel ({@link #CHANNEL_WHATSAPP} or {@link #CHANNEL_TELEGRAM}, the backend's MESSAGING_CHANNEL), a link that
 * opens the app with it (a wa.me message, or the store's bot started with the code), the challenge to poll with,
 * and when it expires.
 */
public final class WhatsappCode {
    public static final String CHANNEL_WHATSAPP = "whatsapp";
    public static final String CHANNEL_TELEGRAM = "telegram";

    public final String code;
    public final String challenge;
    public final String channel;
    public final String link;
    public final long expiresAtMillis;

    public WhatsappCode(String code, String challenge, String channel, String link, long expiresAtMillis) {
        this.code = code;
        this.challenge = challenge;
        this.channel = channel;
        this.link = link;
        this.expiresAtMillis = expiresAtMillis;
    }

    /** The code goes through Telegram rather than WhatsApp. */
    public boolean isTelegram() {
        return CHANNEL_TELEGRAM.equals(channel);
    }

    /**
     * From the backend's data ({@code code, challenge, channel, link, expired_at}); an older backend answers only
     * {@code whatsapp} for the link, meaning WhatsApp. Null when it isn't one.
     */
    @Nullable
    public static WhatsappCode from(@Nullable Map<String, Object> data) {
        if (data == null) {
            return null;
        }
        String code = Json.str(data, "code", "");
        String challenge = Json.str(data, "challenge", "");
        String link = Json.str(data, "link", "");
        if (link.isEmpty()) {
            link = Json.str(data, "whatsapp", "");
        }
        String channel = CHANNEL_TELEGRAM.equals(Json.str(data, "channel", "")) ? CHANNEL_TELEGRAM : CHANNEL_WHATSAPP;
        String expiredAt = Json.str(data, "expired_at", "");
        if (code.isEmpty() || challenge.isEmpty() || link.isEmpty() || expiredAt.isEmpty()) {
            return null;
        }
        long expires;
        try {
            expires = OffsetDateTime.parse(expiredAt).toInstant().toEpochMilli();
        } catch (RuntimeException e) {
            return null;
        }
        return new WhatsappCode(code, challenge, channel, link, expires);
    }
}
