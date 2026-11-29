package com.king.wechat.qrcode.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 扫码历史记录实体
 */
@Entity(
    tableName = "scan_records",
    indices = [Index(value = ["content"])]
)
data class ScanRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** 二维码完整内容（归一化后） */
    val content: String,
    /** 内容类型 */
    val type: String,
    /** 扫描时间戳（毫秒） */
    val scannedAt: Long,
    /** 可选备注 */
    val note: String? = null
)
