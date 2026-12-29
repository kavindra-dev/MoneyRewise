package com.developer.yunay.moneyrewise.util

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import java.util.Locale

/**
 * The languages the app is translated into, and the per-app language setting (Android 13+).
 * Changing it recreates the screen in the new language; the choice is kept by the system and is
 * also shown under Settings > Apps > MoneyRewise > Language.
 * Keep this list in step with res/xml/locales_config.xml and the values-xx folders.
 */
object AppLanguage {
    /** [tag] null = follow the phone's language. [nativeName] is written in the language itself. */
    data class Option(val tag: String?, val nativeName: String)

    val options = listOf(
        Option(null, ""), // "Device language", shown translated
        Option("en", "English"),
        Option("hi", "हिन्दी"),
        Option("es", "Español"),
        Option("zh-CN", "简体中文"),
        Option("fil", "Filipino"),
        Option("vi", "Tiếng Việt"),
        Option("ar", "العربية"),
        Option("fr", "Français"),
        Option("ko", "한국어"),
        Option("ru", "Русский"),
        Option("pt", "Português"),
    )

    private fun manager(context: Context) = context.getSystemService(LocaleManager::class.java)

    /** The option the user picked in the app, or the "device language" option. */
    fun current(context: Context): Option {
        val picked = manager(context)?.applicationLocales?.takeIf { !it.isEmpty }?.get(0) ?: return options.first()
        return options.drop(1).firstOrNull { it.matches(picked) } ?: options.first()
    }

    /** The language the app is showing right now (the picked one, or the phone's if we have it). */
    fun shown(context: Context): Option {
        val locale = context.resources.configuration.locales.get(0)
        return options.drop(1).firstOrNull { it.matches(locale) } ?: options[1]
    }

    fun set(context: Context, option: Option) {
        manager(context)?.applicationLocales =
            if (option.tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(option.tag)
    }

    private fun Option.matches(locale: Locale): Boolean {
        val want = Locale.forLanguageTag(tag ?: return false)
        // Android reports Filipino as either "fil" or the older "tl".
        val lang = if (locale.language == "tl") "fil" else locale.language
        return lang == want.language && (want.country.isEmpty() || want.country == locale.country || locale.country.isEmpty())
    }
}
