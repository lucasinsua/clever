package com.clever.ui.dispute

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.clever.R
import com.clever.data.model.EvidenceItem
import com.clever.data.model.EvidencePriority
import com.clever.databinding.ItemEvidenceBinding

class EvidenceAdapter(
    private val items: List<EvidenceItem>,
    private val onCheckedChange: (EvidenceItem, Boolean) -> Unit
) : RecyclerView.Adapter<EvidenceAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemEvidenceBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemEvidenceBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val ctx = holder.binding.root.context

        holder.binding.cbGathered.isChecked = item.gathered
        holder.binding.tvItem.text = item.item
        holder.binding.tvHowToGet.text = item.howToGet

        val (priorityText, priorityColor) = when (item.priority) {
            EvidencePriority.REQUIRED -> "REQUIRED" to ContextCompat.getColor(ctx, R.color.status_error)
            EvidencePriority.RECOMMENDED -> "RECOMMENDED" to ContextCompat.getColor(ctx, R.color.status_info)
        }
        holder.binding.tvPriority.text = priorityText
        holder.binding.tvPriority.setTextColor(priorityColor)

        holder.binding.cbGathered.setOnCheckedChangeListener { _, isChecked ->
            onCheckedChange(item, isChecked)
        }
    }

    override fun getItemCount() = items.size
}
