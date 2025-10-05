package com.example.mysmsapp.ui.conversations

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmsapp.R
import com.example.mysmsapp.data.entity.Conversation
import com.example.mysmsapp.databinding.ListItemConversationBinding
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class ConversationAdapter(
    private val onClick: (Conversation) -> Unit,
    private val onLongClick: (Conversation) -> Unit,
    private val isSelected: (Long) -> Boolean
) : ListAdapter<Conversation, ConversationAdapter.VH>(Diff) {

    object Diff : DiffUtil.ItemCallback<Conversation>() {
        override fun areItemsTheSame(oldItem: Conversation, newItem: Conversation): Boolean =
            oldItem.threadId == newItem.threadId

        override fun areContentsTheSame(oldItem: Conversation, newItem: Conversation): Boolean =
            oldItem == newItem
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ListItemConversationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position), onClick, onLongClick, isSelected)
    }

    class VH(private val binding: ListItemConversationBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            item: Conversation,
            onClick: (Conversation) -> Unit,
            onLongClick: (Conversation) -> Unit,
            isSelected: (Long) -> Boolean
        ) {
            // Get contact info to display name instead of number
            val contactInfo = com.example.mysmsapp.utils.ContactHelper.getContactInfoByPhone(binding.root.context, item.recipients)
            val displayName = contactInfo?.name ?: item.recipients
            
            binding.title.text = displayName
            binding.snippet.text = item.snippet
            binding.timestamp.text = formatTimestamp(item.date)
            if (item.read) {
                binding.unreadBadge.visibility = View.GONE
            } else {
                binding.unreadBadge.visibility = View.VISIBLE
                // Set badge text if needed
                // binding.unreadBadge.text = "1" // or actual unread count
            }
            binding.pinIcon.visibility = if (item.pinned) View.VISIBLE else View.GONE

            // Set avatar with first letter/digit
            setAvatarText(item.recipients)

            val selected = isSelected(item.threadId)
            binding.root.isActivated = selected

            binding.root.setOnClickListener { onClick(item) }
            binding.root.setOnLongClickListener { onLongClick(item); true }
        }

        private fun setAvatarText(phoneNumber: String) {
            try {
                // Get contact info
                val contactInfo = com.example.mysmsapp.utils.ContactHelper.getContactInfoByPhone(binding.root.context, phoneNumber)
                val contactPhoto = contactInfo?.photoUri
                val contactName = contactInfo?.name
                
                // Check if contact has a photo
                if (!contactPhoto.isNullOrBlank()) {
                    // Show contact photo, hide text
                    binding.avatar.setImageURI(android.net.Uri.parse(contactPhoto))
                    binding.avatarText.visibility = View.GONE
                    binding.avatar.scaleType = ImageView.ScaleType.CENTER_CROP
                } else {
                    // No photo available - show colored circle with letter
                    binding.avatar.setImageDrawable(null)
                    binding.avatarText.visibility = View.VISIBLE
                    
                    // Determine first character to display
                    val firstChar = when {
                        !contactName.isNullOrBlank() -> contactName.first().uppercaseChar().toString()
                        phoneNumber.isNotBlank() -> phoneNumber.firstOrNull { it.isDigit() }?.toString() ?: "+"
                        else -> "?"
                    }
                    
                    // Set avatar text
                    binding.avatarText.text = firstChar
                    
                    // Set colored background based on contact name or phone number
                    val identifier = contactName ?: phoneNumber
                    val colorRes = getAvatarColorForName(identifier)
                    binding.avatar.setBackgroundResource(colorRes)
                }
                
            } catch (e: Exception) {
                // Fallback to colored circle
                binding.avatar.setImageDrawable(null)
                binding.avatarText.visibility = View.VISIBLE
                binding.avatarText.text = "?"
                binding.avatar.setBackgroundResource(R.drawable.avatar_circle_blue)
            }
        }
        
        private fun getAvatarColorForName(name: String): Int {
            val drawables = listOf(
                R.drawable.avatar_circle_blue,
                R.drawable.avatar_circle_green,
                R.drawable.avatar_circle_orange,
                R.drawable.avatar_circle_purple,
                R.drawable.avatar_circle_red,
                R.drawable.avatar_circle_brown,
                R.drawable.avatar_circle_blue_grey,
                R.drawable.avatar_circle_pink
            )
            val index = name.hashCode().mod(drawables.size)
            return drawables[index]
        }
        
        private fun formatTimestamp(epochMillis: Long): CharSequence {
            val zone = ZoneId.systemDefault()
            val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
            val today = LocalDate.now(zone)
            val yesterday = today.minusDays(1)
            return when (date) {
                today -> "Today " + DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochMilli(epochMillis).atZone(zone))
                yesterday -> "Yesterday " + DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochMilli(epochMillis).atZone(zone))
                else -> DateTimeFormatter.ofPattern("MMM d").format(date)
            }
        }
    }
}


