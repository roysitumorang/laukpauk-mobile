package id.laukpauk.data.model.delivery

import id.laukpauk.data.remote.ApiClient
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** `GET buyer/delivery_plans/now` -> schedule tiles. */
class DeliveryPlansTest {

    private val jakarta = ZoneId.of("Asia/Jakarta")
    private val now = ZonedDateTime.of(2026, 11, 20, 7, 30, 0, 0, jakarta)

    private fun parse(json: String): DeliveryPlan? =
        ApiClient.createMoshi().adapter(DeliveryResponses.PlanNow::class.java).fromJson(json)!!.data

    @Test
    fun deliveryTimesBecomeTiles() {
        val plan = parse(
            """{"status_code":200,"data":{"id":"p1","record_status":0,"name":"Weekday pagi","weekday":1,
                "transaction_window_min":"2026-11-20T00:00:00+07:00",
                "transaction_window_max":"2026-11-20T08:00:00+07:00",
                "delivery_time_interval":"1h0m0s","same_day":true,"next_day":true,
                "delivery_times":["2026-11-20T07:00:00+07:00","2026-11-20T10:00:00+07:00",null,"soon",
                "2026-11-21T16:00:00+07:00","2026-11-22T19:00:00+07:00","2026-11-24T08:00:00+07:00"]}}"""
        )
        val tiles = DeliveryPlans.toSchedules(plan, now)
        assertEquals(5, tiles.size)

        val past = tiles[0]
        assertEquals("Hari ini", past.day)
        assertEquals("Pagi", past.session)
        assertEquals("07:00 - 08:00", past.timeRange)
        assertFalse(past.isSelectable)

        val today = tiles[1]
        assertTrue(today.isSelectable)
        assertEquals("2026-11-20T10:00:00+07:00", today.code)
        assertEquals("2026-11-20T10:00:00+07:00", today.raw[DeliverySchedule.KEY_DELIVERY_TIME])
        assertEquals("p1", today.raw["delivery_plan_id"])
        assertEquals("2026-11-20T10:00:00+07:00", today.readable())

        assertEquals("Besok", tiles[2].day)
        assertEquals("Sore", tiles[2].session)
        assertEquals("Lusa", tiles[3].day)
        assertEquals("Malam", tiles[3].session)
        assertEquals("Sel, 24 Nov", tiles[4].day)
    }

    @Test
    fun savedScheduleIsOpenWhileItIsAnOptionNotStarted() {
        val plan = parse(
            """{"data":{"id":"p1","delivery_time_interval":"1h0m0s",
                "delivery_times":["2026-11-20T07:00:00+07:00","2026-11-20T10:00:00+07:00"]}}"""
        )
        assertTrue(DeliveryPlans.isOpen(plan, "2026-11-20T10:00:00+07:00", now))
        assertFalse(DeliveryPlans.isOpen(plan, "2026-11-20T07:00:00+07:00", now)) // started
        assertFalse(DeliveryPlans.isOpen(plan, "2026-11-21T10:00:00+07:00", now)) // not an option any more
        assertFalse(DeliveryPlans.isOpen(plan, null, now))
        assertFalse(DeliveryPlans.isOpen(null, "2026-11-20T10:00:00+07:00", now)) // no plan covers now
    }

    @Test
    fun goDurations() {
        assertEquals(Duration.ofHours(1), DeliveryPlans.parseGoDuration("1h0m0s"))
        assertEquals(Duration.ofMinutes(90), DeliveryPlans.parseGoDuration("1h30m0s"))
        assertEquals(Duration.ofMinutes(30), DeliveryPlans.parseGoDuration("30m0s"))
        assertEquals(Duration.ZERO, DeliveryPlans.parseGoDuration("0s"))
        assertEquals(Duration.ZERO, DeliveryPlans.parseGoDuration(null))
        assertEquals(Duration.ZERO, DeliveryPlans.parseGoDuration("soon"))
    }

    @Test
    fun noPlanNoTiles() {
        assertTrue(DeliveryPlans.toSchedules(null, now).isEmpty())
    }

    @Test
    fun savedOptionExpiresWhenItStarts() {
        val now = ZonedDateTime.of(2026, 11, 20, 10, 0, 1, 0, jakarta)
        assertTrue(DeliveryPlans.isPast("2026-11-20T10:00:00+07:00", now))
        assertFalse(DeliveryPlans.isPast("2026-11-20T11:00:00+07:00", now))
        assertFalse(DeliveryPlans.isPast("soon", now))
        assertFalse(DeliveryPlans.isPast(null, now))
    }

    @Test
    fun renamesAnOldSavedSchedule() {
        val saved = linkedMapOf<String, Any?>(
            "kode" to "2026-12-15T08:00:00+07:00",
            "day" to "Besok",
            "sessi" to "Pagi",
            "rentangWaktu" to "08:00 - 10:00",
            "isFull" to false,
            "isOpened" to true,
            "setOn" to "2026-12-14 9:5:7",
            "delivery_time" to "2026-12-15T08:00:00+07:00",
        )
        val schedule = DeliverySchedule(DeliverySchedule.renameOldFields(saved))
        assertEquals("2026-12-15T08:00:00+07:00", schedule.code)
        assertEquals("Pagi", schedule.session)
        assertEquals("08:00 - 10:00", schedule.timeRange)
        assertTrue(schedule.isOpened)
        assertEquals(
            setOf("code", "day", "session", "time_range", "is_full", "is_opened", "delivery_time"),
            saved.keys.toSet(),
        )
    }
}
