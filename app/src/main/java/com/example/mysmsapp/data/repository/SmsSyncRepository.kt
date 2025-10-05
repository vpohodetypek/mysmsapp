package com.example.mysmsapp.data.repository

import android.content.ContentResolver
import android.net.Uri
import android.provider.Telephony
import android.util.Log
import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.data.entity.Conversation
import com.example.mysmsapp.data.entity.Message
import com.example.mysmsapp.data.util.ThreadIdUtil
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmsSyncRepository(
    private val db: AppDatabase,
    private val contentResolver: ContentResolver,
    private val io: CoroutineDispatcher = Dispatchers.IO
) {
    suspend fun syncSmsFromDevice() = withContext(io) {
        try {
            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.THREAD_ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.DATE_SENT,
                Telephony.Sms.TYPE,
                Telephony.Sms.READ,
                Telephony.Sms.STATUS,
                Telephony.Sms.SUBSCRIPTION_ID
            )
            val cursor = contentResolver.query(Telephony.Sms.CONTENT_URI, projection, null, null, null)
            cursor?.use { c ->
                val idxAddress = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val idxBody = c.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val idxDate = c.getColumnIndexOrThrow(Telephony.Sms.DATE)
                val idxDateSent = c.getColumnIndexOrThrow(Telephony.Sms.DATE_SENT)
                val idxType = c.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                val idxRead = c.getColumnIndexOrThrow(Telephony.Sms.READ)
                val idxStatus = c.getColumnIndexOrThrow(Telephony.Sms.STATUS)
                val idxSub = c.getColumnIndexOrThrow(Telephony.Sms.SUBSCRIPTION_ID)
                while (c.moveToNext()) {
                    val address = c.getString(idxAddress) ?: ""
                    val body = c.getString(idxBody) ?: ""
                    val date = c.getLong(idxDate)
                    val dateSent = c.getLong(idxDateSent)
                    val type = c.getInt(idxType)
                    val read = c.getInt(idxRead) == 1
                    val status = c.getInt(idxStatus)
                    val subId = c.getInt(idxSub)

                    val normalized = ThreadIdUtil.normalizePhoneNumber(address)
                    val recipientsKey = ThreadIdUtil.recipientsKey(listOf(normalized))
                    val threadId = ThreadIdUtil.generateThreadId(recipientsKey)

                    val message = Message(
                        threadId = threadId,
                        address = normalized,
                        body = body,
                        date = date,
                        dateSent = if (dateSent == 0L) date else dateSent,
                        type = type,
                        read = read,
                        status = status,
                        subscriptionId = subId,
                        isGroup = false,
                        protocol = 0
                    )
                    val existingId = db.messageDao().findIdByUnique(threadId, normalized, date, body)
                    if (existingId == null) {
                        db.messageDao().insert(message)
                        upsertConversation(threadId, recipientsKey, body, date)
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "SMS sync failed", t)
        }
    }

    suspend fun syncMmsFromDevice() = withContext(io) {
        // Placeholder for MMS sync: implementation depends on MMS PDU parsing
        Log.w(TAG, "MMS sync not implemented")
    }

    private suspend fun upsertConversation(threadId: Long, recipients: String, body: String, date: Long) {
        val existing = db.conversationDao().getByThreadId(threadId)
        if (existing == null) {
            db.conversationDao().insert(
                Conversation(
                    threadId = threadId,
                    snippet = body.take(200),
                    date = date,
                    messageCount = 1,
                    recipients = recipients,
                    read = true,
                    archived = false,
                    pinned = false,
                    muted = false
                )
            )
        } else {
            db.conversationDao().update(
                existing.copy(
                    snippet = body.take(200),
                    date = date,
                    messageCount = existing.messageCount + 1
                )
            )
        }
    }

    companion object { private const val TAG = "SmsSyncRepository" }
}


