package com.example.mysmsapp.data.repository

import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.data.entity.Conversation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ConversationRepository(
    private val db: AppDatabase,
    private val io: CoroutineDispatcher = Dispatchers.IO
) {
    fun getAllConversations(): Flow<List<Conversation>> = db.conversationDao().observeAll()

    fun getConversation(threadId: Long): Flow<Conversation?> =
        db.conversationDao().observeByThreadId(threadId)

    suspend fun updateConversation(conversation: Conversation) = withContext(io) {
        db.conversationDao().update(conversation)
    }

    suspend fun deleteConversation(threadId: Long) = withContext(io) {
        db.messageDao().deleteByThreadId(threadId)
        db.conversationDao().deleteThread(threadId)
    }

    suspend fun archiveConversation(threadId: Long, archived: Boolean) = withContext(io) {
        db.conversationDao().setArchived(threadId, archived)
    }

    suspend fun pinConversation(threadId: Long, pinned: Boolean) = withContext(io) {
        db.conversationDao().setPinned(threadId, pinned)
    }
}


