package com.clever.ui.dashboard

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.clever.R
import com.clever.data.model.ChargebackCase
import com.clever.databinding.ItemChargebackBinding

class ChargebackAdapter(
    private val items: List<ChargebackCase>,
    private val onClick: (ChargebackCase) -> Unit
) : RecyclerView.Adapter<ChargebackAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemChargebackBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemChargebackBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val cb = items[position]
        val ctx = holder.binding.root.context

        holder.binding.tvCbId.text = cb.id
        holder.binding.tvCbAmount.text = "$${String.format("%.2f", cb.amount / 100.0)}"
        holder.binding.tvCbDays.text = "${cb.daysRemaining} days"

        val dotColor = when {
            cb.daysRemaining <= 14 -> ContextCompat.getColor(ctx, R.color.urgency_high)
            cb.daysRemaining <= 30 -> ContextCompat.getColor(ctx, R.color.urgency_medium)
            else -> ContextCompat.getColor(ctx, R.color.urgency_low)
        }
        val dot = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(dotColor)
        }
        holder.binding.urgencyDot.background = dot

        holder.binding.root.setOnClickListener { onClick(cb) }
    }

    override fun getItemCount() = items.size
}
