package com.seklysmorka.remote.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.seklysmorka.remote.data.entities.CommandLog
import com.seklysmorka.remote.databinding.ItemLogBinding
import java.text.SimpleDateFormat
import java.util.*

class LogAdapter : ListAdapter<CommandLog, LogAdapter.ViewHolder>(DIFF) {

    private val dateFormat = SimpleDateFormat("MM/dd HH:mm:ss", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemLogBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(log: CommandLog) {
            binding.textLogCommand.text = log.commandType.name
            binding.textLogStatus.text = if (log.success) "\u2705" else "\u274C"
            binding.textLogDetails.text = "${dateFormat.format(Date(log.timestamp))} | ${log.sender} | ${log.message}"
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<CommandLog>() {
            override fun areItemsTheSame(a: CommandLog, b: CommandLog) = a.id == b.id
            override fun areContentsTheSame(a: CommandLog, b: CommandLog) = a == b
        }
    }
}
