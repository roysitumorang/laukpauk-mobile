package id.laukpauk.util

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

/** The backend's times (RFC 3339) as the app shows them. */
object Dates {

    private val FRACTION = Regex("\\.\\d+")

    /** `2026-12-24T10:01:00.123+07:00` → `24 Desember 2026 10:01`, in the phone's time zone; other text as it is. */
    @JvmStatic
    fun dateTime(value: String?): String {
        if (value == null) {
            return ""
        }
        val time = try {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).parse(value.replaceFirst(FRACTION, ""))
        } catch (e: ParseException) {
            null
        }
        return if (time == null) value else SimpleDateFormat("d MMMM yyyy HH:mm", Locale.forLanguageTag("id-ID")).format(time)
    }
}
