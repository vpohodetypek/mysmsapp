package com.example.mysmsapp.notifications

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mysmsapp.R
import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.data.entity.Message
import com.example.mysmsapp.sms.AppSmsManager
import kotlinx.coroutines.launch

class QuickReplyActivity : AppCompatActivity() {
    
    companion object {
        const val EXTRA_THREAD_ID = "thread_id"
        const val EXTRA_ADDRESS = "address"
        const val EXTRA_SENDER_NAME = "sender_name"
        const val EXTRA_MESSAGE_PREVIEW = "message_preview"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Make the activity transparent and show over lock screen
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )

        val threadId = intent.getLongExtra(EXTRA_THREAD_ID, -1L)
        val address = intent.getStringExtra(EXTRA_ADDRESS) ?: ""
        val senderName = intent.getStringExtra(EXTRA_SENDER_NAME) ?: "Unknown"
        val messagePreview = intent.getStringExtra(EXTRA_MESSAGE_PREVIEW) ?: ""

        if (threadId == -1L || address.isEmpty()) {
            finish()
            return
        }

        setContentView(R.layout.activity_quick_reply)
        
        // For now, just send a simple reply and finish
        // In a real implementation, you'd show a dialog or input field
        val replyText = "Thanks for your message!"
        sendReply(threadId, address, replyText)
    }

    private fun sendReply(threadId: Long, address: String, replyText: String) {
        if (TextUtils.isEmpty(replyText.trim())) {
            Toast.makeText(this, "Message cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                val db = AppDatabase.getInstance(this@QuickReplyActivity)
                val smsManager = AppSmsManager(this@QuickReplyActivity)
                
                // Send the SMS
                smsManager.sendSmsMessage(address, replyText.trim(), null)
                
                // Cancel notification for this thread
                NotificationHelper.cancelNotification(this@QuickReplyActivity, threadId)
                
                Toast.makeText(this@QuickReplyActivity, "Reply sent", Toast.LENGTH_SHORT).show()
                setResult(Activity.RESULT_OK)
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@QuickReplyActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
