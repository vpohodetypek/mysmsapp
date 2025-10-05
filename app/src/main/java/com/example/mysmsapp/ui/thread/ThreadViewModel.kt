package com.example.mysmsapp.ui.thread

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mysmsapp.data.entity.Message
import com.example.mysmsapp.data.repository.MessageRepository
import com.example.mysmsapp.sms.AppSmsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ThreadState(
    val threadId: Long = -1L,
    val isLoading: Boolean = false,
    val items: List<Message> = emptyList(),
    val canLoadMore: Boolean = false,
    val error: String? = null
)

class ThreadViewModel(
    private val messageRepository: MessageRepository,
    private val smsManager: AppSmsManager
) : ViewModel() {
    private val threadIdFlow = MutableStateFlow(-1L)
    private val loadingFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<String?>(null)

    private val messagesFlow = threadIdFlow.flatMapLatest { id ->
        if (id <= 0) MutableStateFlow(emptyList()) else messageRepository.getMessagesForThread(id)
    }

    val state: StateFlow<ThreadState> = combine(
        threadIdFlow,
        loadingFlow,
        errorFlow,
        messagesFlow
    ) { id, loading, error, messages ->
        ThreadState(
            threadId = id,
            isLoading = loading,
            items = messages.sortedBy { it.date },
            canLoadMore = messages.size >= PAGE_SIZE,
            error = error
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, ThreadState(isLoading = true))

    fun setThreadId(threadId: Long) { threadIdFlow.value = threadId }

    fun sendMessage(address: String, body: String, subscriptionId: Int?) {
        viewModelScope.launch {
            try {
                smsManager.sendSmsMessage(address, body, subscriptionId)
            } catch (t: Throwable) {
                errorFlow.emit(t.message)
            }
        }
    }

    fun deleteMessage(messageId: Long) {
        viewModelScope.launch { messageRepository.deleteMessage(messageId) }
    }

    fun markAsRead() {
        val id = threadIdFlow.value
        if (id > 0) viewModelScope.launch { messageRepository.markThreadAsRead(id) }
    }

    fun loadMore(before: Long) {
        val threadId = threadIdFlow.value
        if (threadId <= 0) return
        viewModelScope.launch {
            try {
                loadingFlow.emit(true)
                messageRepository.loadBefore(threadId, before, PAGE_SIZE)
                loadingFlow.emit(false)
            } catch (t: Throwable) {
                errorFlow.emit(t.message)
                loadingFlow.emit(false)
            }
        }
    }

    companion object { private const val PAGE_SIZE = 50 }
}


