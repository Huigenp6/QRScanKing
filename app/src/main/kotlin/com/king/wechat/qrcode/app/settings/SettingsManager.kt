package com.king.wechat.qrcode.app.settings

import android.content.Context
import android.content.SharedPreferences

/**
 * 应用设置存储
 */
class SettingsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    /** 连续扫码开关 */
    var continuousScan: Boolean
        get() = prefs.getBoolean(KEY_CONTINUOUS_SCAN, true)
        set(value) = prefs.edit().putBoolean(KEY_CONTINUOUS_SCAN, value).apply()

    /** 冷却时间（毫秒），默认 3000ms */
    var cooldownMs: Long
        get() = prefs.getLong(KEY_COOLDOWN, 3000L)
        set(value) = prefs.edit().putLong(KEY_COOLDOWN, value).apply()

    /** 震动提示 */
    var vibrate: Boolean
        get() = prefs.getBoolean(KEY_VIBRATE, true)
        set(value) = prefs.edit().putBoolean(KEY_VIBRATE, value).apply()

    /** 声音提示 */
    var beep: Boolean
        get() = prefs.getBoolean(KEY_BEEP, true)
        set(value) = prefs.edit().putBoolean(KEY_BEEP, value).apply()

    /** 扫码成功后是否自动暂停 */
    var autoPauseAfterScan: Boolean
        get() = prefs.getBoolean(KEY_AUTO_PAUSE, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_PAUSE, value).apply()

    /** 是否不再显示启动时的关于弹窗 */
    var dismissAboutOnLaunch: Boolean
        get() = prefs.getBoolean(KEY_DISMISS_ABOUT, false)
        set(value) = prefs.edit().putBoolean(KEY_DISMISS_ABOUT, value).apply()

    companion object {
        private const val KEY_CONTINUOUS_SCAN = "continuous_scan"
        private const val KEY_COOLDOWN = "cooldown_ms"
        private const val KEY_VIBRATE = "vibrate"
        private const val KEY_BEEP = "beep"
        private const val KEY_AUTO_PAUSE = "auto_pause"
        private const val KEY_DISMISS_ABOUT = "dismiss_about_on_launch"
    }
}
