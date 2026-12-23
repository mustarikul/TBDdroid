package com.torrentbd.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import java.util.Locale

/** In-app language choices. The empty code follows the device language. */
enum class AppLanguage(val code: String, val label: String) {
    SYSTEM("", "System"),
    ENGLISH("en", "English"),
    BENGALI("bn", "বাংলা"),
}

object LocaleHelper {
    const val PREFS = "tbddroid_settings"
    const val KEY = "language"

    fun currentCode(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "")
            .orEmpty()

    /** Applies the saved language before the Activity creates its Compose tree. */
    fun wrap(context: Context): Context {
        val code = currentCode(context)
        if (code.isBlank()) return context
        val locale = Locale.forLanguageTag(code)
        Locale.setDefault(locale)
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        return context.createConfigurationContext(configuration)
    }

    fun findActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }
}
