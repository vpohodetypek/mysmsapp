package com.example.mysmsapp.ui.compose

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmsapp.R
import com.example.mysmsapp.data.entity.Contact

class ContactSearchAdapter(
    private val onContactClick: (Contact) -> Unit
) : ListAdapter<Contact, ContactSearchAdapter.VH>(Diff) {

    object Diff : DiffUtil.ItemCallback<Contact>() {
        override fun areItemsTheSame(oldItem: Contact, newItem: Contact): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Contact, newItem: Contact): Boolean = oldItem == newItem
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_contact_search, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position), onContactClick)
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        private val name: TextView = view.findViewById(R.id.contact_name)
        private val phone: TextView = view.findViewById(R.id.contact_phone)

        fun bind(item: Contact, onClick: (Contact) -> Unit) {
            name.text = item.displayName.ifEmpty { item.phoneNumber }
            phone.text = item.phoneNumber
            itemView.setOnClickListener { onClick(item) }
        }
    }
}
