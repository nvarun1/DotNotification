/*
 * Dot Notification
 * AppLanguage.kt: The app's own language: the list of languages and switching between them.
 *
 * Author:    Nikhil Kumar Varun
 * GitHub:    https://github.com/nvarun1
 * LinkedIn:  https://www.linkedin.com/in/nikhil-kumar-varun/
 * Created:   2026
 *
 * Copyright (c) 2026 Nikhil Kumar Varun. All rights reserved.
 * Made with love in India.
 */

package com.nikhilvarun.dotnotification.data

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * The app's own language, separate from the phone's. Empty means "follow the phone".
 *
 * On Android 13 and later this is Android's per-app language: the system stores it, applies it
 * everywhere in the app (the screen-off light and the Quick Settings tile too) and shows it in
 * Settings → Apps → Dot Notification → Language. Before Android 13 the app stores it and applies
 * it to its own screens through [wrap].
 */
object AppLanguage {

    /** A language the app is translated into: its id, its name in that language, and whether it is an Indian language. */
    data class Option(val tag: String, val nativeName: String, val indian: Boolean = true)

    /** Keep in step with res/xml/locales_config.xml. */
    val options = listOf(
        Option("en", "English", indian = false),
        Option("hi", "हिन्दी"),
        Option("bn", "বাংলা"),
        Option("mr", "मराठी"),
        Option("te", "తెలుగు"),
        Option("ta", "தமிழ்"),
        Option("gu", "ગુજરાતી"),
        Option("kn", "ಕನ್ನಡ"),
        Option("ml", "മലയാളം"),
        Option("es", "Español", indian = false),
        Option("fr", "Français", indian = false),
        Option("ru", "Русский", indian = false),
    )

    /** The name of [tag]'s language in the language the app is showing now, e.g. "Tamil" or "तमिल". */
    fun nameIn(tag: String, ctx: Context): String {
        val shown = ctx.resources.configuration.locales[0]
        return Locale.forLanguageTag(tag).getDisplayLanguage(shown).replaceFirstChar { it.titlecase(shown) }
    }

    /** [option]'s name in the language shown now, or null when that would just repeat its own name (e.g. "മലയാളം · മലയാളം"). */
    fun detail(option: Option, ctx: Context): String? =
        nameIn(option.tag, ctx).takeUnless { it.equals(option.nativeName, ignoreCase = true) }

    private const val PREFS = "app_language"
    private const val KEY = "tag"

    /** The chosen language, or "" to follow the phone. */
    fun current(ctx: Context): String = if (Build.VERSION.SDK_INT >= 33) {
        ctx.getSystemService(LocaleManager::class.java)?.applicationLocales?.takeIf { !it.isEmpty }
            ?.get(0)?.language.orEmpty()
    } else {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "").orEmpty()
    }

    /**
     * Choose a language ("" to follow the phone). Android 13+ restarts the app's screens in it by
     * itself; before that, the caller recreates the screen (returns true when it must).
     */
    fun set(ctx: Context, tag: String): Boolean {
        if (Build.VERSION.SDK_INT >= 33) {
            ctx.getSystemService(LocaleManager::class.java)?.applicationLocales =
                if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
            return false
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).apply()
        return true
    }

    /** Before Android 13: [base] in the chosen language. Android 13+ needs nothing. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val tag = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "").orEmpty()
        if (tag.isEmpty()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config)
    }
}
