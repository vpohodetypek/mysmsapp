package com.example.mysmsapp

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.mysmsapp.data.AppDatabase
import kotlinx.coroutines.runBlocking
import com.example.mysmsapp.sms.AppSmsManager

class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val messageId = intent.getLongExtra(AppSmsManager.EXTRA_MESSAGE_ID, -1L)
        val threadId = intent.getLongExtra(AppSmsManager.EXTRA_THREAD_ID, -1L)
        val db = AppDatabase.getInstance(context)
        runBlocking {
            when (resultCode) {
                Activity.RESULT_OK -> {
                    Log.i(TAG, "SMS sent successfully id=$messageId")
                    db.messageDao().updateType(messageId, 2) // sent
                }
                else -> {
                    Log.w(TAG, "SMS send failed with code: $resultCode id=$messageId")
                    db.messageDao().updateType(messageId, 5) // failed
                    db.messageDao().updateStatus(messageId, resultCode)
                }
            }
        }
    }

    companion object {
        private const val TAG = "SmsSentReceiver"
    }
}


