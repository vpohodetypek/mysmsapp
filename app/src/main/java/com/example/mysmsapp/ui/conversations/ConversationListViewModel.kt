package com.example.mysmsapp.ui.conversations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mysmsapp.data.entity.Conversation
import com.example.mysmsapp.data.repository.ConversationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ConversationListState(
    val isLoading: Boolean = false,
    val query: String = "",
    val items: List<Conversation> = emptyList(),
    val error: String? = null
)

class ConversationListViewModel(
    private val repository: ConversationRepository
) : ViewModel() {
    private val queryFlow = MutableStateFlow("")
    private val loadingFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<String?>(null)

    private val conversationsFlow = repository.getAllConversations()

    val state: StateFlow<ConversationListState> = combine(
        loadingFlow,
        queryFlow,
        errorFlow,
        conversationsFlow
    ) { loading, query, error, conversations ->
        val filtered = if (query.isBlank()) conversations else conversations.filter {
            it.snippet.contains(query, ignoreCase = true) || it.recipients.contains(query, ignoreCase = true)
        }
        ConversationListState(
            isLoading = loading,
            query = query,
            items = filtered,
            error = error
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, ConversationListState(isLoading = true))

    fun onSearchQueryChanged(query: String) {
        queryFlow.value = query
    }

    fun refresh() {
        viewModelScope.launch { loadingFlow.emit(true); loadingFlow.emit(false) }
    }

    fun archive(threadId: Long, archived: Boolean) {
        viewModelScope.launch { repository.archiveConversation(threadId, archived) }
    }

    fun pin(threadId: Long, pinned: Boolean) {
        viewModelScope.launch { repository.pinConversation(threadId, pinned) }
    }

    fun delete(threadId: Long) {
        viewModelScope.launch { repository.deleteConversation(threadId) }
    }
}


