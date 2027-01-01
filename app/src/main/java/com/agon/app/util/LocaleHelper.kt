package com.agon.app.util

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** In-app language (ar / en / system). Mirrored in SharedPreferences so it can be read synchronously. */
object LocaleHelper {
    const val SYSTEM = "system"

    fun language(context: Context): String =
        context.getSharedPreferences("locale", Context.MODE_PRIVATE).getString("lang", "ar") ?: "ar"

    fun setLanguage(context: Context, language: String) {
        context.getSharedPreferences("locale", Context.MODE_PRIVATE).edit().putString("lang", language).apply()
    }

    fun wrap(context: Context): Context {
        val lang = language(context)
        if (lang == SYSTEM) return context
        val locale = Locale(lang)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }
}
