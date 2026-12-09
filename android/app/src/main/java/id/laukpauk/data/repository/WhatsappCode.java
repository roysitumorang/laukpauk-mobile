package id.laukpauk.data.repository;

import androidx.annotation.Nullable;

import java.time.OffsetDateTime;
import java.util.Map;

import id.laukpauk.util.Json;

/**
 * A code for the user to send from the account's WhatsApp, as the backend answers it: the code, a wa.me link that
 * opens WhatsApp with a message holding it, the challenge to poll with, and when it expires.
 */
public final class WhatsappCode {
    public final String code;
    public final String challenge;
    public final String whatsapp;
    public final long expiresAtMillis;

    public WhatsappCode(String code, String challenge, String whatsapp, long expiresAtMillis) {
        this.code = code;
        this.challenge = challenge;
        this.whatsapp = whatsapp;
        this.expiresAtMillis = expiresAtMillis;
    }

    /** From the backend's data ({@code code, challenge, whatsapp, expired_at}); null when it isn't one. */
    @Nullable
    public static WhatsappCode from(@Nullable Map<String, Object> data) {
        if (data == null) {
            return null;
        }
        String code = Json.str(data, "code", "");
        String challenge = Json.str(data, "challenge", "");
        String whatsapp = Json.str(data, "whatsapp", "");
        String expiredAt = Json.str(data, "expired_at", "");
        if (code.isEmpty() || challenge.isEmpty() || whatsapp.isEmpty() || expiredAt.isEmpty()) {
            return null;
        }
        long expires;
        try {
            expires = OffsetDateTime.parse(expiredAt).toInstant().toEpochMilli();
        } catch (RuntimeException e) {
            return null;
        }
        return new WhatsappCode(code, challenge, whatsapp, expires);
    }
}
