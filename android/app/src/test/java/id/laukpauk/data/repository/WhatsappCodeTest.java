package id.laukpauk.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class WhatsappCodeTest {

    private static Map<String, Object> data(String expiredAt) {
        Map<String, Object> data = new HashMap<>();
        data.put("code", "123456");
        data.put("challenge", "c4ll3ng3");
        data.put("whatsapp", "https://wa.me/628116099887?text=Halo");
        data.put("expired_at", expiredAt);
        return data;
    }

    @Test
    public void parsesTheBackendsCode() {
        WhatsappCode otp = WhatsappCode.from(data("2026-12-09T10:42:00+07:00"));
        assertEquals("123456", otp.code);
        assertEquals("c4ll3ng3", otp.challenge);
        // an older backend answers only whatsapp: the link, through WhatsApp
        assertEquals("https://wa.me/628116099887?text=Halo", otp.link);
        assertFalse(otp.isTelegram());
        assertEquals(1796787720000L, otp.expiresAtMillis);
    }

    @Test
    public void parsesATelegramCode() {
        Map<String, Object> data = data("2026-12-09T10:42:00+07:00");
        data.put("channel", "telegram");
        data.put("link", "https://t.me/laukpauk_bot?start=123456");
        data.put("whatsapp", "https://t.me/laukpauk_bot?start=123456");
        WhatsappCode otp = WhatsappCode.from(data);
        assertTrue(otp.isTelegram());
        assertEquals("https://t.me/laukpauk_bot?start=123456", otp.link);
    }

    @Test
    public void refusesWhatIsntACode() {
        assertNull(WhatsappCode.from(null));
        assertNull(WhatsappCode.from(new HashMap<>()));
        assertNull(WhatsappCode.from(data("not a date")));
    }
}
