package id.laukpauk.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsappCodeTest {

    private fun data(expiredAt: String) = mapOf(
        "code" to "123456",
        "challenge" to "c4ll3ng3",
        "whatsapp" to "https://wa.me/628116099887?text=Halo",
        "expired_at" to expiredAt,
    )

    @Test
    fun parsesTheBackendsCode() {
        val otp = WhatsappCode.from(data("2026-12-09T10:42:00+07:00"))!!
        assertEquals("123456", otp.code)
        assertEquals("c4ll3ng3", otp.challenge)
        // an older backend answers only whatsapp: the link, through WhatsApp
        assertEquals("https://wa.me/628116099887?text=Halo", otp.link)
        assertFalse(otp.isTelegram)
        assertEquals(1796787720000L, otp.expiresAtMillis)
    }

    @Test
    fun parsesATelegramCode() {
        val link = "https://t.me/laukpauk_bot?start=123456"
        val data = data("2026-12-09T10:42:00+07:00") + mapOf("channel" to "telegram", "link" to link, "whatsapp" to link)
        val otp = WhatsappCode.from(data)!!
        assertTrue(otp.isTelegram)
        assertEquals(link, otp.link)
    }

    @Test
    fun refusesWhatIsntACode() {
        assertNull(WhatsappCode.from(null))
        assertNull(WhatsappCode.from(emptyMap<String, Any>()))
        assertNull(WhatsappCode.from(data("not a date")))
    }
}
