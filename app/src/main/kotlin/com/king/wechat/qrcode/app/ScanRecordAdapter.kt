package com.king.wechat.qrcode.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.king.wechat.qrcode.app.data.ContentType
import com.king.wechat.qrcode.app.data.ScanRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 扫码记录列表适配器
 */
class ScanRecordAdapter(
    private val onClick: (ScanRecord) -> Unit
) : ListAdapter<ScanRecord, ScanRecordAdapter.ViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_scan_record, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val record = getItem(position)
        holder.bind(record)
        holder.itemView.setOnClickListener { onClick(record) }
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvContent: TextView = itemView.findViewById(R.id.tvContent)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        private val tvType: TextView = itemView.findViewById(R.id.tvType)

        fun bind(record: ScanRecord) {
            tvContent.text = record.content
            tvTime.text = formatTime(record.scannedAt)
            tvType.text = typeLabel(record.type)
        }

        private fun formatTime(timestamp: Long): String {
            return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(Date(timestamp))
        }

        private fun typeLabel(type: String): String {
            return when (type) {
                ContentType.URL.name -> "网址"
                ContentType.TEL.name -> "电话"
                ContentType.WIFI.name -> "Wi-Fi"
                ContentType.TEXT.name -> "文本"
                else -> "其他"
            }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<ScanRecord>() {
            override fun areItemsTheSame(oldItem: ScanRecord, newItem: ScanRecord): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: ScanRecord, newItem: ScanRecord): Boolean {
                return oldItem == newItem
            }
        }
    }
}
