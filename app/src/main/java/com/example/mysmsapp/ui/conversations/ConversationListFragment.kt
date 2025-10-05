package com.example.mysmsapp.ui.conversations

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mysmsapp.R
import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.databinding.FragmentConversationListBinding
import kotlinx.coroutines.launch

class ConversationListFragment : Fragment() {
    private var _binding: FragmentConversationListBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var adapter: ConversationAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentConversationListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        setupSwipeRefresh()
        loadConversations()
    }
    
    override fun onPause() {
        super.onPause()
        // Save current scroll position and offset to companion object
        val layoutManager = binding.recyclerView.layoutManager as? LinearLayoutManager
        lastScrollPosition = layoutManager?.findFirstVisibleItemPosition() ?: -1
        val firstVisibleView = layoutManager?.findViewByPosition(lastScrollPosition)
        lastScrollOffset = firstVisibleView?.top ?: 0
        android.util.Log.d("ConversationList", "Saved scroll position: $lastScrollPosition, offset: $lastScrollOffset")
    }
    
    companion object {
        private var lastScrollPosition: Int = -1
        private var lastScrollOffset: Int = 0
    }
    
    private fun setupRecyclerView() {
        adapter = ConversationAdapter(
            onClick = { conversation ->
                android.util.Log.d("ConversationList", "Clicked conversation: ${conversation.recipients}")
                navigateToThread(conversation.threadId)
            },
            onLongClick = { conversation ->
                android.util.Log.d("ConversationList", "Long clicked conversation: ${conversation.recipients}")
                // TODO: Handle long click (selection mode)
            },
            isSelected = { _ -> false }
        )
        
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter
    }
    
    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener {
            android.util.Log.d("ConversationList", "Swipe refresh triggered")
            refreshConversations()
        }
        
        // Set refresh colors
        binding.swipeRefresh.setColorSchemeResources(
            android.R.color.holo_blue_bright,
            android.R.color.holo_green_light,
            android.R.color.holo_orange_light,
            android.R.color.holo_red_light
        )
    }
    
    private fun refreshConversations() {
        lifecycleScope.launch {
            try {
                android.util.Log.d("ConversationList", "Refreshing conversations...")
                
                // Simulate refresh delay
                kotlinx.coroutines.delay(1000)
                
                // Reload conversations
                loadConversations()
                
                android.util.Log.d("ConversationList", "Conversations refreshed successfully")
            } catch (e: Exception) {
                android.util.Log.e("ConversationList", "Error refreshing conversations", e)
            } finally {
                // Always stop the refresh indicator
                binding.swipeRefresh.isRefreshing = false
            }
        }
    }
    
    private fun navigateToThread(threadId: Long) {
        try {
            val bundle = Bundle().apply {
                putLong("threadId", threadId)
            }
            findNavController().navigate(R.id.action_conversationList_to_thread, bundle)
        } catch (e: Exception) {
            android.util.Log.e("ConversationList", "Error navigating to thread", e)
        }
    }
    
    private fun loadConversations() {
        lifecycleScope.launch {
            try {
                android.util.Log.d("ConversationList", "Loading conversations from database...")
                
                // Get database instance
                val database = AppDatabase.getInstance(requireContext())
                
                // Load conversations from database
                val conversations = database.conversationDao().getAllOnce()
                
                android.util.Log.d("ConversationList", "Loaded ${conversations.size} conversations from database")
                
                if (conversations.isEmpty()) {
                    binding.empty.visibility = View.VISIBLE
                    binding.recyclerView.visibility = View.GONE
                } else {
                    binding.empty.visibility = View.GONE
                    binding.recyclerView.visibility = View.VISIBLE
                    adapter.submitList(conversations)
                    
                    // Restore scroll position immediately if we have one saved
                    if (lastScrollPosition >= 0) {
                        val layoutManager = binding.recyclerView.layoutManager as? LinearLayoutManager
                        // Restore immediately without animation
                        layoutManager?.scrollToPositionWithOffset(lastScrollPosition, lastScrollOffset)
                        android.util.Log.d("ConversationList", "Restored scroll position to: $lastScrollPosition with offset: $lastScrollOffset")
                    }
                }
                
            } catch (e: Exception) {
                android.util.Log.e("ConversationList", "Error loading conversations from database", e)
                binding.empty.visibility = View.VISIBLE
                binding.recyclerView.visibility = View.GONE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}