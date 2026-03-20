package com.clever.ui.unreconciled

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.clever.R
import com.clever.data.model.UnreconciledAction
import com.clever.data.model.UnreconciledTransaction
import com.clever.data.model.UnreconciledType
import com.clever.databinding.ItemUnreconciledBinding

class UnreconciledAdapter(
    private val items: List<UnreconciledTransaction>,
    private val onAction: (UnreconciledTransaction, UnreconciledAction) -> Unit
) : RecyclerView.Adapter<UnreconciledAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemUnreconciledBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemUnreconciledBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val tx = items[position]
        val ctx = holder.binding.root.context

        // Layer badge
        val layerColor = when (tx.layer) {
            "SALES" -> ContextCompat.getColor(ctx, R.color.layer_sales)
            "SETTLEMENTS" -> ContextCompat.getColor(ctx, R.color.layer_settlements)
            "DEPOSITS" -> ContextCompat.getColor(ctx, R.color.layer_deposits)
            else -> ContextCompat.getColor(ctx, R.color.text_secondary)
        }
        holder.binding.tvLayerBadge.text = tx.layer
        holder.binding.tvLayerBadge.background = GradientDrawable().apply {
            setColor(layerColor)
            cornerRadius = 8f
        }

        // Status badge
        val statusColor = when (tx.type) {
            UnreconciledType.MISSING_PAYMENT,
            UnreconciledType.NOT_IN_SETTLEMENT,
            UnreconciledType.MISSING_DEPOSIT -> ContextCompat.getColor(ctx, R.color.status_error)
            UnreconciledType.FEE_DISCREPANCY,
            UnreconciledType.AMOUNT_MISMATCH,
            UnreconciledType.DELAYED_DEPOSIT -> ContextCompat.getColor(ctx, R.color.status_warning)
            else -> ContextCompat.getColor(ctx, R.color.status_error)
        }
        holder.binding.tvStatusBadge.text = tx.status.replace("_", " ")
        holder.binding.tvStatusBadge.setTextColor(statusColor)

        // Amount
        holder.binding.tvAmount.text = "$${String.format("%.2f", tx.amount / 100.0)}"

        // Issue
        holder.binding.tvIssue.text = tx.issue

        // ID info
        val idParts = mutableListOf<String>()
        tx.paymentId?.let { idParts.add("Payment: $it") }
        tx.orderId?.let { idParts.add("Order: $it") }
        holder.binding.tvIdInfo.text = idParts.joinToString(" | ")

        // Action buttons based on type
        val (primaryAction, secondaryAction) = getActionsForType(tx.type)

        holder.binding.btnPrimaryAction.text = primaryAction.second
        holder.binding.btnPrimaryAction.setOnClickListener {
            onAction(tx, primaryAction.first)
        }

        holder.binding.btnSecondaryAction.text = secondaryAction.second
        holder.binding.btnSecondaryAction.setOnClickListener {
            onAction(tx, secondaryAction.first)
        }
    }

    private fun getActionsForType(type: UnreconciledType): Pair<Pair<UnreconciledAction, String>, Pair<UnreconciledAction, String>> {
        return when (type) {
            UnreconciledType.MISSING_PAYMENT,
            UnreconciledType.AMOUNT_MISMATCH ->
                Pair(UnreconciledAction.INVESTIGATE to "Investigate",
                    UnreconciledAction.FLAG_FOR_REVIEW to "Flag")

            UnreconciledType.ORPHANED_REFUND ->
                Pair(UnreconciledAction.INVESTIGATE to "Investigate",
                    UnreconciledAction.MARK_RESOLVED to "Resolve")

            UnreconciledType.NOT_IN_SETTLEMENT,
            UnreconciledType.GROSS_MISMATCH,
            UnreconciledType.FEE_DISCREPANCY ->
                Pair(UnreconciledAction.CONTACT_FISERV to "Contact Fiserv",
                    UnreconciledAction.FLAG_FOR_REVIEW to "Flag")

            UnreconciledType.MISSING_DEPOSIT,
            UnreconciledType.SHORT_DEPOSIT ->
                Pair(UnreconciledAction.CONTACT_BANK to "Contact Bank",
                    UnreconciledAction.CONTACT_FISERV to "Contact Fiserv")

            UnreconciledType.DELAYED_DEPOSIT ->
                Pair(UnreconciledAction.CONTACT_BANK to "Contact Bank",
                    UnreconciledAction.MARK_RESOLVED to "Resolve")
        }
    }

    override fun getItemCount() = items.size
}
