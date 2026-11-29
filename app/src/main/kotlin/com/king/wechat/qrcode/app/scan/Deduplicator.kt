package com.king.wechat.qrcode.app.scan

import java.util.concurrent.ConcurrentHashMap

/**
 * 二维码去重器
 *
 * 采用「连续去重固定开启 + 可调冷却时间」策略：
 * - 同一内容在冷却时间内连续出现，只保存一次
 * - 内容消失超过冷却时间后再次出现，可以再次保存
 *
 * 去重依据是规范化后的完整字符串，而不是识别框位置。
 */
class Deduplicator {

    /**
     * 记录每个内容最后一次出现的时间戳
     */
    private val lastSeenMap = ConcurrentHashMap<String, Long>()

    /**
     * 冷却时间（毫秒），默认 3000ms
     */
    @Volatile
    private var cooldownMs: Long = 3000L

    /**
     * 设置冷却时间（毫秒）
     * @param cooldownMs 冷却时间；<= 0 表示永久去重（同一内容只保存一次）
     */
    fun setCooldown(cooldownMs: Long) {
        this.cooldownMs = cooldownMs
    }

    /**
     * 判断一个内容是否应该保存
     *
     * @param content 二维码内容（原始）
     * @return true 表示应该保存，false 表示应跳过（重复）
     */
    fun shouldSave(content: String, now: Long = System.currentTimeMillis()): Boolean {
        val key = normalize(content)
        val lastSeen = lastSeenMap[key]

        return if (lastSeen == null) {
            // 首次出现，立即保存
            lastSeenMap[key] = now
            true
        } else {
            // 冷却时间 <= 0 表示永久去重，永不重复保存
            if (cooldownMs <= 0) {
                false
            } else if (now - lastSeen >= cooldownMs) {
                // 超过冷却时间，视为重新出现，再次保存
                lastSeenMap[key] = now
                true
            } else {
                // 冷却时间内，视为同一码持续出现，跳过
                false
            }
        }
    }

    /**
     * 清除去重缓存（例如在清空历史后调用）
     */
    fun clear() {
        lastSeenMap.clear()
    }

    /**
     * 规范化内容作为去重 key：
     * - 去除首尾空白
     * - 统一换行符
     */
    private fun normalize(content: String): String {
        return content.trim().replace("\r\n", "\n").replace('\r', '\n')
    }
}
