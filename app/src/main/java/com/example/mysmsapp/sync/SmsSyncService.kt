package com.example.mysmsapp.sync

import android.content.Context
import android.util.Log
import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.data.entity.Conversation
import com.example.mysmsapp.data.entity.Message
import com.example.mysmsapp.sms.SmsContentProviderReader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Service for synchronizing SMS messages from the system ContentProvider to our local database.
 */
class SmsSyncService(private val context: Context) {
    
    companion object {
        const val TAG = "SmsSyncService"
    }
    
    private val database = AppDatabase.getInstance(context)
    private val smsReader = SmsContentProviderReader(context)
    
    /**
     * Sync all SMS messages from the system to our database.
     */
    fun syncAllSms() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "Starting SMS sync...")
                
                // Read all SMS from system
                val systemMessages = smsReader.readAllSms()
                Log.d(TAG, "Found ${systemMessages.size} SMS messages in system")
                
                if (systemMessages.isEmpty()) {
                    Log.d(TAG, "No SMS messages found in system - this might be due to permissions or no SMS on device")
                    return@launch
                }
                
                // Log first few messages for debugging
                systemMessages.take(3).forEach { message ->
                    Log.d(TAG, "Sample SMS: ${message.address} - ${message.body.take(50)}")
                }
                
                // Process messages and create conversations
                processMessages(systemMessages)
                
                Log.d(TAG, "SMS sync completed successfully")
                
            } catch (e: Exception) {
                Log.e(TAG, "Error during SMS sync", e)
            }
        }
    }
    
    /**
     * Process messages and create/update conversations.
     */
    private suspend fun processMessages(messages: List<Message>) {
        // Group messages by thread ID
        val messagesByThread = messages.groupBy { it.threadId }
        
        for ((threadId, threadMessages) in messagesByThread) {
            try {
                // Sort messages by date
                val sortedMessages = threadMessages.sortedBy { it.date }
                
                // Get the latest message for conversation snippet
                val latestMessage = sortedMessages.last()
                
                // Create or update conversation
                val conversation = Conversation(
                    threadId = threadId,
                    snippet = latestMessage.body.take(100), // First 100 characters
                    date = latestMessage.date,
                    messageCount = threadMessages.size,
                    recipients = getRecipientsForThread(threadMessages),
                    read = threadMessages.all { it.read },
                    archived = false,
                    pinned = false,
                    muted = false
                )
                
                // Insert or update conversation
                database.conversationDao().insert(conversation)
                
                // Insert messages
                for (message in threadMessages) {
                    database.messageDao().insert(message)
                }
                
                Log.d(TAG, "Processed thread $threadId with ${threadMessages.size} messages")
                
            } catch (e: Exception) {
                Log.e(TAG, "Error processing thread $threadId", e)
            }
        }
    }
    
    /**
     * Get recipients for a thread (unique addresses).
     */
    private fun getRecipientsForThread(messages: List<Message>): String {
        val addresses = messages.map { it.address }.distinct()
        return addresses.joinToString(", ")
    }
}
