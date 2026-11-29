package com.king.wechat.qrcode.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.king.wechat.qrcode.app.data.ContentType
import com.king.wechat.qrcode.app.data.ScanRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 扫码详情页
 */
class DetailActivity : AppCompatActivity() {

    private lateinit var repository: ScanRepository
    private var recordId: Long = -1
    private var recordContent: String = ""
    private var recordType: ContentType = ContentType.TEXT

    private lateinit var tvContent: TextView
    private lateinit var tvTime: TextView
    private lateinit var tvType: TextView
    private lateinit var btnOpenUrl: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)
        repository = ScanRepository(this)

        recordId = intent.getLongExtra("record_id", -1)

        tvContent = findViewById(R.id.tvContent)
        tvTime = findViewById(R.id.tvTime)
        tvType = findViewById(R.id.tvType)
        btnOpenUrl = findViewById(R.id.btnOpenUrl)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnCopy).setOnClickListener { copyContent() }
        findViewById<View>(R.id.btnShare).setOnClickListener { shareContent() }
        findViewById<View>(R.id.btnDelete).setOnClickListener { deleteRecord() }
        btnOpenUrl.setOnClickListener { openUrl() }

        loadRecord()
    }

    private fun loadRecord() {
        lifecycleScope.launch {
            val record = withContext(Dispatchers.IO) { repository.getById(recordId) }
            if (record == null) {
                Toast.makeText(this@DetailActivity, R.string.record_not_found, Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            recordContent = record.content
            recordType = ContentType.valueOf(record.type)
            runOnUiThread {
                tvContent.text = record.content
                tvTime.text = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    .format(Date(record.scannedAt))
                tvType.text = typeLabel(recordType)
                btnOpenUrl.visibility =
                    if (recordType == ContentType.URL) View.VISIBLE else View.GONE
            }
        }
    }

    private fun typeLabel(type: ContentType): String {
        return when (type) {
            ContentType.URL -> getString(R.string.type_url)
            ContentType.TEL -> getString(R.string.type_tel)
            ContentType.WIFI -> getString(R.string.type_wifi)
            ContentType.TEXT -> getString(R.string.type_text)
            else -> getString(R.string.type_other)
        }
    }

    private fun copyContent() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("scan_result", recordContent))
        Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
    }

    private fun shareContent() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, recordContent)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.share)))
    }

    private fun openUrl() {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(recordContent))
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, R.string.open_url_fail, Toast.LENGTH_SHORT).show()
        }
    }

    private fun deleteRecord() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                repository.getById(recordId)?.let { repository.delete(it) }
            }
            Toast.makeText(this@DetailActivity, R.string.deleted, Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
