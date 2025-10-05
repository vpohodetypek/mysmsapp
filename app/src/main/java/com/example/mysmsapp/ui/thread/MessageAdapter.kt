package com.example.mysmsapp.ui.thread

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmsapp.R
import com.example.mysmsapp.data.entity.Message
import com.example.mysmsapp.utils.ContactHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MessageAdapter : RecyclerView.Adapter<MessageAdapter.MessageViewHolder>() {
    
    private var messages = listOf<Message>()
    
    fun submitList(messages: List<Message>) {
        this.messages = messages
        notifyDataSetChanged()
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_message, parent, false)
        return MessageViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        holder.bind(messages[position])
    }
    
    override fun getItemCount() = messages.size
    
    class MessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val messageText: TextView = itemView.findViewById(R.id.message_text)
        private val timestampText: TextView = itemView.findViewById(R.id.timestamp_text)
        private val messageBubble: LinearLayout = itemView.findViewById(R.id.message_bubble)
        private val messageBubbleContainer: LinearLayout = itemView.findViewById(R.id.message_bubble_container)
        private val timestampContainer: LinearLayout = itemView.findViewById(R.id.timestamp_container)
        
        fun bind(message: Message) {
            messageText.text = message.body
            timestampText.text = formatTimestamp(message.date)
            
            // Determine if message is sent or received
            val isSent = message.type == 2 // 2 = sent, 1 = received
            
            if (isSent) {
                // Sent message - align right, blue bubble
                setupSentMessage()
            } else {
                // Received message - align left, light blue bubble
                setupReceivedMessage()
            }
        }
        
        private fun setupSentMessage() {
            // Set sent message styling
            messageBubble.setBackgroundResource(R.drawable.message_bubble_sent)
            messageText.setTextColor(itemView.context.getColor(R.color.message_text_sent))
            
            // Align message to the right
            messageBubbleContainer.gravity = android.view.Gravity.END
            
            // Align timestamp to the right
            timestampContainer.gravity = android.view.Gravity.END
        }
        
        private fun setupReceivedMessage() {
            // Set received message styling
            messageBubble.setBackgroundResource(R.drawable.message_bubble_received)
            messageText.setTextColor(itemView.context.getColor(R.color.message_text_received))
            
            // Align message to the left
            messageBubbleContainer.gravity = android.view.Gravity.START
            
            // Align timestamp to the left
            timestampContainer.gravity = android.view.Gravity.START
        }
        
        private fun formatTimestamp(timestamp: Long): String {
            val date = Date(timestamp)
            val today = Date()
            val yesterday = Date(today.time - 24 * 60 * 60 * 1000)
            
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
            
            val messageDate = dateFormat.format(date)
            val todayDate = dateFormat.format(today)
            val yesterdayDate = dateFormat.format(yesterday)
            
            return when (messageDate) {
                todayDate -> "Today " + timeFormat.format(date)
                yesterdayDate -> "Yesterday " + timeFormat.format(date)
                else -> dateFormat.format(date) + " " + timeFormat.format(date)
            }
        }
    }
}