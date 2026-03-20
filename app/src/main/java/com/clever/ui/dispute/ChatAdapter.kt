package com.clever.ui.dispute

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.clever.R
import com.clever.data.model.ConversationMessage
import com.clever.databinding.ItemChatMessageBinding

class ChatAdapter(
    private val messages: List<ConversationMessage>
) : RecyclerView.Adapter<ChatAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemChatMessageBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemChatMessageBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val msg = messages[position]
        val ctx = holder.binding.root.context

        holder.binding.tvRole.text = if (msg.role == "user") "You" else "Assistant"
        holder.binding.tvRole.setTextColor(
            if (msg.role == "user")
                ContextCompat.getColor(ctx, R.color.text_secondary)
            else
                ContextCompat.getColor(ctx, R.color.primary)
        )
        holder.binding.tvMessage.text = msg.content
    }

    override fun getItemCount() = messages.size
}
