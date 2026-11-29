package com.king.wechat.qrcode.app

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.king.camera.scan.AnalyzeResult
import com.king.camera.scan.analyze.Analyzer
import com.king.logx.LogX
import com.king.wechat.qrcode.DecodeResult
import com.king.wechat.qrcode.WeChatQRCodeDetector
import com.king.wechat.qrcode.app.data.ContentType
import com.king.wechat.qrcode.app.data.ScanRepository
import com.king.wechat.qrcode.app.settings.LocaleManager
import com.king.wechat.qrcode.app.settings.SettingsManager
import com.king.wechat.qrcode.scanning.WeChatCameraScanActivity
import com.king.wechat.qrcode.scanning.analyze.WeChatScanningAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 连续扫码主页
 *
 * 基于 [WeChatCameraScanActivity]，实现连续自动扫码：
 * - 打开页面自动启动摄像头并持续分析
 * - 识别成功后自动保存并继续扫描
 * - 支持一帧多码
 * - 去重 + 冷却时间
 * - 暂停/继续、手电筒、历史、相册入口
 */
class ScanActivity : WeChatCameraScanActivity() {

    private val repository: ScanRepository by lazy { ScanRepository(this) }
    private val settings: SettingsManager by lazy { SettingsManager(this) }

    private lateinit var tvCount: TextView
    private lateinit var tvStatus: TextView
    private lateinit var btnPause: ImageView
    private lateinit var btnHistory: ImageView
    private lateinit var btnGallery: ImageView
    private lateinit var btnSettings: ImageView
    private lateinit var btnExport: ImageView

    /** 是否暂停扫描 */
    private val isPaused = AtomicBoolean(false)

    /** 已扫描数量（本次会话） */
    private var scannedCount = 0

    private val pickPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.also { processGalleryResult(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 启动流程：先判断是否选过语言，再决定弹语言选择或关于说明
        startLaunchFlow()
    }

    override fun initUI() {
        super.initUI()
        tvCount = findViewById(R.id.tvCount)
        tvStatus = findViewById(R.id.tvStatus)
        btnPause = findViewById(R.id.btnPause)
        btnHistory = findViewById(R.id.btnHistory)
        btnGallery = findViewById(R.id.btnGallery)
        btnSettings = findViewById(R.id.btnSettings)
        btnExport = findViewById(R.id.btnExport)

        btnPause.setOnClickListener { togglePause() }
        btnHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
        btnGallery.setOnClickListener {
            pickPhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        btnExport.setOnClickListener { showExportDialog() }

        // 应用设置
        // 关闭库自带的震动/声音，改由我们自己在"成功保存"时触发（避免连续扫描时每帧都震动）
        cameraScan.setVibrate(false)
        cameraScan.setPlayBeep(false)
        // 关闭自动停止分析，由我们自己控制连续扫描
        cameraScan.setAutoStopAnalyze(false)
        updatePauseState()
    }

    override fun onResume() {
        super.onResume()
        // 从设置页返回时，重新应用设置
        repository.deduplicator.setCooldown(settings.cooldownMs)
        // 刷新历史数量显示
        refreshCount()
    }

    /**
     * 识别结果回调（连续扫描核心）
     */
    override fun onScanResultCallback(result: AnalyzeResult<DecodeResult>) {
        val decodeResult = result.result
        val texts = decodeResult.texts
        if (texts.isEmpty()) {
            // 没有结果，继续分析
            return
        }

        // 保存所有识别结果（去重逻辑在 repository.save 内）
        var savedCount = 0
        lifecycleScope.launch {
            for (text in texts) {
                val saved = withContext(Dispatchers.IO) {
                    repository.save(text)
                }
                if (saved) savedCount++
            }
            if (savedCount > 0) {
                scannedCount += savedCount
                runOnUiThread {
                    tvCount.text = getString(R.string.scanned_count, scannedCount)
                    tvStatus.text = getString(R.string.scan_success, savedCount)
                    // 闪烁提示
                    tvStatus.animate().alpha(1f).setDuration(300).start()
                    tvStatus.postDelayed({
                        tvStatus.animate().alpha(0.5f).setDuration(500).start()
                    }, 800)
                    // 成功保存后：震动一次（按设置开关）
                    if (settings.vibrate) {
                        vibrateOnce()
                    }
                }
            }

            // 根据设置决定是否自动暂停
            if (settings.autoPauseAfterScan && savedCount > 0) {
                runOnUiThread {
                    isPaused.set(true)
                    cameraScan.setAnalyzeImage(false)
                    updatePauseState()
                }
            } else if (isPaused.get()) {
                // 用户手动暂停时，不自动恢复
            } else {
                // 确保分析继续进行（连续扫描）
                cameraScan.setAnalyzeImage(true)
            }
        }
    }

    /**
     * 震动一次（成功保存一个二维码时触发）
     */
    private fun vibrateOnce() {
        try {
            val vibrator = getSystemService(android.content.Context.VIBRATOR_SERVICE)
                    as? android.os.Vibrator
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(
                    android.os.VibrationEffect.createOneShot(80, android.os.VibrationEffect.DEFAULT_AMPLITUDE)
                )
            }
        } catch (e: Exception) {
            LogX.w(e)
        }
    }

    /**
     * 切换暂停/继续
     */
    private fun togglePause() {
        if (isPaused.get()) {
            // 继续扫描
            isPaused.set(false)
            cameraScan.setAnalyzeImage(true)
            tvStatus.text = getString(R.string.scanning)
        } else {
            // 暂停扫描
            isPaused.set(true)
            cameraScan.setAnalyzeImage(false)
            tvStatus.text = getString(R.string.paused)
        }
        updatePauseState()
    }

    private fun updatePauseState() {
        btnPause.setImageResource(
            if (isPaused.get()) R.drawable.ic_play else R.drawable.ic_pause
        )
        tvStatus.text = if (isPaused.get()) getString(R.string.paused) else getString(R.string.scanning)
    }

    private fun refreshCount() {
        lifecycleScope.launch {
            val count = withContext(Dispatchers.IO) { repository.count() }
            runOnUiThread {
                tvCount.text = getString(R.string.scanned_count, count)
            }
        }
    }

    /**
     * 处理相册识别结果
     */
    private fun processGalleryResult(uri: android.net.Uri) {
        lifecycleScope.launch {
            try {
                val bitmap = getBitmapFromUri(this@ScanActivity, uri) ?: run {
                    Toast.makeText(this@ScanActivity, R.string.gallery_decode_fail, Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val result = withContext(Dispatchers.IO) {
                    WeChatQRCodeDetector.detectAndDecode(bitmap)
                }
                if (result.isNotEmpty()) {
                    var saved = 0
                    for (text in result) {
                        if (withContext(Dispatchers.IO) { repository.save(text) }) saved++
                    }
                    val msg = if (saved > 0) {
                        getString(R.string.gallery_success, saved)
                    } else {
                        getString(R.string.gallery_duplicate)
                    }
                    Toast.makeText(this@ScanActivity, msg, Toast.LENGTH_SHORT).show()
                    refreshCount()
                } else {
                    Toast.makeText(this@ScanActivity, R.string.gallery_no_qrcode, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                LogX.w(e)
                Toast.makeText(this@ScanActivity, R.string.gallery_decode_fail, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * 启动流程：未选过语言先弹语言选择，否则直接进入关于说明流程
     */
    private fun startLaunchFlow() {
        window.decorView.postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            if (!LocaleManager.hasChosen(this)) {
                showLanguageDialog(firstLaunch = true)
            } else {
                showAboutOnLaunchIfNeeded()
            }
        }, 400)
    }

    /**
     * 弹出语言选择对话框
     * @param firstLaunch 是否首次进入（首次选完语言后接着弹关于说明）
     */
    private fun showLanguageDialog(firstLaunch: Boolean) {
        val view = layoutInflater.inflate(R.layout.dialog_language, null)
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(view)
            .setCancelable(false)
            .create()
        dialog.setCanceledOnTouchOutside(false)

        view.findViewById<android.widget.Button>(R.id.btnLangZh).setOnClickListener {
            LocaleManager.setLanguage(this, LocaleManager.LANG_ZH)
            dialog.dismiss()
            recreate()
            if (firstLaunch) {
                showAboutOnLaunchIfNeeded()
            }
        }
        view.findViewById<android.widget.Button>(R.id.btnLangEn).setOnClickListener {
            LocaleManager.setLanguage(this, LocaleManager.LANG_EN)
            dialog.dismiss()
            recreate()
            if (firstLaunch) {
                showAboutOnLaunchIfNeeded()
            }
        }
        dialog.show()
    }

    /**
     * 启动时弹出关于说明（可勾选"以后不再显示"）
     */
    private fun showAboutOnLaunchIfNeeded() {
        if (settings.dismissAboutOnLaunch) return
        // 延迟到界面完全显示后弹出，避免影响摄像头初始化
        window.decorView.postDelayed({
            if (!isFinishing && !isDestroyed) {
                showAboutDialog(showDontShowAgain = true)
            }
        }, 400)
    }

    /**
     * 弹出关于说明对话框
     * @param showDontShowAgain 是否显示"以后不再显示"复选框
     */
    private fun showAboutDialog(showDontShowAgain: Boolean) {
        val view = layoutInflater.inflate(R.layout.dialog_about, null)
        val cbDontShowAgain = view.findViewById<android.widget.CheckBox>(R.id.cbDontShowAgain)
        if (!showDontShowAgain) {
            cbDontShowAgain.visibility = View.GONE
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(view)
            .setPositiveButton(R.string.got_it) { _, _ ->
                if (showDontShowAgain && cbDontShowAgain.isChecked) {
                    settings.dismissAboutOnLaunch = true
                }
            }
            .show()
    }

    /**
     * 弹出扫码文本汇总对话框（可长按复制、可导出 TXT）
     */
    private fun showExportDialog() {
        lifecycleScope.launch {
            val records = withContext(Dispatchers.IO) { repository.getAllOnce() }
            if (records.isEmpty()) {
                Toast.makeText(this@ScanActivity, R.string.export_no_records, Toast.LENGTH_SHORT).show()
                return@launch
            }

            // 整合所有记录为纯文本
            val sb = StringBuilder()
            records.forEachIndexed { index, record ->
                if (index > 0) sb.append("\n\n")
                sb.append(record.content)
            }

            // 构建对话框视图
            val view = layoutInflater.inflate(R.layout.dialog_export, null)
            val tvCount = view.findViewById<TextView>(R.id.tvSummaryCount)
            val tvContent = view.findViewById<TextView>(R.id.tvExportContent)
            tvCount.text = getString(R.string.summary_count, records.size)
            tvContent.text = sb.toString()

            androidx.appcompat.app.AlertDialog.Builder(this@ScanActivity)
                .setView(view)
                .setPositiveButton(R.string.export_txt) { _, _ ->
                    exportToTxt(records)
                }
                .setNeutralButton(R.string.copy_all) { _, _ ->
                    copyToClipboard(sb.toString())
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    /**
     * 复制文本到剪贴板
     */
    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("扫码文本", text))
        Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
    }

    /**
     * 导出为 TXT 文件并通过系统分享发送
     */
    private fun exportToTxt(records: List<com.king.wechat.qrcode.app.data.ScanRecord>) {
        lifecycleScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val dir = File(cacheDir, "exports")
                    if (!dir.exists()) dir.mkdirs()
                    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                    val f = File(dir, "扫码记录_$timestamp.txt")
                    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    f.bufferedWriter(Charsets.UTF_8).use { writer ->
                        records.forEachIndexed { index, record ->
                            writer.write("【${index + 1}】${record.content}\n")
                            writer.write("类型：${record.type}\n")
                            writer.write("时间：${dateFormat.format(Date(record.scannedAt))}\n")
                            writer.write("----------------------------------------\n")
                        }
                    }
                    f
                }
                val uri = FileProvider.getUriForFile(this@ScanActivity, "$packageName.fileprovider", file)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(shareIntent, getString(R.string.share_title)))
            } catch (e: Exception) {
                LogX.w(e)
                Toast.makeText(this@ScanActivity, R.string.export_fail, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun createAnalyzer(): Analyzer<DecodeResult> {
        // 输出二维码顶点信息（用于后续可能的框选展示）
        return WeChatScanningAnalyzer(true)
    }

    override fun getLayoutId(): Int {
        return R.layout.activity_scan
    }

    override fun getViewfinderViewId(): Int {
        return R.id.viewfinderView
    }
}
