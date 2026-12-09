package com.focusfit.app.ui.common

import android.text.format.DateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * A short date in the phone's language and order, e.g. "Mon, 9 Dec" or "seg., 9/12".
 * The year is added only when it isn't this year.
 */
fun LocalDate.shortLabel(locale: Locale = Locale.getDefault()): String {
    val skeleton = if (year == LocalDate.now().year) "EEEdMMM" else "EEEdMMMyyyy"
    return format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))
}
