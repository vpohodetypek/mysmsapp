package com.example.mysmsapp.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class Conversation(
    @PrimaryKey
    @ColumnInfo(name = "thread_id")
    val threadId: Long,

    @ColumnInfo(name = "snippet")
    val snippet: String,

    @ColumnInfo(name = "date")
    val date: Long,

    @ColumnInfo(name = "message_count")
    val messageCount: Int,

    // comma-separated phone numbers
    @ColumnInfo(name = "recipients")
    val recipients: String,

    @ColumnInfo(name = "read")
    val read: Boolean,

    @ColumnInfo(name = "archived")
    val archived: Boolean,

    @ColumnInfo(name = "pinned")
    val pinned: Boolean,

    @ColumnInfo(name = "muted")
    val muted: Boolean
)


