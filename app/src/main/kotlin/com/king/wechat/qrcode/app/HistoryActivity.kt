package com.king.wechat.qrcode.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.king.wechat.qrcode.app.data.ScanRecord
import com.king.wechat.qrcode.app.data.ScanRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 历史记录页
 */
class HistoryActivity : AppCompatActivity() {

    private lateinit var repository: ScanRepository
    private lateinit var rvRecords: RecyclerView
    private lateinit var adapter: ScanRecordAdapter

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)
        repository = ScanRepository(this)

        rvRecords = findViewById(R.id.rvRecords)
        adapter = ScanRecordAdapter { record -> openDetail(record) }
        rvRecords.layoutManager = LinearLayoutManager(this)
        rvRecords.adapter = adapter

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnExport).setOnClickListener { showExportDialog() }

        // 监听数据变化
        lifecycleScope.launch {
            repository.getAll().collectLatest { list ->
                adapter.submitList(list)
                findViewById<android.widget.TextView>(R.id.tvEmpty).visibility =
                    if (list.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    /**
     * 弹出导出格式选择
     */
    private fun showExportDialog() {
        val options = arrayOf(getString(R.string.export_txt), getString(R.string.export_csv))
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.export_format_title)
            .setItems(options) { _, which ->
                val isCsv = which == 1
                exportRecords(isCsv)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /**
     * 导出历史记录到文件，并通过系统分享发送
     */
    private fun exportRecords(isCsv: Boolean) {
        lifecycleScope.launch {
            try {
                val records = withContext(Dispatchers.IO) { repository.getAllOnce() }
                if (records.isEmpty()) {
                    Toast.makeText(this@HistoryActivity, R.string.export_no_records, Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val file = withContext(Dispatchers.IO) {
                    writeExportFile(records, isCsv)
                }

                if (file != null) {
                    shareFile(file, if (isCsv) "text/csv" else "text/plain")
                    Toast.makeText(this@HistoryActivity, R.string.export_success, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@HistoryActivity, R.string.export_fail, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@HistoryActivity, R.string.export_fail, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * 将记录写入缓存目录的导出文件
     */
    private fun writeExportFile(records: List<ScanRecord>, isCsv: Boolean): File? {
        return try {
            val dir = File(cacheDir, "exports")
            if (!dir.exists()) dir.mkdirs()

            val ext = if (isCsv) "csv" else "txt"
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val file = File(dir, "扫码记录_$timestamp.$ext")

            file.bufferedWriter(Charsets.UTF_8).use { writer ->
                if (isCsv) {
                    // CSV 头部
                    writer.write("序号,内容,类型,扫描时间\n")
                    records.forEachIndexed { index, record ->
                        val line = listOf(
                            (index + 1).toString(),
                            csvEscape(record.content),
                            csvEscape(record.type),
                            dateFormat.format(Date(record.scannedAt))
                        ).joinToString(",")
                        writer.write(line)
                        writer.write("\n")
                    }
                } else {
                    // TXT 格式
                    records.forEachIndexed { index, record ->
                        writer.write("【${index + 1}】${record.content}\n")
                        writer.write("类型：${record.type}\n")
                        writer.write("时间：${dateFormat.format(Date(record.scannedAt))}\n")
                        writer.write("----------------------------------------\n")
                    }
                }
            }
            file
        } catch (e: Exception) {
            null
        }
    }

    /**
     * CSV 字段转义（含逗号、引号、换行时用引号包裹）
     */
    private fun csvEscape(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }

    /**
     * 通过系统分享发送导出文件
     */
    private fun shareFile(file: File, mimeType: String) {
        val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, getString(R.string.share_title)))
    }

    private fun openDetail(record: ScanRecord) {
        val intent = Intent(this, DetailActivity::class.java)
        intent.putExtra("record_id", record.id)
        startActivity(intent)
    }
}
