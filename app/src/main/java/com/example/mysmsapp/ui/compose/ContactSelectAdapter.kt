package com.example.mysmsapp.ui.compose

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmsapp.R
import com.example.mysmsapp.data.entity.Conversation
import com.google.android.material.imageview.ShapeableImageView

class ContactSelectAdapter(
    private val onContactClick: (String) -> Unit
) : RecyclerView.Adapter<ContactSelectAdapter.ViewHolder>() {

    private var allConversations = listOf<Conversation>()
    private var filteredConversations = listOf<Conversation>()

    fun submitList(list: List<Conversation>) {
        allConversations = list
        filteredConversations = list
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        filteredConversations = if (query.isBlank()) {
            allConversations
        } else {
            allConversations.filter { conversation ->
                // Simple text match on phone number
                // Contact name filtering will be done when displaying
                conversation.recipients.contains(query, ignoreCase = true)
            }
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contact_select, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(filteredConversations[position], onContactClick)
    }

    override fun getItemCount() = filteredConversations.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val avatar: ShapeableImageView = itemView.findViewById(R.id.avatar)
        private val avatarText: TextView = itemView.findViewById(R.id.avatar_text)
        private val contactName: TextView = itemView.findViewById(R.id.contact_name)
        private val contactPhone: TextView = itemView.findViewById(R.id.contact_phone)

        fun bind(conversation: Conversation, onClick: (String) -> Unit) {
            // Get contact info
            val contactInfo = com.example.mysmsapp.utils.ContactHelper.getContactInfoByPhone(
                itemView.context,
                conversation.recipients
            )
            val contactPhoto = contactInfo?.photoUri
            val displayName = contactInfo?.name ?: conversation.recipients

            // Set name and phone
            contactName.text = displayName
            contactPhone.text = conversation.recipients

            // Set avatar
            if (!contactPhoto.isNullOrBlank()) {
                // Show contact photo
                avatar.setImageURI(android.net.Uri.parse(contactPhoto))
                avatarText.visibility = View.GONE
            } else {
                // Show colored circle with letter
                avatar.setImageDrawable(null)
                avatarText.visibility = View.VISIBLE
                
                val firstChar = when {
                    contactInfo?.name != null -> displayName.first().uppercaseChar().toString()
                    conversation.recipients.isNotBlank() -> conversation.recipients.firstOrNull { it.isDigit() }?.toString() ?: "+"
                    else -> "?"
                }
                avatarText.text = firstChar
                
                // Set colored background
                val colorRes = getAvatarColorForName(displayName)
                avatar.setBackgroundResource(colorRes)
            }

            itemView.setOnClickListener {
                onClick(conversation.recipients)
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
    }
}
