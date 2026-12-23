package com.logicart.sakinah.core.utils

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object SakinahLocaleManager {
    fun applyLanguage(language: String) {
        val locales = when (language) {
            "AR" -> LocaleListCompat.forLanguageTags("ar")
            "EN" -> LocaleListCompat.forLanguageTags("en")
            else -> LocaleListCompat.getEmptyLocaleList() // SYSTEM default
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }

    fun currentTag(): String {
        val locales = AppCompatDelegate.getApplicationLocales()
        return locales.toLanguageTags().takeIf { it.isNotEmpty() } ?: "SYSTEM"
    }
}
