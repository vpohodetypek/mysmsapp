package com.example.mysmsapp.sms

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony
import android.util.Log
import com.example.mysmsapp.data.entity.Message

/**
 * Utility class for reading SMS data from Android's ContentProvider.
 * Handles cursor management and data conversion to our Message entities.
 */
class SmsContentProviderReader(
    private val context: Context
) {
    companion object {
        const val TAG = "SmsContentProviderReader"
        
        // SMS ContentProvider URIs
        private val SMS_URI = Telephony.Sms.CONTENT_URI
        private val SMS_PROJECTION = arrayOf(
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

    /**
     * Reads all SMS messages from the system ContentProvider.
     */
    fun readAllSms(): List<Message> {
        val messages = mutableListOf<Message>()
        var cursor: Cursor? = null
        
        try {
            cursor = context.contentResolver.query(
                SMS_URI,
                SMS_PROJECTION,
                null,
                null,
                "${Telephony.Sms.DATE} ASC"
            )

            cursor?.let {
                val idIndex = it.getColumnIndex(Telephony.Sms._ID)
                val threadIdIndex = it.getColumnIndex(Telephony.Sms.THREAD_ID)
                val addressIndex = it.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIndex = it.getColumnIndex(Telephony.Sms.BODY)
                val dateIndex = it.getColumnIndex(Telephony.Sms.DATE)
                val dateSentIndex = it.getColumnIndex(Telephony.Sms.DATE_SENT)
                val typeIndex = it.getColumnIndex(Telephony.Sms.TYPE)
                val readIndex = it.getColumnIndex(Telephony.Sms.READ)
                val statusIndex = it.getColumnIndex(Telephony.Sms.STATUS)
                val subscriptionIdIndex = it.getColumnIndex(Telephony.Sms.SUBSCRIPTION_ID)

                while (it.moveToNext()) {
                    try {
                        val message = Message(
                            id = it.getLong(idIndex),
                            threadId = it.getLong(threadIdIndex),
                            address = it.getString(addressIndex) ?: "",
                            body = it.getString(bodyIndex) ?: "",
                            date = it.getLong(dateIndex),
                            dateSent = it.getLong(dateSentIndex),
                            type = it.getInt(typeIndex),
                            read = it.getInt(readIndex) == 1,
                            status = it.getInt(statusIndex),
                            subscriptionId = it.getInt(subscriptionIdIndex),
                            isGroup = false,
                            protocol = 0
                        )
                        messages.add(message)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing SMS message", e)
                    }
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied to read SMS", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error reading SMS messages", e)
        } finally {
            cursor?.close()
        }
        
        Log.d(TAG, "Read ${messages.size} SMS messages from ContentProvider")
        return messages
    }

    /**
     * Reads SMS messages newer than the given timestamp.
     */
    fun readSmsSince(timestamp: Long): List<Message> {
        val messages = mutableListOf<Message>()
        var cursor: Cursor? = null
        
        try {
            cursor = context.contentResolver.query(
                SMS_URI,
                SMS_PROJECTION,
                "${Telephony.Sms.DATE} > ?",
                arrayOf(timestamp.toString()),
                "${Telephony.Sms.DATE} ASC"
            )

            cursor?.let {
                val idIndex = it.getColumnIndex(Telephony.Sms._ID)
                val threadIdIndex = it.getColumnIndex(Telephony.Sms.THREAD_ID)
                val addressIndex = it.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIndex = it.getColumnIndex(Telephony.Sms.BODY)
                val dateIndex = it.getColumnIndex(Telephony.Sms.DATE)
                val dateSentIndex = it.getColumnIndex(Telephony.Sms.DATE_SENT)
                val typeIndex = it.getColumnIndex(Telephony.Sms.TYPE)
                val readIndex = it.getColumnIndex(Telephony.Sms.READ)
                val statusIndex = it.getColumnIndex(Telephony.Sms.STATUS)
                val subscriptionIdIndex = it.getColumnIndex(Telephony.Sms.SUBSCRIPTION_ID)

                while (it.moveToNext()) {
                    try {
                        val message = Message(
                            id = it.getLong(idIndex),
                            threadId = it.getLong(threadIdIndex),
                            address = it.getString(addressIndex) ?: "",
                            body = it.getString(bodyIndex) ?: "",
                            date = it.getLong(dateIndex),
                            dateSent = it.getLong(dateSentIndex),
                            type = it.getInt(typeIndex),
                            read = it.getInt(readIndex) == 1,
                            status = it.getInt(statusIndex),
                            subscriptionId = it.getInt(subscriptionIdIndex),
                            isGroup = false,
                            protocol = 0
                        )
                        messages.add(message)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing SMS message", e)
                    }
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied to read SMS", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error reading SMS messages", e)
        } finally {
            cursor?.close()
        }
        
        Log.d(TAG, "Read ${messages.size} new SMS messages since $timestamp")
        return messages
    }
}