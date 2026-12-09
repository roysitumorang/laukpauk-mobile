package id.laukpauk.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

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
        assertEquals("https://wa.me/628116099887?text=Halo", otp.whatsapp);
        assertEquals(1796787720000L, otp.expiresAtMillis);
    }

    @Test
    public void refusesWhatIsntACode() {
        assertNull(WhatsappCode.from(null));
        assertNull(WhatsappCode.from(new HashMap<>()));
        assertNull(WhatsappCode.from(data("not a date")));
    }
}
