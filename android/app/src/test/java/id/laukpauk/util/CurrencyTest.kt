package id.laukpauk.util

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyTest {

    @Test
    fun rupiah() {
        assertEquals("Rp. 0", Currency.formatRupiah(0, 0))
        assertEquals("Rp. 500", Currency.formatRupiah(500, 0))
        assertEquals("Rp. 15.000", Currency.formatRupiah(15000, 0))
        assertEquals("Rp. 1.234.567.890", Currency.formatRupiah(1234567890, 0))
        assertEquals("-Rp. 15.000", Currency.formatRupiah(-15000, 0))
        assertEquals("Rp. 15.000,00", Currency.formatRupiah(15000, 2))
    }

    @Test
    fun units() {
        assertEquals("15.000", Currency.formatUnit(15000))
        assertEquals("15.000 kg", Currency.formatUnit(15000, "kg"))
        assertEquals("15.000", Currency.formatUnit(15000, null))
        assertEquals("15.000 ", Currency.formatUnit(15000, ""))
        assertEquals("-5 %", Currency.formatUnit(-5, "%"))
    }

    @Test
    fun ignoresThePhonesLanguage() {
        val phone = Locale.getDefault()
        try {
            for (locale in listOf(Locale.US, Locale.GERMANY, Locale.forLanguageTag("ar-EG"))) {
                Locale.setDefault(locale)
                assertEquals("$locale", "Rp. 15.000", Currency.formatRupiah(15000, 0))
            }
        } finally {
            Locale.setDefault(phone)
        }
    }
}
