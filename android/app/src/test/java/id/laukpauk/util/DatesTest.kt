package id.laukpauk.util

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.TimeZone

class DatesTest {

    private val zone = TimeZone.getDefault()

    @Before
    fun jakarta() = TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jakarta"))

    @After
    fun restore() = TimeZone.setDefault(zone)

    @Test
    fun `times are shown in the phone's zone, in Indonesian`() {
        assertEquals("24 Desember 2026 10:01", Dates.dateTime("2026-12-24T10:01:00.123456+07:00"))
        assertEquals("1 Agustus 2026 07:30", Dates.dateTime("2026-08-01T00:30:00Z"))
    }

    @Test
    fun `other text stays as it is`() {
        assertEquals("kemarin", Dates.dateTime("kemarin"))
        assertEquals("", Dates.dateTime(null))
    }
}
