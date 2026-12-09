package com.focusfit.app.domain

import java.util.Locale

/**
 * The app's text in English and European Portuguese, side by side where it is used:
 * `tr("Today", "Hoje")`. The phone's language (or FocusFit's own language in Android 13+
 * app settings) picks one; anything other than Portuguese gets English.
 *
 * Pure Kotlin, so the rules in `domain` stay testable without Android (tests run in English).
 */
fun tr(en: String, pt: String): String = if (isPortuguese()) pt else en

fun isPortuguese(): Boolean = Locale.getDefault().language == "pt"
