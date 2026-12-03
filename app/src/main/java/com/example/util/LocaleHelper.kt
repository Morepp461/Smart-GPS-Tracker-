package com.example.util

import android.content.Context
import android.content.res.Configuration
import com.example.model.AppLanguage
import java.util.Locale

object LocaleHelper {

    fun resolveLocale(language: AppLanguage): Locale = when (language) {
        AppLanguage.SYSTEM -> Locale.getDefault()
        AppLanguage.INDONESIAN -> Locale.forLanguageTag("id-ID")
        AppLanguage.ENGLISH -> Locale.US
    }

    fun localizedContext(base: Context, language: AppLanguage): Context {
        if (language == AppLanguage.SYSTEM) return base
        val targetLocale = resolveLocale(language)
        val config = Configuration(base.resources.configuration)
        config.setLocale(targetLocale)
        return base.createConfigurationContext(config)
    }

    fun isIndonesian(language: AppLanguage): Boolean {
        return when (language) {
            AppLanguage.INDONESIAN -> true
            AppLanguage.ENGLISH -> false
            AppLanguage.SYSTEM -> {
                val lang = Locale.getDefault().language.lowercase(Locale.ROOT)
                lang == "in" || lang == "id"
            }
        }
    }
}
