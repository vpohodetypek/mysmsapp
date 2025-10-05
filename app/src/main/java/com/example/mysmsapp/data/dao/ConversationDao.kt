package com.example.mysmsapp.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.mysmsapp.data.entity.Conversation
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(conversation: Conversation)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(conversations: List<Conversation>)

    @Update
    suspend fun update(conversation: Conversation)

    @Delete
    suspend fun delete(conversation: Conversation)

    @Query("DELETE FROM conversations WHERE thread_id = :threadId")
    suspend fun deleteByThreadId(threadId: Long)

    @Query("SELECT * FROM conversations WHERE thread_id = :threadId")
    suspend fun getByThreadIdOnce(threadId: Long): Conversation?

    @Query("SELECT * FROM conversations WHERE thread_id = :threadId")
    suspend fun getByThreadId(threadId: Long): Conversation?

    @Query("SELECT * FROM conversations WHERE thread_id = :threadId")
    fun observeByThreadId(threadId: Long): Flow<Conversation?>

    @Query("SELECT * FROM conversations ORDER BY pinned DESC, date DESC")
    fun observeAll(): Flow<List<Conversation>>

    @Query("UPDATE conversations SET read = :isRead WHERE thread_id = :threadId")
    suspend fun markRead(threadId: Long, isRead: Boolean)

    @Query("UPDATE conversations SET archived = :isArchived WHERE thread_id = :threadId")
    suspend fun setArchived(threadId: Long, isArchived: Boolean)

    @Query("UPDATE conversations SET pinned = :isPinned WHERE thread_id = :threadId")
    suspend fun setPinned(threadId: Long, isPinned: Boolean)

    @Query("UPDATE conversations SET muted = :isMuted WHERE thread_id = :threadId")
    suspend fun setMuted(threadId: Long, isMuted: Boolean)

    @Query("SELECT * FROM conversations WHERE recipients = :recipients LIMIT 1")
    suspend fun getByRecipients(recipients: String): Conversation?

    @Query("DELETE FROM conversations WHERE thread_id = :threadId")
    suspend fun deleteThread(threadId: Long)

    // Additional methods for sync worker
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: Conversation)

    @Query("SELECT COUNT(*) FROM conversations")
    suspend fun getAllConversationsCount(): Int
    
    @Query("SELECT * FROM conversations ORDER BY pinned DESC, date DESC")
    suspend fun getAllOnce(): List<Conversation>
}


