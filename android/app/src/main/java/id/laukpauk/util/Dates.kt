package id.laukpauk.util

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The backend's times (RFC 3339) as the app shows them. */
object Dates {

    private val FRACTION = Regex("\\.\\d+")

    private val INDONESIAN = Locale.forLanguageTag("id-ID")

    private fun parse(value: String): Date? = try {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).parse(value.replaceFirst(FRACTION, ""))
    } catch (e: ParseException) {
        null
    }

    /** `2026-12-24T10:01:00.123+07:00` → `24 Desember 2026 10:01`, in the phone's time zone; other text as it is. */
    @JvmStatic
    fun dateTime(value: String?): String = format(value, "d MMMM yyyy HH:mm").ifEmpty { value.orEmpty() }

    /** A time in the phone's time zone as [pattern] says (e.g. `EEEE, d MMMM yyyy`); "" when it can't be read. */
    fun format(value: String?, pattern: String): String =
        value?.let { parse(it) }?.let { SimpleDateFormat(pattern, INDONESIAN).format(it) }.orEmpty()
}
