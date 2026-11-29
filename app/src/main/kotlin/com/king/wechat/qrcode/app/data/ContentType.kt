package com.king.wechat.qrcode.app.data

/**
 * 二维码内容类型
 */
enum class ContentType {
    URL,    // 网址
    TEXT,   // 普通文本
    TEL,    // 电话号码
    WIFI,   // Wi-Fi 信息
    OTHER;  // 其他

    companion object {
        /**
         * 根据内容判断类型
         */
        fun classify(content: String): ContentType {
            val trimmed = content.trim()
            return when {
                trimmed.startsWith("http://", true) ||
                    trimmed.startsWith("https://", true) -> URL
                trimmed.startsWith("tel:", true) ||
                    trimmed.matches(Regex("^1[3-9]\\d{9}$")) -> TEL
                trimmed.startsWith("WIFI:", true) -> WIFI
                trimmed.isEmpty() -> OTHER
                else -> TEXT
            }
        }
    }
}
