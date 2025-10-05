package com.example.mysmsapp.data.provider

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.BaseColumns
import android.provider.Telephony
import android.util.Log
import com.example.mysmsapp.data.entity.Conversation

class ThreadContentProviderReader(private val contentResolver: ContentResolver) {
    private val threadsUri: Uri = Uri.parse("content://mms-sms/conversations")

    fun readAllThreads(): List<Conversation> {
        val result = ArrayList<Conversation>()
        var cursor: Cursor? = null
        try {
            val projection = arrayOf(
                "thread_id",
                "snippet",
                "date",
                "message_count",
                "recipient_ids"
            )
            cursor = contentResolver.query(threadsUri, projection, null, null, "date DESC")
            if (cursor != null) {
                val idxThread = cursor.getColumnIndexOrThrow("thread_id")
                val idxSnippet = cursor.getColumnIndexOrThrow("snippet")
                val idxDate = cursor.getColumnIndexOrThrow("date")
                val idxCount = cursor.getColumnIndexOrThrow("message_count")
                val idxRecipients = cursor.getColumnIndexOrThrow("recipient_ids")
                while (cursor.moveToNext()) {
                    val threadId = cursor.getLong(idxThread)
                    val snippet = cursor.getString(idxSnippet) ?: ""
                    val date = cursor.getLong(idxDate)
                    val count = cursor.getInt(idxCount)
                    val recipients = decodeRecipientIds(cursor.getString(idxRecipients))
                    result.add(
                        Conversation(
                            threadId = threadId,
                            snippet = snippet,
                            date = date,
                            messageCount = count,
                            recipients = recipients,
                            read = true,
                            archived = false,
                            pinned = false,
                            muted = false
                        )
                    )
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "readAllThreads failed", t)
        } finally {
            cursor?.close()
        }
        return result
    }

    private fun decodeRecipientIds(recipientIds: String?): String {
        // Many OEMs expose raw phone numbers in recipient_ids; some expose ids. Best effort passthrough.
        return recipientIds ?: ""
    }

    companion object { private const val TAG = "ThreadCpReader" }
}


