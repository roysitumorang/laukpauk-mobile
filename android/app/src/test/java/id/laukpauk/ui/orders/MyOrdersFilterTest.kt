package id.laukpauk.ui.orders

import id.laukpauk.data.model.orders.BuyerTransaction
import id.laukpauk.util.Dates
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.util.TimeZone

/** The list's filters: tab statuses and the created_at bounds; the status steps. */
class MyOrdersFilterTest {

    private val saved = TimeZone.getDefault()

    @Before
    fun jakarta() = TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jakarta"))

    @After
    fun restore() = TimeZone.setDefault(saved)

    @Test
    fun `tabs filter by status`() {
        assertEquals(listOf(null, null, 0, 1, 3, 4, 7, 8), OrderTab.entries.map { it.status })
    }

    @Test
    fun `dates are the whole local days in UTC`() {
        assertEquals("2026-11-24T17:00:00Z", MyOrdersViewModel.dayStart(LocalDate.of(2026, 11, 25)))
        assertEquals("2026-11-26T16:59:59Z", MyOrdersViewModel.dayEnd(LocalDate.of(2026, 11, 26)))
        assertNull(MyOrdersViewModel.dayStart(null))
        assertNull(MyOrdersViewModel.dayEnd(null))
    }

    @Test
    fun `steps reached`() {
        assertEquals(0, stepsReached(BuyerTransaction.STATUS_PENDING))
        assertEquals(1, stepsReached(BuyerTransaction.STATUS_PAID))
        assertEquals(2, stepsReached(BuyerTransaction.STATUS_PROCESSED))
        assertEquals(3, stepsReached(BuyerTransaction.STATUS_SHIPPED))
        assertEquals(4, stepsReached(BuyerTransaction.STATUS_COMPLETED))
        assertEquals(0, stepsReached(BuyerTransaction.STATUS_CANCELLED))
    }

    @Test
    fun `reads RFC 3339 with fractions and offset`() {
        assertEquals("26 November 2026 07:00", Dates.format("2026-11-26T07:00:00.123+07:00", "d MMMM yyyy HH:mm"))
        assertEquals("26 November 2026 07:00", Dates.format("2026-11-26T00:00:00Z", "d MMMM yyyy HH:mm"))
        assertEquals("", Dates.format(null, "HH:mm"))
        assertEquals("", Dates.format("besok", "HH:mm"))
        assertEquals("besok", Dates.dateTime("besok"))
    }
}
