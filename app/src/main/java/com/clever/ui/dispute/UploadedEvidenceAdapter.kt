package com.clever.ui.dispute

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.clever.data.model.UploadedEvidence
import com.clever.databinding.ItemUploadedEvidenceBinding

class UploadedEvidenceAdapter(
    private val items: List<UploadedEvidence>,
    private val onRemove: (UploadedEvidence) -> Unit
) : RecyclerView.Adapter<UploadedEvidenceAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemUploadedEvidenceBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemUploadedEvidenceBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.tvFileName.text = item.fileName
        holder.binding.tvFileDescription.text = item.description
        holder.binding.btnRemove.setOnClickListener { onRemove(item) }
    }

    override fun getItemCount() = items.size
}
