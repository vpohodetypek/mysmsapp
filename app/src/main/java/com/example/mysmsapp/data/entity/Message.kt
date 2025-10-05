package com.example.mysmsapp.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["thread_id"]),
        Index(value = ["date"]),
        Index(value = ["address"])
    ]
)
data class Message(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "thread_id")
    val threadId: Long,

    @ColumnInfo(name = "address")
    val address: String,

    @ColumnInfo(name = "body")
    val body: String,

    @ColumnInfo(name = "date")
    val date: Long,

    @ColumnInfo(name = "date_sent")
    val dateSent: Long,

    // 1=received, 2=sent, 3=draft, 4=outbox, 5=failed, 6=queued
    @ColumnInfo(name = "type")
    val type: Int,

    @ColumnInfo(name = "read")
    val read: Boolean,

    // delivery status
    @ColumnInfo(name = "status")
    val status: Int,

    // dual SIM support
    @ColumnInfo(name = "subscription_id")
    val subscriptionId: Int,

    @ColumnInfo(name = "is_group")
    val isGroup: Boolean,

    // 0=SMS, 1=MMS
    @ColumnInfo(name = "protocol")
    val protocol: Int
) {
    companion object {
        const val TYPE_RECEIVED = 1
        const val TYPE_SENT = 2
        const val TYPE_DRAFT = 3
        const val TYPE_OUTBOX = 4
        const val TYPE_FAILED = 5
        const val TYPE_QUEUED = 6
        
        const val STATUS_NONE = -1
        const val STATUS_COMPLETE = 0
        const val STATUS_PENDING = 32
        const val STATUS_FAILED = 64
        const val STATUS_SENT = 128
    }
}


