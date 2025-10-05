package com.example.mysmsapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.telephony.SmsMessage
import android.util.Log
import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.data.entity.Conversation
import com.example.mysmsapp.data.entity.Message
import com.example.mysmsapp.data.util.ThreadIdUtil
import com.example.mysmsapp.notifications.NotificationHelper
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        when (action) {
            Telephony.Sms.Intents.SMS_DELIVER_ACTION -> handleSmsDeliver(context, intent)
            Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION -> handleWapPushDeliver()
            else -> Log.w(TAG, "Unhandled action: $action")
        }
    }

    private fun handleSmsDeliver(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        val pending = goAsync()
        EXECUTOR.execute {
            try {
                val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
                if (messages != null && messages.isNotEmpty()) {
                    val sender = messages[0].displayOriginatingAddress ?: ""
                    val fullBody = buildString {
                        for (msg in messages) append(msg.displayMessageBody)
                    }
                    val timestamp = messages[0].timestampMillis
                    persistIncoming(appCtx, sender, fullBody, timestamp)
                } else {
                    val pdus = intent.extras?.get("pdus") as? Array<*>
                    val format = intent.extras?.getString("format")
                    if (pdus != null && pdus.isNotEmpty()) {
                        val parts = pdus.mapNotNull {
                            val pdu = it as? ByteArray ?: return@mapNotNull null
                            SmsMessage.createFromPdu(pdu, format)
                        }
                        if (parts.isNotEmpty()) {
                            val sender = parts[0].displayOriginatingAddress ?: ""
                            val fullBody = parts.joinToString(separator = "") { it.messageBody }
                            val timestamp = parts[0].timestampMillis
                            persistIncoming(appCtx, sender, fullBody, timestamp)
                        }
                    }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to persist incoming SMS", t)
            } finally {
                pending.finish()
            }
        }
    }

    private fun handleWapPushDeliver() {
        // For MMS WAP push; full handling requires parsing PDU and downloading content
        Log.i(TAG, "WAP_PUSH_DELIVER received (MMS). Implement MMS handling.")
    }

    companion object {
        private const val TAG = "SmsReceiver"
        private val EXECUTOR = Executors.newSingleThreadExecutor()
    }

    private fun persistIncoming(context: Context, senderRaw: String, body: String, timestamp: Long) {
        val sender = ThreadIdUtil.normalizePhoneNumber(senderRaw)
        val recipientsKey = ThreadIdUtil.recipientsKey(listOf(sender))
        val threadId = ThreadIdUtil.generateThreadId(recipientsKey)

        val db = AppDatabase.getInstance(context)
        val message = Message(
            threadId = threadId,
            address = sender,
            body = body,
            date = timestamp,
            dateSent = timestamp,
            type = 1,
            read = false,
            status = 0,
            subscriptionId = -1,
            isGroup = false,
            protocol = 0
        )
        var messageId: Long = -1L
        runBlocking {
            messageId = db.messageDao().insert(message)
            val existing = db.conversationDao().getByThreadId(threadId)
            if (existing == null) {
                val convo = Conversation(
                    threadId = threadId,
                    snippet = body.take(200),
                    date = timestamp,
                    messageCount = 1,
                    recipients = recipientsKey,
                    read = false,
                    archived = false,
                    pinned = false,
                    muted = false
                )
                db.conversationDao().insert(convo)
            } else {
                val updated = existing.copy(
                    snippet = body.take(200),
                    date = timestamp,
                    messageCount = existing.messageCount + 1,
                    read = false
                )
                db.conversationDao().update(updated)
            }
        }
        Log.i(TAG, "Persisted incoming SMS id=$messageId threadId=$threadId from=$sender")
        
        // Show enhanced notification with conversation and message data
        runBlocking {
            val conversation = db.conversationDao().getByThreadIdOnce(threadId)
            val message = db.messageDao().getById(messageId)
            if (conversation != null && message != null) {
                NotificationHelper.showIncomingMessage(context, conversation, message)
            }
        }
    }
}


