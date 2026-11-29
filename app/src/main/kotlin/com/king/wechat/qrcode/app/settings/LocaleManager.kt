package com.king.wechat.qrcode.app.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/**
 * 语言管理，负责应用内语言切换
 */
object LocaleManager {

    private const val PREFS_NAME = "locale_prefs"
    private const val KEY_LANG = "language"
    private const val KEY_CHOSEN = "language_chosen"

    const val LANG_ZH = "zh"
    const val LANG_EN = "en"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** 当前语言代码（默认 zh） */
    fun getLanguage(context: Context): String =
        prefs(context).getString(KEY_LANG, LANG_ZH) ?: LANG_ZH

    /** 是否已经选择过语言 */
    fun hasChosen(context: Context): Boolean =
        prefs(context).getBoolean(KEY_CHOSEN, false)

    /** 设置语言并应用 */
    fun setLanguage(context: Context, lang: String) {
        prefs(context).edit()
            .putString(KEY_LANG, lang)
            .putBoolean(KEY_CHOSEN, true)
            .apply()
        applyLocale(context, lang)
    }

    /** 应用语言到当前上下文（返回需要 recreate 的 Activity 时使用） */
    fun applyLocale(context: Context, lang: String) {
        val locale = Locale(lang)
        Locale.setDefault(locale)
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang))
    }

    /** 初始化：在 Application 启动时调用，恢复已保存的语言 */
    fun init(context: Context) {
        if (hasChosen(context)) {
            applyLocale(context, getLanguage(context))
        }
    }
}
