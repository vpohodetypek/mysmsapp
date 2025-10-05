package com.example.mysmsapp.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.mysmsapp.data.entity.Message
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages ORDER BY date DESC")
    fun getAll(): Flow<List<Message>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: Message): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<Message>): List<Long>

    @Update
    suspend fun update(message: Message)

    @Delete
    suspend fun delete(message: Message)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM messages WHERE id = :id")
    suspend fun getById(id: Long): Message?

    @Query("SELECT * FROM messages WHERE thread_id = :threadId ORDER BY date ASC")
    fun getMessagesForThread(threadId: Long): Flow<List<Message>>

    @Query("SELECT * FROM messages WHERE address = :address ORDER BY date DESC LIMIT :limit")
    suspend fun getLatestForAddress(address: String, limit: Int): List<Message>

    @Query("UPDATE messages SET read = :isRead WHERE thread_id = :threadId")
    suspend fun markThreadRead(threadId: Long, isRead: Boolean)

    @Query("SELECT COUNT(*) FROM messages WHERE thread_id = :threadId")
    suspend fun countByThread(threadId: Long): Int

    @Query("DELETE FROM messages WHERE thread_id = :threadId")
    suspend fun deleteByThreadId(threadId: Long)

    @Query("SELECT * FROM messages WHERE thread_id = :threadId ORDER BY date DESC LIMIT 1")
    suspend fun getLatestInThread(threadId: Long): Message?

    @Query("UPDATE messages SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: Int)

    @Query("UPDATE messages SET type = :type WHERE id = :id")
    suspend fun updateType(id: Long, type: Int)

    @Query("SELECT id FROM messages WHERE thread_id = :threadId AND address = :address AND date = :date AND body = :body LIMIT 1")
    suspend fun findIdByUnique(threadId: Long, address: String, date: Long, body: String): Long?

    @Query("SELECT * FROM messages WHERE body LIKE '%' || :query || '%' OR address LIKE '%' || :query || '%' ORDER BY date DESC")
    fun search(query: String): Flow<List<Message>>

    @Query("SELECT * FROM messages WHERE thread_id = :threadId ORDER BY date DESC LIMIT :limit")
    suspend fun getLatestMessages(threadId: Long, limit: Int): List<Message>

    @Query("SELECT * FROM messages WHERE thread_id = :threadId AND date < :before ORDER BY date DESC LIMIT :limit")
    suspend fun getMessagesBefore(threadId: Long, before: Long, limit: Int): List<Message>

    @Query("DELETE FROM messages WHERE thread_id = :threadId AND type = 3")
    suspend fun deleteDrafts(threadId: Long)

    // Additional methods for sync worker
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: Message): Long

    @Query("SELECT COUNT(*) FROM messages")
    suspend fun getAllMessagesCount(): Int

    @Query("SELECT COUNT(*) FROM messages WHERE read = 0")
    suspend fun getUnreadMessagesCount(): Int

    @Query("SELECT COUNT(*) FROM messages WHERE thread_id = :threadId")
    suspend fun getMessageCountForThread(threadId: Long): Int
    
    @Query("SELECT * FROM messages WHERE thread_id = :threadId ORDER BY date ASC")
    suspend fun getMessagesByThread(threadId: Long): List<Message>
}


