package com.focusfit.app.ui.common

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * The app's own language choice.
 *
 * Android 13+ has per-app languages built in: we hand the choice to [LocaleManager], which saves it,
 * restarts the screen and keeps it in step with Settings → Apps → FocusFit → Language.
 * On Android 9–12 we save it ourselves and apply it to each screen's [Context] in [wrap].
 */
object AppLanguage {

    enum class Choice(val tag: String) { SYSTEM(""), ENGLISH("en"), PORTUGUESE("pt-PT") }

    private const val PREFS = "app_language"
    private const val KEY = "tag"

    fun current(context: Context): Choice {
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "").orEmpty()
        }
        return when {
            tag.isBlank() -> Choice.SYSTEM
            tag.startsWith("pt") -> Choice.PORTUGUESE
            else -> Choice.ENGLISH
        }
    }

    fun set(activity: Activity, choice: Choice) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(choice.tag)
        } else {
            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, choice.tag).commit()
            applyDefault(activity)
            activity.recreate()
        }
    }

    /** Android 9–12: sets the process default (used by translated text) to the saved choice. */
    fun applyDefault(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
        Locale.setDefault(savedLocale(context) ?: Resources.getSystem().configuration.locales[0])
    }

    /** Android 9–12: a context whose resources use the saved language (call from attachBaseContext). */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        applyDefault(base)
        val locale = savedLocale(base) ?: return base
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config)
    }

    private fun savedLocale(context: Context): Locale? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "")
            ?.takeIf { it.isNotBlank() }?.let(Locale::forLanguageTag)
}
