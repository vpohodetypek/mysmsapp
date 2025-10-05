package com.example.mysmsapp.ui.compose

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mysmsapp.R
import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.databinding.FragmentComposeBinding
import kotlinx.coroutines.launch

class ComposeFragment : Fragment() {
    private var _binding: FragmentComposeBinding? = null
    private val binding get() = _binding!!

    private lateinit var recentContactsAdapter: RecentContactsAdapter
    private lateinit var contactsAdapter: ContactSelectAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentComposeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecentContacts()
        setupContactsList()
        setupSearch()
        loadData()
    }

    private fun setupRecentContacts() {
        // Setup horizontal recycler for recent contacts
        val layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.recentContactsRecycler.layoutManager = layoutManager
        
        recentContactsAdapter = RecentContactsAdapter { phoneNumber ->
            // Navigate to thread with this contact
            navigateToThread(phoneNumber)
        }
        binding.recentContactsRecycler.adapter = recentContactsAdapter
    }
    
    private fun setupContactsList() {
        // Setup vertical recycler for all contacts
        contactsAdapter = ContactSelectAdapter { phoneNumber ->
            // Navigate to thread with this contact
            navigateToThread(phoneNumber)
        }
        binding.contactsRecycler.adapter = contactsAdapter
    }
    
    private fun setupSearch() {
        binding.contactSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterContacts(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }
    
    private fun loadData() {
        lifecycleScope.launch {
            try {
                val database = AppDatabase.getInstance(requireContext())
                
                // Load recent conversations (last 10)
                val recentConversations = database.conversationDao().getAllOnce().take(10)
                recentContactsAdapter.submitList(recentConversations)
                
                // Load all contacts
                val allConversations = database.conversationDao().getAllOnce()
                contactsAdapter.submitList(allConversations)
                
            } catch (e: Exception) {
                android.util.Log.e("ComposeFragment", "Error loading contacts", e)
            }
        }
    }
    
    private fun filterContacts(query: String) {
        // Filter logic will be handled by adapter
        contactsAdapter.filter(query)
    }
    
    private fun navigateToThread(phoneNumber: String) {
        lifecycleScope.launch {
            try {
                val database = AppDatabase.getInstance(requireContext())
                // Find conversation by phone number
                val conversation = database.conversationDao().getAllOnce()
                    .find { it.recipients == phoneNumber }
                
                if (conversation != null) {
                    val bundle = Bundle().apply {
                        putLong("threadId", conversation.threadId)
                    }
                    findNavController().navigate(R.id.action_compose_to_thread, bundle)
                }
            } catch (e: Exception) {
                android.util.Log.e("ComposeFragment", "Error navigating to thread", e)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
