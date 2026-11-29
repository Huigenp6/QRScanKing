package com.king.wechat.qrcode.app.data

import android.content.Context
import com.king.wechat.qrcode.app.scan.Deduplicator
import kotlinx.coroutines.flow.Flow

/**
 * 扫码记录仓库，统一管理数据库操作
 */
class ScanRepository(context: Context) {

    private val dao = AppDatabase.getInstance(context).scanRecordDao()

    /** 去重器（内存态，随 APP 生命周期） */
    val deduplicator = Deduplicator()

    /**
     * 保存一条扫码记录（带去重判断）
     *
     * @param content 二维码内容
     * @return true 表示已保存，false 表示因去重跳过
     */
    suspend fun save(content: String): Boolean {
        val normalized = content.trim()
        if (normalized.isEmpty()) return false
        if (!deduplicator.shouldSave(normalized)) return false

        val record = ScanRecord(
            content = normalized,
            type = ContentType.classify(normalized).name,
            scannedAt = System.currentTimeMillis()
        )
        dao.insert(record)
        return true
    }

    fun getAll(): Flow<List<ScanRecord>> = dao.getAll()

    suspend fun getAllOnce(): List<ScanRecord> = dao.getAllOnce()

    fun search(keyword: String): Flow<List<ScanRecord>> = dao.search(keyword)

    suspend fun getById(id: Long): ScanRecord? = dao.getById(id)

    suspend fun delete(record: ScanRecord) = dao.delete(record)

    suspend fun deleteByIds(ids: List<Long>) = dao.deleteByIds(ids)

    suspend fun deleteAll() = dao.deleteAll()

    suspend fun count(): Int = dao.count()
}
