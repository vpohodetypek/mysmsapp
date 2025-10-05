package com.example.mysmsapp.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.core.app.RemoteInput
import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.data.entity.Message
import com.example.mysmsapp.data.util.ThreadIdUtil
import com.example.mysmsapp.sms.AppSmsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class NotificationReceiver : BroadcastReceiver() {
    
    companion object {
        private const val TAG = "NotificationReceiver"
        const val ACTION_MARK_READ = "action_mark_read"
        const val ACTION_QUICK_REPLY = "action_quick_reply"
        const val KEY_QUICK_REPLY = "key_quick_reply"
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_MARK_READ -> handleMarkAsRead(context, intent)
            ACTION_QUICK_REPLY -> handleQuickReply(context, intent)
            else -> Log.w(TAG, "Unknown action: ${intent.action}")
        }
    }

    private fun handleMarkAsRead(context: Context, intent: Intent) {
        val threadId = intent.getLongExtra("threadId", -1L)
        if (threadId == -1L) {
            Log.e(TAG, "Invalid threadId for mark as read action")
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                
                // Mark conversation as read
                db.conversationDao().markRead(threadId, true)
                
                // Mark all messages in thread as read
                db.messageDao().markThreadRead(threadId, true)
                
                // Cancel notification for this thread
                NotificationHelper.cancelNotification(context, threadId)
                
                Log.d(TAG, "Marked thread $threadId as read")
            } catch (e: Exception) {
                Log.e(TAG, "Error marking thread as read", e)
            }
        }
    }

    private fun handleQuickReply(context: Context, intent: Intent) {
        val threadId = intent.getLongExtra("threadId", -1L)
        val address = intent.getStringExtra("address") ?: ""
        
        if (threadId == -1L || address.isEmpty()) {
            Log.e(TAG, "Invalid threadId or address for quick reply")
            return
        }

        // Get the reply text from RemoteInput
        val bundle: Bundle? = RemoteInput.getResultsFromIntent(intent)
        val replyText = bundle?.getCharSequence(KEY_QUICK_REPLY)?.toString() ?: ""
        
        if (replyText.isEmpty()) {
            Log.w(TAG, "Empty reply text")
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val smsManager = AppSmsManager(context)
                
                // Send the SMS
                smsManager.sendSmsMessage(address, replyText, null)
                
                // SMS sending is handled asynchronously, assume success for now
                // In a real app, you'd track the status via the sent/delivered receivers
                
                // Cancel notification for this thread
                NotificationHelper.cancelNotification(context, threadId)
                
                Log.d(TAG, "Quick reply sent successfully: $replyText")
            } catch (e: Exception) {
                Log.e(TAG, "Error handling quick reply", e)
                NotificationHelper.showErrorNotification(
                    context, 
                    "Error", 
                    "Failed to send reply: ${e.message}"
                )
            }
        }
    }
}
