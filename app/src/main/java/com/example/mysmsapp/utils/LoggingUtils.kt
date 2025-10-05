package com.example.mysmsapp.utils

import android.util.Log
import java.text.SimpleDateFormat
import java.util.*

/**
 * Centralized logging utility for debugging
 * Provides structured logging with different levels and categories
 */
object LoggingUtils {

    private const val TAG_PREFIX = "MySMSapp"
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())

    /**
     * Log levels
     */
    enum class LogLevel(val value: Int) {
        VERBOSE(Log.VERBOSE),
        DEBUG(Log.DEBUG),
        INFO(Log.INFO),
        WARN(Log.WARN),
        ERROR(Log.ERROR)
    }

    /**
     * Log categories for better organization
     */
    enum class Category(val tag: String) {
        SMS("SMS"),
        MMS("MMS"),
        CONTACTS("Contacts"),
        DATABASE("Database"),
        NETWORK("Network"),
        PERMISSIONS("Permissions"),
        NOTIFICATIONS("Notifications"),
        SYNC("Sync"),
        UI("UI"),
        ERROR("Error"),
        GENERAL("General")
    }

    /**
     * Log a message with specified level and category
     */
    fun log(level: LogLevel, category: Category, message: String, throwable: Throwable? = null) {
        val tag = "$TAG_PREFIX.${category.tag}"
        val timestamp = dateFormat.format(Date())
        val logMessage = "[$timestamp] $message"
        
        when (level) {
            LogLevel.VERBOSE -> Log.v(tag, logMessage, throwable)
            LogLevel.DEBUG -> Log.d(tag, logMessage, throwable)
            LogLevel.INFO -> Log.i(tag, logMessage, throwable)
            LogLevel.WARN -> Log.w(tag, logMessage, throwable)
            LogLevel.ERROR -> Log.e(tag, logMessage, throwable)
        }
    }

    /**
     * Log verbose message
     */
    fun v(category: Category, message: String, throwable: Throwable? = null) {
        log(LogLevel.VERBOSE, category, message, throwable)
    }

    /**
     * Log debug message
     */
    fun d(category: Category, message: String, throwable: Throwable? = null) {
        log(LogLevel.DEBUG, category, message, throwable)
    }

    /**
     * Log info message
     */
    fun i(category: Category, message: String, throwable: Throwable? = null) {
        log(LogLevel.INFO, category, message, throwable)
    }

    /**
     * Log warning message
     */
    fun w(category: Category, message: String, throwable: Throwable? = null) {
        log(LogLevel.WARN, category, message, throwable)
    }

    /**
     * Log error message
     */
    fun e(category: Category, message: String, throwable: Throwable? = null) {
        log(LogLevel.ERROR, category, message, throwable)
    }

    /**
     * Log SMS-related messages
     */
    object Sms {
        fun v(message: String, throwable: Throwable? = null) {
            LoggingUtils.v(Category.SMS, message, throwable)
        }
        
        fun d(message: String, throwable: Throwable? = null) {
            LoggingUtils.d(Category.SMS, message, throwable)
        }
        
        fun i(message: String, throwable: Throwable? = null) {
            LoggingUtils.i(Category.SMS, message, throwable)
        }
        
        fun w(message: String, throwable: Throwable? = null) {
            LoggingUtils.w(Category.SMS, message, throwable)
        }
        
        fun e(message: String, throwable: Throwable? = null) {
            LoggingUtils.e(Category.SMS, message, throwable)
        }
    }

    /**
     * Log MMS-related messages
     */
    object Mms {
        fun v(message: String, throwable: Throwable? = null) {
            LoggingUtils.v(Category.MMS, message, throwable)
        }
        
        fun d(message: String, throwable: Throwable? = null) {
            LoggingUtils.d(Category.MMS, message, throwable)
        }
        
        fun i(message: String, throwable: Throwable? = null) {
            LoggingUtils.i(Category.MMS, message, throwable)
        }
        
        fun w(message: String, throwable: Throwable? = null) {
            LoggingUtils.w(Category.MMS, message, throwable)
        }
        
        fun e(message: String, throwable: Throwable? = null) {
            LoggingUtils.e(Category.MMS, message, throwable)
        }
    }

    /**
     * Log contact-related messages
     */
    object Contacts {
        fun v(message: String, throwable: Throwable? = null) {
            LoggingUtils.v(Category.CONTACTS, message, throwable)
        }
        
        fun d(message: String, throwable: Throwable? = null) {
            LoggingUtils.d(Category.CONTACTS, message, throwable)
        }
        
        fun i(message: String, throwable: Throwable? = null) {
            LoggingUtils.i(Category.CONTACTS, message, throwable)
        }
        
        fun w(message: String, throwable: Throwable? = null) {
            LoggingUtils.w(Category.CONTACTS, message, throwable)
        }
        
        fun e(message: String, throwable: Throwable? = null) {
            LoggingUtils.e(Category.CONTACTS, message, throwable)
        }
    }

    /**
     * Log database-related messages
     */
    object Database {
        fun v(message: String, throwable: Throwable? = null) {
            LoggingUtils.v(Category.DATABASE, message, throwable)
        }
        
        fun d(message: String, throwable: Throwable? = null) {
            LoggingUtils.d(Category.DATABASE, message, throwable)
        }
        
        fun i(message: String, throwable: Throwable? = null) {
            LoggingUtils.i(Category.DATABASE, message, throwable)
        }
        
        fun w(message: String, throwable: Throwable? = null) {
            LoggingUtils.w(Category.DATABASE, message, throwable)
        }
        
        fun e(message: String, throwable: Throwable? = null) {
            LoggingUtils.e(Category.DATABASE, message, throwable)
        }
    }

    /**
     * Log network-related messages
     */
    object Network {
        fun v(message: String, throwable: Throwable? = null) {
            LoggingUtils.v(Category.NETWORK, message, throwable)
        }
        
        fun d(message: String, throwable: Throwable? = null) {
            LoggingUtils.d(Category.NETWORK, message, throwable)
        }
        
        fun i(message: String, throwable: Throwable? = null) {
            LoggingUtils.i(Category.NETWORK, message, throwable)
        }
        
        fun w(message: String, throwable: Throwable? = null) {
            LoggingUtils.w(Category.NETWORK, message, throwable)
        }
        
        fun e(message: String, throwable: Throwable? = null) {
            LoggingUtils.e(Category.NETWORK, message, throwable)
        }
    }

    /**
     * Log permission-related messages
     */
    object Permissions {
        fun v(message: String, throwable: Throwable? = null) {
            LoggingUtils.v(Category.PERMISSIONS, message, throwable)
        }
        
        fun d(message: String, throwable: Throwable? = null) {
            LoggingUtils.d(Category.PERMISSIONS, message, throwable)
        }
        
        fun i(message: String, throwable: Throwable? = null) {
            LoggingUtils.i(Category.PERMISSIONS, message, throwable)
        }
        
        fun w(message: String, throwable: Throwable? = null) {
            LoggingUtils.w(Category.PERMISSIONS, message, throwable)
        }
        
        fun e(message: String, throwable: Throwable? = null) {
            LoggingUtils.e(Category.PERMISSIONS, message, throwable)
        }
    }

    /**
     * Log notification-related messages
     */
    object Notifications {
        fun v(message: String, throwable: Throwable? = null) {
            LoggingUtils.v(Category.NOTIFICATIONS, message, throwable)
        }
        
        fun d(message: String, throwable: Throwable? = null) {
            LoggingUtils.d(Category.NOTIFICATIONS, message, throwable)
        }
        
        fun i(message: String, throwable: Throwable? = null) {
            LoggingUtils.i(Category.NOTIFICATIONS, message, throwable)
        }
        
        fun w(message: String, throwable: Throwable? = null) {
            LoggingUtils.w(Category.NOTIFICATIONS, message, throwable)
        }
        
        fun e(message: String, throwable: Throwable? = null) {
            LoggingUtils.e(Category.NOTIFICATIONS, message, throwable)
        }
    }

    /**
     * Log sync-related messages
     */
    object Sync {
        fun v(message: String, throwable: Throwable? = null) {
            LoggingUtils.v(Category.SYNC, message, throwable)
        }
        
        fun d(message: String, throwable: Throwable? = null) {
            LoggingUtils.d(Category.SYNC, message, throwable)
        }
        
        fun i(message: String, throwable: Throwable? = null) {
            LoggingUtils.i(Category.SYNC, message, throwable)
        }
        
        fun w(message: String, throwable: Throwable? = null) {
            LoggingUtils.w(Category.SYNC, message, throwable)
        }
        
        fun e(message: String, throwable: Throwable? = null) {
            LoggingUtils.e(Category.SYNC, message, throwable)
        }
    }

    /**
     * Log UI-related messages
     */
    object UI {
        fun v(message: String, throwable: Throwable? = null) {
            LoggingUtils.v(Category.UI, message, throwable)
        }
        
        fun d(message: String, throwable: Throwable? = null) {
            LoggingUtils.d(Category.UI, message, throwable)
        }
        
        fun i(message: String, throwable: Throwable? = null) {
            LoggingUtils.i(Category.UI, message, throwable)
        }
        
        fun w(message: String, throwable: Throwable? = null) {
            LoggingUtils.w(Category.UI, message, throwable)
        }
        
        fun e(message: String, throwable: Throwable? = null) {
            LoggingUtils.e(Category.UI, message, throwable)
        }
    }

    /**
     * Log error-related messages
     */
    object Error {
        fun v(message: String, throwable: Throwable? = null) {
            LoggingUtils.v(Category.ERROR, message, throwable)
        }
        
        fun d(message: String, throwable: Throwable? = null) {
            LoggingUtils.d(Category.ERROR, message, throwable)
        }
        
        fun i(message: String, throwable: Throwable? = null) {
            LoggingUtils.i(Category.ERROR, message, throwable)
        }
        
        fun w(message: String, throwable: Throwable? = null) {
            LoggingUtils.w(Category.ERROR, message, throwable)
        }
        
        fun e(message: String, throwable: Throwable? = null) {
            LoggingUtils.e(Category.ERROR, message, throwable)
        }
    }

    /**
     * Log general messages
     */
    object General {
        fun v(message: String, throwable: Throwable? = null) {
            LoggingUtils.v(Category.GENERAL, message, throwable)
        }
        
        fun d(message: String, throwable: Throwable? = null) {
            LoggingUtils.d(Category.GENERAL, message, throwable)
        }
        
        fun i(message: String, throwable: Throwable? = null) {
            LoggingUtils.i(Category.GENERAL, message, throwable)
        }
        
        fun w(message: String, throwable: Throwable? = null) {
            LoggingUtils.w(Category.GENERAL, message, throwable)
        }
        
        fun e(message: String, throwable: Throwable? = null) {
            LoggingUtils.e(Category.GENERAL, message, throwable)
        }
    }
}
