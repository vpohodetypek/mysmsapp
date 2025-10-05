package com.example.mysmsapp.sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.data.entity.Conversation
import com.example.mysmsapp.data.entity.Message
import com.example.mysmsapp.notifications.NotificationHelper
import com.example.mysmsapp.sms.SmsContentProviderReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Worker for synchronizing SMS data from the system database to our local Room database.
 * Handles both periodic sync and one-time initial sync operations.
 */
class SmsSyncWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val TAG = "SmsSyncWorker"
        const val KEY_SYNC_TYPE = "sync_type"
        const val KEY_LAST_SYNC_TIME = "last_sync_time"
        const val KEY_FORCE_SYNC = "force_sync"
        
        const val SYNC_TYPE_PERIODIC = "periodic"
        const val SYNC_TYPE_INITIAL = "initial"
        const val SYNC_TYPE_MANUAL = "manual"
        
        // Maximum number of messages to process in a single sync operation
        const val MAX_MESSAGES_PER_SYNC = 100
    }

    private val database = AppDatabase.getInstance(applicationContext)
    private val smsContentProviderReader = SmsContentProviderReader(applicationContext)

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val syncType = inputData.getString(KEY_SYNC_TYPE) ?: SYNC_TYPE_PERIODIC
            val forceSync = inputData.getBoolean(KEY_FORCE_SYNC, false)
            val lastSyncTime = inputData.getLong(KEY_LAST_SYNC_TIME, 0L)
            
            Log.i(TAG, "Starting SMS sync: type=$syncType, force=$forceSync, lastSync=$lastSyncTime")

            when (syncType) {
                SYNC_TYPE_INITIAL -> performInitialSync()
                SYNC_TYPE_PERIODIC -> performPeriodicSync(lastSyncTime, forceSync)
                SYNC_TYPE_MANUAL -> performManualSync()
                else -> performPeriodicSync(lastSyncTime, forceSync)
            }

            // Update last sync time
            val currentTime = System.currentTimeMillis()
            val outputData = workDataOf(
                KEY_LAST_SYNC_TIME to currentTime,
                "sync_completed_at" to currentTime
            )

            Log.i(TAG, "SMS sync completed successfully")
            Result.success(outputData)

        } catch (e: Exception) {
            Log.e(TAG, "SMS sync failed", e)
            Result.failure(
                workDataOf(
                    "error_message" to e.message,
                    "error_type" to e.javaClass.simpleName
                )
            )
        }
    }

    /**
     * Perform initial sync - loads all existing SMS messages from the system database
     */
    private suspend fun performInitialSync() {
        Log.i(TAG, "Performing initial SMS sync")
        
        val allSms = smsContentProviderReader.readAllSms()
        Log.i(TAG, "Found ${allSms.size} SMS messages in system database")
        
        // Process messages in batches to avoid memory issues
        val batches = allSms.chunked(MAX_MESSAGES_PER_SYNC)
        var totalProcessed = 0
        
        for (batch in batches) {
            val processedCount = processMessageBatch(batch)
            totalProcessed += processedCount
            
            // Small delay between batches to avoid blocking the main thread
            kotlinx.coroutines.delay(100)
        }
        
        Log.i(TAG, "Initial sync completed: processed $totalProcessed messages")
    }

    /**
     * Perform periodic sync - only syncs new messages since last sync time
     */
    private suspend fun performPeriodicSync(lastSyncTime: Long, forceSync: Boolean) {
        Log.i(TAG, "Performing periodic SMS sync since $lastSyncTime")
        
        val newMessages = if (forceSync || lastSyncTime == 0L) {
            // If force sync or no previous sync, get all messages
            smsContentProviderReader.readAllSms()
        } else {
            // Only get messages newer than last sync time
            smsContentProviderReader.readSmsSince(lastSyncTime)
        }
        
        Log.i(TAG, "Found ${newMessages.size} new/updated SMS messages")
        
        if (newMessages.isNotEmpty()) {
            val processedCount = processMessageBatch(newMessages)
            Log.i(TAG, "Periodic sync completed: processed $processedCount messages")
        } else {
            Log.i(TAG, "No new messages to sync")
        }
    }

    /**
     * Perform manual sync - triggered by user action
     */
    private suspend fun performManualSync() {
        Log.i(TAG, "Performing manual SMS sync")
        
        val allSms = smsContentProviderReader.readAllSms()
        Log.i(TAG, "Found ${allSms.size} SMS messages for manual sync")
        
        val processedCount = processMessageBatch(allSms)
        Log.i(TAG, "Manual sync completed: processed $processedCount messages")
    }

    /**
     * Process a batch of messages and update the local database
     */
    private suspend fun processMessageBatch(messages: List<Message>): Int {
        var processedCount = 0
        var newMessageCount = 0
        
        for (message in messages) {
            try {
                val existingMessage = database.messageDao().getById(message.id)
                
                if (existingMessage == null) {
                    // New message - insert it
                    database.messageDao().insertMessage(message)
                    newMessageCount++
                    
                    // Update or create conversation
                    updateConversationForMessage(message)
                    
                    // Show notification for new incoming messages
                    if (message.type == Message.TYPE_RECEIVED) {
                        showNotificationForNewMessage(message)
                    }
                    
                    processedCount++
                } else if (existingMessage.date != message.date || 
                          existingMessage.status != message.status ||
                          existingMessage.read != message.read) {
                    // Message exists but has been updated - update it
                    database.messageDao().update(message)
                    
                    // Update conversation if needed
                    updateConversationForMessage(message)
                    
                    processedCount++
                }
                
            } catch (e: Exception) {
                Log.e(TAG, "Error processing message ${message.id}", e)
            }
        }
        
        Log.i(TAG, "Processed $processedCount messages ($newMessageCount new)")
        return processedCount
    }

    /**
     * Update or create conversation for a message
     */
    private suspend fun updateConversationForMessage(message: Message) {
        try {
            val existingConversation = database.conversationDao().getByThreadIdOnce(message.threadId)
            
            if (existingConversation == null) {
                // Create new conversation
                val conversation = Conversation(
                    threadId = message.threadId,
                    snippet = message.body.take(100), // First 100 characters
                    date = message.date,
                    messageCount = 1,
                    recipients = message.address,
                    read = message.read,
                    archived = false,
                    pinned = false,
                    muted = false
                )
                database.conversationDao().insertConversation(conversation)
            } else {
                // Update existing conversation
                val updatedConversation = existingConversation.copy(
                    snippet = message.body.take(100),
                    date = message.date,
                    messageCount = database.messageDao().getMessageCountForThread(message.threadId),
                    read = message.read
                )
                database.conversationDao().update(updatedConversation)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating conversation for message ${message.id}", e)
        }
    }

    /**
     * Show notification for new incoming message
     */
    private suspend fun showNotificationForNewMessage(message: Message) {
        try {
            val conversation = database.conversationDao().getByThreadIdOnce(message.threadId)
            if (conversation != null) {
                NotificationHelper.showIncomingMessage(applicationContext, conversation, message)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error showing notification for message ${message.id}", e)
        }
    }

    /**
     * Check if sync is needed based on various conditions
     */
    private fun isSyncNeeded(lastSyncTime: Long, forceSync: Boolean): Boolean {
        if (forceSync) return true
        
        val timeSinceLastSync = System.currentTimeMillis() - lastSyncTime
        val minSyncInterval = TimeUnit.MINUTES.toMillis(15) // Minimum 15 minutes between syncs
        
        return timeSinceLastSync > minSyncInterval
    }

    /**
     * Get sync statistics for monitoring
     */
    private suspend fun getSyncStats(): Map<String, Any> {
        return try {
            val totalMessages = database.messageDao().getAllMessagesCount()
            val totalConversations = database.conversationDao().getAllConversationsCount()
            val unreadMessages = database.messageDao().getUnreadMessagesCount()
            
            mapOf(
                "total_messages" to totalMessages,
                "total_conversations" to totalConversations,
                "unread_messages" to unreadMessages,
                "last_sync" to System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error getting sync stats", e)
            emptyMap()
        }
    }
}