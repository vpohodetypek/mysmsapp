package com.example.mysmsapp.ui.thread

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.databinding.FragmentThreadBinding
import kotlinx.coroutines.launch

class ThreadFragment : Fragment() {
    private var _binding: FragmentThreadBinding? = null
    private val binding get() = _binding!!
    
    private var threadId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            threadId = it.getLong("threadId", -1L)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentThreadBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        loadMessages()
    }
    
    private fun setupRecyclerView() {
        val layoutManager = LinearLayoutManager(context)
        // Don't reverse layout - we want normal order with latest at bottom
        layoutManager.stackFromEnd = true // Start from bottom to show latest messages
        binding.recyclerView.layoutManager = layoutManager
        binding.recyclerView.adapter = MessageAdapter()
    }
    
    private fun loadMessages() {
        lifecycleScope.launch {
            try {
                android.util.Log.d("ThreadFragment", "Loading messages for thread $threadId")
                
                val database = AppDatabase.getInstance(requireContext())
                val messages = database.messageDao().getMessagesByThread(threadId)
                
                android.util.Log.d("ThreadFragment", "Loaded ${messages.size} messages for thread $threadId")
                
                // Display messages in RecyclerView (latest at bottom)
                val adapter = binding.recyclerView.adapter as MessageAdapter
                adapter.submitList(messages) // Show messages in chronological order
                
            } catch (e: Exception) {
                android.util.Log.e("ThreadFragment", "Error loading messages", e)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}