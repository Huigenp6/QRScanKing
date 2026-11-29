package com.king.wechat.qrcode.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * 扫码历史记录 DAO
 */
@Dao
interface ScanRecordDao {

    @Insert
    suspend fun insert(record: ScanRecord): Long

    @Insert
    suspend fun insertAll(records: List<ScanRecord>): List<Long>

    @Delete
    suspend fun delete(record: ScanRecord)

    @Query("DELETE FROM scan_records WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM scan_records")
    suspend fun deleteAll()

    @Query("SELECT * FROM scan_records ORDER BY scannedAt DESC")
    fun getAll(): Flow<List<ScanRecord>>

    @Query("SELECT * FROM scan_records ORDER BY scannedAt DESC")
    suspend fun getAllOnce(): List<ScanRecord>

    @Query("SELECT * FROM scan_records WHERE content LIKE '%' || :keyword || '%' OR note LIKE '%' || :keyword || '%' ORDER BY scannedAt DESC")
    fun search(keyword: String): Flow<List<ScanRecord>>

    @Query("SELECT * FROM scan_records WHERE id = :id")
    suspend fun getById(id: Long): ScanRecord?

    @Query("SELECT COUNT(*) FROM scan_records")
    suspend fun count(): Int
}
