package com.example.mysmsapp.data.provider

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony
import com.example.mysmsapp.data.entity.Message
import com.example.mysmsapp.data.util.ThreadIdUtil

class SmsContentProviderReader(private val contentResolver: ContentResolver) {
    private val smsUri: Uri = Telephony.Sms.CONTENT_URI

    fun readAllSms(): List<Message> {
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
        return queryAndMap(smsUri, projection, null, null, Telephony.Sms.DEFAULT_SORT_ORDER)
    }

    fun readSmsForThread(threadId: Long): List<Message> {
        val selection = "${Telephony.Sms.THREAD_ID} = ?"
        val selectionArgs = arrayOf(threadId.toString())
        return queryAndMap(smsUri, DEFAULT_PROJECTION, selection, selectionArgs, Telephony.Sms.DEFAULT_SORT_ORDER)
    }

    fun readSmsSince(timestamp: Long): List<Message> {
        val selection = "${Telephony.Sms.DATE} > ?"
        val selectionArgs = arrayOf(timestamp.toString())
        return queryAndMap(smsUri, DEFAULT_PROJECTION, selection, selectionArgs, Telephony.Sms.DEFAULT_SORT_ORDER)
    }

    private fun queryAndMap(
        uri: Uri,
        projection: Array<String>,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?
    ): List<Message> {
        val result = ArrayList<Message>()
        var cursor: Cursor? = null
        try {
            cursor = contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)
            if (cursor != null) {
                val idxThread = cursor.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID)
                val idxAddress = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val idxBody = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val idxDate = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                val idxDateSent = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE_SENT)
                val idxType = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                val idxRead = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)
                val idxStatus = cursor.getColumnIndexOrThrow(Telephony.Sms.STATUS)
                val idxSub = cursor.getColumnIndexOrThrow(Telephony.Sms.SUBSCRIPTION_ID)
                while (cursor.moveToNext()) {
                    val addressRaw = cursor.getString(idxAddress) ?: ""
                    val address = ThreadIdUtil.normalizePhoneNumber(addressRaw)
                    val body = cursor.getString(idxBody) ?: ""
                    val date = cursor.getLong(idxDate)
                    val dateSent = cursor.getLong(idxDateSent)
                    val type = cursor.getInt(idxType)
                    val read = cursor.getInt(idxRead) == 1
                    val status = cursor.getInt(idxStatus)
                    val subId = cursor.getInt(idxSub)
                    val threadId = cursor.getLong(idxThread)
                    result.add(
                        Message(
                            id = 0L,
                            threadId = threadId,
                            address = address,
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
                    )
                }
            }
        } finally {
            cursor?.close()
        }
        return result
    }

    companion object {
        private val DEFAULT_PROJECTION = arrayOf(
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
    }
}


