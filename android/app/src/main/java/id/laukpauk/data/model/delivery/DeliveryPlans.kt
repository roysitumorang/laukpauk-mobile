package id.laukpauk.data.model.delivery

import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/** Turns `GET buyer/delivery_plans/now` into the schedule tiles ([DeliverySchedule]). */
object DeliveryPlans {

    private val ID: Locale = Locale.forLanguageTag("id-ID")
    private val HOUR = DateTimeFormatter.ofPattern("HH:mm", ID)
    private val DATE = DateTimeFormatter.ofPattern("EEE, d MMM", ID)
    private val GO_DURATION = Regex("(?:(\\d+)h)?(?:(\\d+)m(?!s))?(?:(\\d+(?:\\.\\d+)?)s)?")

    /**
     * One tile per `delivery_times` entry, in order: day ("Hari ini", "Besok", "Lusa" or "Sen, 23 Nov"),
     * session (Pagi / Siang / Sore / Malam), hours ("08:00 - 09:00" with `delivery_time_interval`); a slot that
     * has already started is shown closed. `code` and `raw.delivery_time` keep the backend's text.
     */
    @JvmStatic
    fun toSchedules(plan: DeliveryPlan?, now: ZonedDateTime): List<DeliverySchedule> {
        val times = plan?.deliveryTimes ?: return emptyList()
        val interval = parseGoDuration(plan.deliveryTimeInterval)
        return times.filterNotNull().mapNotNull { text ->
            val start = parseTime(text)?.atZoneSameInstant(now.zone) ?: return@mapNotNull null
            var hours = HOUR.format(start)
            if (!interval.isZero) {
                hours += " - " + HOUR.format(start.plus(interval))
            }
            DeliverySchedule(
                linkedMapOf(
                    DeliverySchedule.KEY_CODE to text,
                    DeliverySchedule.KEY_DAY to dayLabel(start.toLocalDate(), now.toLocalDate()),
                    DeliverySchedule.KEY_SESSION to session(start.hour),
                    DeliverySchedule.KEY_TIME_RANGE to hours,
                    DeliverySchedule.KEY_IS_FULL to false,
                    DeliverySchedule.KEY_IS_OPENED to start.isAfter(now),
                    DeliverySchedule.KEY_DELIVERY_TIME to text,
                    DeliverySchedule.KEY_DELIVERY_PLAN_ID to plan.id,
                    DeliverySchedule.KEY_DELIVERY_PLAN_NAME to plan.name,
                )
            )
        }
    }

    /**
     * Whether a saved schedule ([deliveryTime], exactly as the plan sent it) can still be ordered: it is one
     * of the plan's `delivery_times` and has not started yet.
     */
    @JvmStatic
    fun isOpen(plan: DeliveryPlan?, deliveryTime: String?, now: ZonedDateTime): Boolean {
        if (deliveryTime.isNullOrBlank()) {
            return false
        }
        return toSchedules(plan, now).firstOrNull { it.code == deliveryTime.trim() }?.isOpened ?: false
    }

    /** True when a saved delivery plan option has started (its `delivery_time` is past). */
    @JvmStatic
    fun isPast(deliveryTime: Any?, now: ZonedDateTime): Boolean {
        val start = parseTime(deliveryTime?.toString() ?: return false) ?: return false
        return !start.toZonedDateTime().isAfter(now)
    }

    /** An RFC 3339 time; null when it isn't one. */
    private fun parseTime(text: String): OffsetDateTime? = try {
        OffsetDateTime.parse(text.trim())
    } catch (e: DateTimeParseException) {
        null
    }

    private fun dayLabel(day: LocalDate, today: LocalDate): String = when (day) {
        today -> "Hari ini"
        today.plusDays(1) -> "Besok"
        today.plusDays(2) -> "Lusa"
        else -> DATE.format(day)
    }

    private fun session(hour: Int): String = when {
        hour < 11 -> "Pagi"
        hour < 15 -> "Siang"
        hour < 18 -> "Sore"
        else -> "Malam"
    }

    /** Go's `time.Duration.String()`: "1h0m0s", "30m0s", "45s", "0s"; anything else is zero. */
    internal fun parseGoDuration(text: String?): Duration {
        val (hours, minutes, seconds) = GO_DURATION.matchEntire(text?.trim() ?: "")?.destructured
            ?: return Duration.ZERO
        return Duration.ofHours(hours.ifEmpty { "0" }.toLong())
            .plusMinutes(minutes.ifEmpty { "0" }.toLong())
            .plusSeconds(seconds.ifEmpty { "0" }.toDouble().toLong())
    }
}
