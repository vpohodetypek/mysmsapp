package com.example.mysmsapp.ui.compose

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmsapp.R
import com.example.mysmsapp.data.entity.Conversation
import com.google.android.material.imageview.ShapeableImageView

class RecentContactsAdapter(
    private val onContactClick: (String) -> Unit
) : RecyclerView.Adapter<RecentContactsAdapter.ViewHolder>() {

    private var conversations = listOf<Conversation>()

    fun submitList(list: List<Conversation>) {
        conversations = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recent_contact, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(conversations[position], onContactClick)
    }

    override fun getItemCount() = conversations.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val avatar: ShapeableImageView = itemView.findViewById(R.id.avatar)
        private val avatarText: TextView = itemView.findViewById(R.id.avatar_text)
        private val contactName: TextView = itemView.findViewById(R.id.contact_name)

        fun bind(conversation: Conversation, onClick: (String) -> Unit) {
            // Get contact info
            val contactInfo = com.example.mysmsapp.utils.ContactHelper.getContactInfoByPhone(
                itemView.context,
                conversation.recipients
            )
            val contactPhoto = contactInfo?.photoUri
            val displayName = contactInfo?.name ?: conversation.recipients

            // Set name
            contactName.text = displayName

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
                    !displayName.isNullOrBlank() -> displayName.first().uppercaseChar().toString()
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
