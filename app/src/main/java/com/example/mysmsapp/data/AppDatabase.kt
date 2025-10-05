package com.example.mysmsapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.mysmsapp.data.dao.ContactDao
import com.example.mysmsapp.data.dao.ConversationDao
import com.example.mysmsapp.data.dao.MessageDao
import com.example.mysmsapp.data.entity.Contact
import com.example.mysmsapp.data.entity.Conversation
import com.example.mysmsapp.data.entity.Message

@Database(
    entities = [Message::class, Conversation::class, Contact::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(DatabaseConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun conversationDao(): ConversationDao
    abstract fun contactDao(): ContactDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mysmsapp.db"
                )
                    .addMigrations(*Migrations.ALL)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}


