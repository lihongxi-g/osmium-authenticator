package com.safekey.authenticator.data

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import java.util.Locale

/**
 * App language preference. Kept in SharedPreferences (NOT DataStore) because
 * attachBaseContext must read it synchronously before the Activity is created.
 */
object LanguagePrefs {

    private const val PREFS = "safekey_lang"
    private const val KEY = "language"

    /** null = follow system */
    fun get(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)

    fun set(context: Context, language: String?) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            if (language == null) remove(KEY) else putString(KEY, language)
        }.apply()
    }

    fun localeFor(context: Context): Locale? {
        val lang = get(context) ?: return null
        return Locale.forLanguageTag(lang)
    }

    /** Apply the app language to strings read outside the Activity (e.g. backups). */
    fun localizedContext(context: Context, locale: Locale? = localeFor(context)): Context {
        if (locale == null) return context
        val configuration = context.resources.configuration
        if (configuration.locales[0] == locale) return context
        val override = Configuration(configuration).apply { setLocales(LocaleList(locale)) }
        return context.createConfigurationContext(override)
    }

    fun isArabic(context: Context): Boolean =
        context.resources.configuration.locales[0]?.language == "ar"

    /**
     * The device's own locale, independent of any in-app language choice.
     *
     * Not Locale.getDefault(): the app calls Locale.setDefault() for its
     * chosen language, and that value is process-wide — after "follow system"
     * is picked again it would still be the last explicit choice.
     */
    fun systemLocale(): Locale =
        Resources.getSystem().configuration.locales[0]

    /** The tag actually in effect — the stored choice, or the system language. */
    fun effectiveTag(context: Context): String =
        get(context) ?: systemLocale().language

    /**
     * True when the interface is Chinese. "Follow system" counts only when the
     * system language is Chinese.
     */
    fun isChinese(context: Context): Boolean =
        effectiveTag(context).lowercase().startsWith("zh")

    /** The tag a language choice would result in ([tag] null = follow system). */
    fun resolvesToChinese(context: Context, tag: String?): Boolean =
        (tag ?: systemLocale().language).lowercase().startsWith("zh")
}
