package com.example.mysmsapp

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.mysmsapp.data.AppDatabase
import kotlinx.coroutines.runBlocking
import com.example.mysmsapp.sms.AppSmsManager
import com.example.mysmsapp.notifications.NotificationHelper

class SmsDeliveredReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val messageId = intent.getLongExtra(AppSmsManager.EXTRA_MESSAGE_ID, -1L)
        val threadId = intent.getLongExtra(AppSmsManager.EXTRA_THREAD_ID, -1L)
        val db = AppDatabase.getInstance(context)
        runBlocking {
            when (resultCode) {
                Activity.RESULT_OK -> {
                    Log.i(TAG, "SMS delivered id=$messageId")
                    db.messageDao().updateStatus(messageId, STATUS_DELIVERED)
                    val msg = db.messageDao().getById(messageId)
                    if (msg != null) {
                        val conversation = db.conversationDao().getByThreadIdOnce(msg.threadId)
                        if (conversation != null) {
                            NotificationHelper.showIncomingMessage(context, conversation, msg)
                        }
                    }
                }
                else -> {
                    Log.w(TAG, "SMS delivery not confirmed, code: $resultCode id=$messageId")
                    db.messageDao().updateStatus(messageId, resultCode)
                }
            }
        }
    }

    companion object {
        private const val TAG = "SmsDeliveredReceiver"
        private const val STATUS_DELIVERED = 0
    }
}


