package com.example.mysmsapp.data

import android.content.Context
import android.util.Log
import com.example.mysmsapp.data.entity.Conversation
import com.example.mysmsapp.data.entity.Message
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Simple data seeder to populate the database with sample data for testing
 */
class DataSeeder(private val context: Context) {
    
    companion object {
        const val TAG = "DataSeeder"
    }
    
    /**
     * Seed the database with sample conversations and messages
     */
    fun seedDatabase() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = AppDatabase.getInstance(context)
                
                // Check if data already exists
                val existingConversations = database.conversationDao().getAllOnce()
                if (existingConversations.isNotEmpty()) {
                    Log.d(TAG, "Database already has data, skipping seed")
                    return@launch
                }
                
                Log.d(TAG, "Seeding database with sample data...")
                
                // Create sample conversations
                val conversations = listOf(
                    Conversation(
                        threadId = 1,
                        snippet = "Hey, how are you doing?",
                        date = System.currentTimeMillis() - 1000 * 60 * 30, // 30 minutes ago
                        messageCount = 2,
                        recipients = "John Doe",
                        read = false,
                        archived = false,
                        pinned = false,
                        muted = false
                    ),
                    Conversation(
                        threadId = 2,
                        snippet = "Thanks for the meeting today!",
                        date = System.currentTimeMillis() - 1000 * 60 * 60 * 2, // 2 hours ago
                        messageCount = 1,
                        recipients = "Jane Smith",
                        read = true,
                        archived = false,
                        pinned = true,
                        muted = false
                    ),
                    Conversation(
                        threadId = 3,
                        snippet = "Can we reschedule?",
                        date = System.currentTimeMillis() - 1000 * 60 * 60 * 24, // 1 day ago
                        messageCount = 3,
                        recipients = "Mike Johnson",
                        read = false,
                        archived = false,
                        pinned = false,
                        muted = false
                    )
                )
                
                // Insert conversations
                conversations.forEach { conversation ->
                    database.conversationDao().insert(conversation)
                }
                
                // Create sample messages
                val messages = listOf(
                    // Thread 1 messages
                    Message(
                        threadId = 1,
                        address = "John Doe",
                        body = "Hey, how are you doing?",
                        date = System.currentTimeMillis() - 1000 * 60 * 30,
                        dateSent = System.currentTimeMillis() - 1000 * 60 * 30,
                        type = Message.TYPE_RECEIVED,
                        read = false,
                        status = Message.STATUS_NONE,
                        subscriptionId = 0,
                        isGroup = false,
                        protocol = 0
                    ),
                    Message(
                        threadId = 1,
                        address = "John Doe",
                        body = "I'm doing great, thanks for asking!",
                        date = System.currentTimeMillis() - 1000 * 60 * 25,
                        dateSent = System.currentTimeMillis() - 1000 * 60 * 25,
                        type = Message.TYPE_SENT,
                        read = true,
                        status = Message.STATUS_SENT,
                        subscriptionId = 0,
                        isGroup = false,
                        protocol = 0
                    ),
                    // Thread 2 messages
                    Message(
                        threadId = 2,
                        address = "Jane Smith",
                        body = "Thanks for the meeting today!",
                        date = System.currentTimeMillis() - 1000 * 60 * 60 * 2,
                        dateSent = System.currentTimeMillis() - 1000 * 60 * 60 * 2,
                        type = Message.TYPE_RECEIVED,
                        read = true,
                        status = Message.STATUS_NONE,
                        subscriptionId = 0,
                        isGroup = false,
                        protocol = 0
                    ),
                    // Thread 3 messages
                    Message(
                        threadId = 3,
                        address = "Mike Johnson",
                        body = "Can we reschedule our meeting?",
                        date = System.currentTimeMillis() - 1000 * 60 * 60 * 24,
                        dateSent = System.currentTimeMillis() - 1000 * 60 * 60 * 24,
                        type = Message.TYPE_RECEIVED,
                        read = false,
                        status = Message.STATUS_NONE,
                        subscriptionId = 0,
                        isGroup = false,
                        protocol = 0
                    ),
                    Message(
                        threadId = 3,
                        address = "Mike Johnson",
                        body = "Sure, what time works for you?",
                        date = System.currentTimeMillis() - 1000 * 60 * 60 * 23,
                        dateSent = System.currentTimeMillis() - 1000 * 60 * 60 * 23,
                        type = Message.TYPE_SENT,
                        read = true,
                        status = Message.STATUS_SENT,
                        subscriptionId = 0,
                        isGroup = false,
                        protocol = 0
                    ),
                    Message(
                        threadId = 3,
                        address = "Mike Johnson",
                        body = "How about tomorrow at 2 PM?",
                        date = System.currentTimeMillis() - 1000 * 60 * 60 * 22,
                        dateSent = System.currentTimeMillis() - 1000 * 60 * 60 * 22,
                        type = Message.TYPE_RECEIVED,
                        read = false,
                        status = Message.STATUS_NONE,
                        subscriptionId = 0,
                        isGroup = false,
                        protocol = 0
                    )
                )
                
                // Insert messages
                messages.forEach { message ->
                    database.messageDao().insert(message)
                }
                
                Log.d(TAG, "Database seeded successfully with ${conversations.size} conversations and ${messages.size} messages")
                
            } catch (e: Exception) {
                Log.e(TAG, "Error seeding database", e)
            }
        }
    }
}