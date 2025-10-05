package com.example.mysmsapp.data.repository

import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.data.entity.Message
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class MessageRepository(
    private val db: AppDatabase,
    private val io: CoroutineDispatcher = Dispatchers.IO
) {
    fun getAllMessages(): Flow<List<Message>> = db.messageDao().getAll()

    fun getMessagesForThread(threadId: Long): Flow<List<Message>> =
        db.messageDao().getMessagesForThread(threadId)

    suspend fun insertMessage(message: Message) = withContext(io) {
        db.messageDao().insert(message)
    }

    suspend fun updateMessage(message: Message) = withContext(io) {
        db.messageDao().update(message)
    }

    suspend fun deleteMessage(messageId: Long) = withContext(io) {
        val existing = db.messageDao().getById(messageId) ?: return@withContext
        db.messageDao().delete(existing)
    }

    suspend fun markThreadAsRead(threadId: Long) = withContext(io) {
        db.messageDao().markThreadRead(threadId, true)
        db.conversationDao().markRead(threadId, true)
    }

    fun searchMessages(query: String): Flow<List<Message>> = db.messageDao().search(query)

    suspend fun loadLatest(threadId: Long, limit: Int): List<Message> = withContext(io) {
        db.messageDao().getLatestMessages(threadId, limit)
    }

    suspend fun loadBefore(threadId: Long, before: Long, limit: Int): List<Message> = withContext(io) {
        db.messageDao().getMessagesBefore(threadId, before, limit)
    }
}


