package com.king.wechat.qrcode.app

import android.app.Application
import com.king.wechat.qrcode.WeChatQRCodeDetector
import com.king.wechat.qrcode.app.settings.LocaleManager
import org.opencv.OpenCV

/**
 * 应用入口，负责全局初始化
 */
class App : Application() {

    override fun onCreate() {
        super.onCreate()
        // 初始化 OpenCV
        OpenCV.initOpenCV()
        // 初始化 WeChatQRCodeDetector
        WeChatQRCodeDetector.init(this)
        // 恢复已保存的语言
        LocaleManager.init(this)
    }
}
