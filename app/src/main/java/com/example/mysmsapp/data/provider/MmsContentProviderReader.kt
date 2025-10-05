package com.example.mysmsapp.data.provider

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.BaseColumns
import android.util.Log
import com.example.mysmsapp.data.entity.Message
import com.example.mysmsapp.data.util.ThreadIdUtil
import java.io.BufferedReader
import java.io.InputStreamReader

class MmsContentProviderReader(private val contentResolver: ContentResolver) {
    private val mmsUri: Uri = Uri.parse("content://mms/")
    private val partUri: Uri = Uri.parse("content://mms/part")
    private val addrUri: Uri = Uri.parse("content://mms/addr")

    fun readAllMms(): List<Message> {
        val result = ArrayList<Message>()
        var cursor: Cursor? = null
        try {
            val projection = arrayOf(
                BaseColumns._ID,
                "thread_id",
                "date",
                "m_type",
                "st",
                "sub_id"
            )
            cursor = contentResolver.query(mmsUri, projection, null, null, "date DESC")
            if (cursor != null) {
                val idxId = cursor.getColumnIndexOrThrow(BaseColumns._ID)
                val idxThread = cursor.getColumnIndexOrThrow("thread_id")
                val idxDate = cursor.getColumnIndexOrThrow("date")
                val idxType = cursor.getColumnIndexOrThrow("m_type")
                val idxStatus = cursor.getColumnIndexOrThrow("st")
                val idxSubId = cursor.getColumnIndexOrThrow("sub_id")
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idxId)
                    val threadId = cursor.getLong(idxThread)
                    val date = cursor.getLong(idxDate) * 1000L // MMS stores seconds
                    val mType = cursor.getInt(idxType) // 128=receive, 132=send
                    val status = cursor.getInt(idxStatus)
                    val subId = safeGetInt(cursor, idxSubId)

                    val recipients = getMmsAddresses(id)
                    val address = recipients.firstOrNull() ?: ""
                    val normalized = ThreadIdUtil.normalizePhoneNumber(address)

                    val body = readMmsTextPart(id)
                    val type = if (mType == 132) 2 else 1

                    result.add(
                        Message(
                            id = 0L,
                            threadId = threadId,
                            address = normalized,
                            body = body ?: "(MMS)",
                            date = date,
                            dateSent = date,
                            type = type,
                            read = true,
                            status = status,
                            subscriptionId = subId,
                            isGroup = recipients.size > 1,
                            protocol = 1
                        )
                    )
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "readAllMms failed", t)
        } finally {
            cursor?.close()
        }
        return result
    }

    private fun getMmsAddresses(mmsId: Long): List<String> {
        val result = ArrayList<String>()
        var cursor: Cursor? = null
        try {
            cursor = contentResolver.query(
                addrUri,
                arrayOf("address"),
                "msg_id=?",
                arrayOf(mmsId.toString()),
                null
            )
            if (cursor != null) {
                val idx = cursor.getColumnIndexOrThrow("address")
                while (cursor.moveToNext()) {
                    val addr = cursor.getString(idx)
                    if (!addr.isNullOrBlank() && addr != "insert-address-token") {
                        result.add(ThreadIdUtil.normalizePhoneNumber(addr))
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "getMmsAddresses failed", t)
        } finally {
            cursor?.close()
        }
        return result
    }

    private fun readMmsTextPart(mmsId: Long): String? {
        var cursor: Cursor? = null
        try {
            cursor = contentResolver.query(
                partUri,
                arrayOf(BaseColumns._ID, "ct", "text"),
                "mid=?",
                arrayOf(mmsId.toString()),
                null
            )
            if (cursor != null) {
                val idxId = cursor.getColumnIndexOrThrow(BaseColumns._ID)
                val idxCt = cursor.getColumnIndexOrThrow("ct")
                val idxText = cursor.getColumnIndexOrThrow("text")
                while (cursor.moveToNext()) {
                    val contentType = cursor.getString(idxCt)
                    if (contentType == "text/plain") {
                        val text = cursor.getString(idxText)
                        if (!text.isNullOrEmpty()) return text
                        val partId = cursor.getString(idxId)
                        val dataUri = Uri.withAppendedPath(partUri, partId)
                        contentResolver.openInputStream(dataUri)?.use { input ->
                            return BufferedReader(InputStreamReader(input)).readText()
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "readMmsTextPart failed", t)
        } finally {
            cursor?.close()
        }
        return null
    }

    private fun safeGetInt(cursor: Cursor, index: Int): Int {
        return try { cursor.getInt(index) } catch (_: Throwable) { -1 }
    }

    companion object { private const val TAG = "MmsCpReader" }
}


