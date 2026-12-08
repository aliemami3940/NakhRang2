package ir.nakhrang.app2

import android.icu.util.Calendar
import android.icu.util.ULocale

internal fun normalizeDigits(value: String): String = buildString(value.length) {
    for (character in value) {
        append(when (character) {
            in '۰'..'۹' -> '0' + (character - '۰')
            in '٠'..'٩' -> '0' + (character - '٠')
            else -> character
        })
    }
}

private val shamsiDateFormat = Regex("[0-9]{4}/[0-9]{2}/[0-9]{2}")

internal fun isValidShamsiDate(normalizedDate: String): Boolean {
    if (!shamsiDateFormat.matches(normalizedDate)) return false
    val year = normalizedDate.substring(0, 4).toInt()
    val month = normalizedDate.substring(5, 7).toInt()
    val day = normalizedDate.substring(8, 10).toInt()
    if (year < 1 || month !in 1..12 || day < 1) return false

    val calendar = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))
    calendar.clear()
    calendar.set(year, month - 1, 1)
    return day <= calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
}
