package id.laukpauk.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Rupiah and number formatting in the Indonesian style: '.' as thousands separator, ',' as decimal separator.
 */
object Currency {

    private fun sign(number: Long): String = if (number < 0) "-" else ""

    /** The number without its sign. */
    private fun digits(number: Long, decimalPlaces: Int): String {
        val symbols = DecimalFormatSymbols(Locale.forLanguageTag("id-ID"))
        symbols.groupingSeparator = '.'
        symbols.decimalSeparator = ','
        val pattern = if (decimalPlaces > 0) "#,##0." + "0".repeat(decimalPlaces) else "#,##0"
        return DecimalFormat(pattern, symbols).format(Math.abs(number))
    }

    /** "Rp. 15.000". */
    @JvmStatic
    fun formatRupiah(number: Long, decimalPlaces: Int): String = sign(number) + "Rp. " + digits(number, decimalPlaces)

    /** "15.000", or "15.000 kg" for unit "kg". */
    @JvmStatic
    @JvmOverloads
    fun formatUnit(number: Long, unit: String? = null): String {
        val text = sign(number) + digits(number, 0)
        return if (unit != null) "$text $unit" else text
    }
}
