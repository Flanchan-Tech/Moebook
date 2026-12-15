package com.moebook.app.i18n

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

enum class AppLanguage(val key: String, val nativeName: String) {
    CHINESE("zh", "中文"),
    ENGLISH("en", "English"),
    JAPANESE("ja", "日本語");

    companion object {
        fun fromKey(key: String): AppLanguage = entries.firstOrNull { it.key == key } ?: CHINESE
    }
}

/**
 * Lightweight in-app localization. UI copy is written in Chinese in the source
 * and looked up here for English and Japanese. Missing entries deliberately
 * fall back to Chinese instead of showing an empty label.
 */
object Loc {
    var language by mutableStateOf(AppLanguage.CHINESE)
        private set

    fun selectLanguage(value: AppLanguage) {
        language = value
    }
}

/** Translate one UI string, reading Compose state so the UI refreshes immediately. */
fun tr(source: String): String = when (Loc.language) {
    AppLanguage.CHINESE -> source
    AppLanguage.ENGLISH -> AppStrings.english[source] ?: source
    AppLanguage.JAPANESE -> AppStrings.japanese[source] ?: source
}

/** Translate a template and substitute indexed placeholders such as %1$s. */
fun trf(template: String, vararg args: Any?): String {
    val localized = tr(template)
    if (args.isEmpty()) return localized
    return try {
        String.format(Locale.getDefault(), localized, *args)
    } catch (_: Exception) {
        localized
    }
}
