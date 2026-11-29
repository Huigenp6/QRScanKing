package com.king.wechat.qrcode.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.CompoundButton
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.king.wechat.qrcode.app.data.ScanRepository
import com.king.wechat.qrcode.app.settings.LocaleManager
import com.king.wechat.qrcode.app.settings.SettingsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 设置页
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var settings: SettingsManager
    private lateinit var repository: ScanRepository

    private lateinit var swContinuous: Switch
    private lateinit var swVibrate: Switch
    private lateinit var swAutoPause: Switch
    private lateinit var spCooldown: Spinner
    private lateinit var tvLanguage: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        settings = SettingsManager(this)
        repository = ScanRepository(this)

        swContinuous = findViewById(R.id.swContinuous)
        swVibrate = findViewById(R.id.swVibrate)
        swAutoPause = findViewById(R.id.swAutoPause)
        spCooldown = findViewById(R.id.spCooldown)
        tvLanguage = findViewById(R.id.tvLanguage)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnClearHistory).setOnClickListener { clearHistory() }
        findViewById<View>(R.id.btnAbout).setOnClickListener { showAbout() }
        findViewById<View>(R.id.layoutLanguage).setOnClickListener { showLanguageDialog() }

        // 显示当前语言
        updateLanguageDisplay()

        // 加载当前设置
        swContinuous.isChecked = settings.continuousScan
        swVibrate.isChecked = settings.vibrate
        swAutoPause.isChecked = settings.autoPauseAfterScan

        // 冷却时间下拉框
        val cooldownOptions = arrayOf(
            getString(R.string.cooldown_0),   // 永久去重
            getString(R.string.cooldown_3),   // 3秒
            getString(R.string.cooldown_5),   // 5秒
            getString(R.string.cooldown_30)   // 30秒
        )
        val cooldownValues = longArrayOf(0L, 3000L, 5000L, 30000L)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, cooldownOptions)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spCooldown.adapter = adapter
        spCooldown.setSelection(cooldownValues.indexOf(settings.cooldownMs).let { if (it >= 0) it else 1 })

        // 监听设置变化
        swContinuous.setOnCheckedChangeListener { _, checked ->
            settings.continuousScan = checked
        }
        swVibrate.setOnCheckedChangeListener { _, checked ->
            settings.vibrate = checked
        }
        swAutoPause.setOnCheckedChangeListener { _, checked ->
            settings.autoPauseAfterScan = checked
        }
        spCooldown.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                settings.cooldownMs = cooldownValues[position]
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // 版本信息
        findViewById<TextView>(R.id.tvVersion).text =
            getString(R.string.version_info, BuildConfig.VERSION_NAME)
    }

    private fun clearHistory() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.clear_history)
            .setMessage(R.string.clear_history_confirm)
            .setPositiveButton(R.string.confirm) { _, _ ->
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) {
                        repository.deleteAll()
                        repository.deduplicator.clear()
                    }
                    Toast.makeText(this@SettingsActivity, R.string.cleared, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun updateLanguageDisplay() {
        tvLanguage.text = if (LocaleManager.getLanguage(this) == LocaleManager.LANG_EN) {
            getString(R.string.language_english)
        } else {
            getString(R.string.language_chinese)
        }
    }

    private fun showLanguageDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_language, null)
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(view)
            .create()

        view.findViewById<android.widget.Button>(R.id.btnLangZh).setOnClickListener {
            LocaleManager.setLanguage(this, LocaleManager.LANG_ZH)
            dialog.dismiss()
            recreate()
        }
        view.findViewById<android.widget.Button>(R.id.btnLangEn).setOnClickListener {
            LocaleManager.setLanguage(this, LocaleManager.LANG_EN)
            dialog.dismiss()
            recreate()
        }
        dialog.show()
    }

    private fun showAbout() {
        val view = layoutInflater.inflate(R.layout.dialog_about, null)
        // 设置页手动打开的关于，不显示"以后不再显示"复选框
        view.findViewById<android.widget.CheckBox>(R.id.cbDontShowAgain).visibility = View.GONE
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(view)
            .setPositiveButton(R.string.got_it, null)
            .show()
    }
}
