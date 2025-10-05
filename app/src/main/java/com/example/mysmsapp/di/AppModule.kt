package com.example.mysmsapp.di

import android.content.Context
import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.data.repository.ContactRepository
import com.example.mysmsapp.data.repository.ConversationRepository
import com.example.mysmsapp.data.repository.MessageRepository
import com.example.mysmsapp.data.repository.SmsSyncRepository
import com.example.mysmsapp.sms.AppSmsManager
import com.example.mysmsapp.sync.SyncScheduler
import com.example.mysmsapp.utils.ContactHelper
import com.example.mysmsapp.utils.PhoneNumberUtils
import com.example.mysmsapp.utils.TextUtils

/**
 * Dependency injection module for providing singleton instances
 * This is a simple manual DI implementation without external frameworks
 */
object AppModule {

    private var database: AppDatabase? = null
    private var smsManager: AppSmsManager? = null
    private var syncScheduler: SyncScheduler? = null
    private var messageRepository: MessageRepository? = null
    private var conversationRepository: ConversationRepository? = null
    private var contactRepository: ContactRepository? = null
    private var smsSyncRepository: SmsSyncRepository? = null

    /**
     * Provide database instance (singleton)
     */
    fun provideDatabase(context: Context): AppDatabase {
        if (database == null) {
            database = AppDatabase.getInstance(context)
        }
        return database!!
    }

    /**
     * Provide SMS manager instance (singleton)
     */
    fun provideSmsManager(context: Context): AppSmsManager {
        if (smsManager == null) {
            smsManager = AppSmsManager(context)
        }
        return smsManager!!
    }

    /**
     * Provide sync scheduler instance (singleton)
     */
    fun provideSyncScheduler(context: Context): SyncScheduler {
        if (syncScheduler == null) {
            syncScheduler = SyncScheduler(context)
        }
        return syncScheduler!!
    }

    /**
     * Provide message repository instance (singleton)
     */
    fun provideMessageRepository(context: Context): MessageRepository {
        if (messageRepository == null) {
            val database = provideDatabase(context)
            messageRepository = MessageRepository(database)
        }
        return messageRepository!!
    }

    /**
     * Provide conversation repository instance (singleton)
     */
    fun provideConversationRepository(context: Context): ConversationRepository {
        if (conversationRepository == null) {
            val database = provideDatabase(context)
            conversationRepository = ConversationRepository(database)
        }
        return conversationRepository!!
    }

    /**
     * Provide contact repository instance (singleton)
     */
    fun provideContactRepository(context: Context): ContactRepository {
        if (contactRepository == null) {
            val database = provideDatabase(context)
            contactRepository = ContactRepository(database, context.contentResolver)
        }
        return contactRepository!!
    }

    /**
     * Provide SMS sync repository instance (singleton)
     */
    fun provideSmsSyncRepository(context: Context): SmsSyncRepository {
        if (smsSyncRepository == null) {
            val database = provideDatabase(context)
            smsSyncRepository = SmsSyncRepository(database, context.contentResolver)
        }
        return smsSyncRepository!!
    }

    /**
     * Provide utility classes (stateless, can be new instances)
     */
    fun providePhoneNumberUtils(): PhoneNumberUtils = PhoneNumberUtils
    fun provideTextUtils(): TextUtils = TextUtils
    fun provideContactHelper(): ContactHelper = ContactHelper

    /**
     * Clear all singleton instances (useful for testing)
     */
    fun clearInstances() {
        database = null
        smsManager = null
        syncScheduler = null
        messageRepository = null
        conversationRepository = null
        contactRepository = null
        smsSyncRepository = null
    }

    /**
     * Get instance count for monitoring
     */
    fun getInstanceCount(): Map<String, Boolean> {
        return mapOf(
            "database" to (database != null),
            "smsManager" to (smsManager != null),
            "syncScheduler" to (syncScheduler != null),
            "messageRepository" to (messageRepository != null),
            "conversationRepository" to (conversationRepository != null),
            "contactRepository" to (contactRepository != null),
            "smsSyncRepository" to (smsSyncRepository != null)
        )
    }
}
