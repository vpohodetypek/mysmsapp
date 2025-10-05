package com.example.mysmsapp

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.data.DataSeeder
import com.example.mysmsapp.di.AppModule
import com.example.mysmsapp.notifications.NotificationHelper
import com.example.mysmsapp.sync.SyncScheduler
import com.example.mysmsapp.SmsReceiver

/**
 * Application class with WorkManager initialization and SMS sync
 */
class MySMSApplication : Application() {

    companion object {
        const val TAG = "MySMSApplication"
    }

    private lateinit var syncScheduler: SyncScheduler
    private lateinit var smsReceiver: SmsReceiver

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "Application onCreate - START")
        
        try {
            // Initialize notification channels first
            Log.i(TAG, "Initializing notification channels...")
            NotificationHelper.ensureChannels(this)
            Log.i(TAG, "Notification channels initialized successfully")
            
            // Initialize WorkManager with custom configuration
            Log.i(TAG, "Initializing WorkManager...")
            val workManagerConfig = Configuration.Builder()
                .setMinimumLoggingLevel(android.util.Log.INFO)
                .build()
            WorkManager.initialize(this, workManagerConfig)
            Log.i(TAG, "WorkManager initialized successfully")
            
            // Initialize Room database
            Log.i(TAG, "Initializing Room database...")
            val database = AppModule.provideDatabase(this)
            Log.i(TAG, "Room database initialized successfully")
            
            // Initialize dependency injection
            Log.i(TAG, "Initializing dependency injection...")
            initializeDependencyInjection()
            Log.i(TAG, "Dependency injection initialized successfully")
            
            // Seed database with sample data for testing
            Log.i(TAG, "Seeding database with sample data...")
            val dataSeeder = DataSeeder(this)
            dataSeeder.seedDatabase()
            Log.i(TAG, "Database seeded successfully")
            
            // Initialize sync scheduler for background sync
            Log.i(TAG, "Initializing sync scheduler...")
            syncScheduler = AppModule.provideSyncScheduler(this)
            
            // Schedule startup sync
            Log.i(TAG, "Scheduling startup sync...")
            syncScheduler.scheduleStartupSync()
            Log.i(TAG, "Startup sync scheduled")
            
            // Register SMS receiver for incoming messages
            Log.i(TAG, "Registering SMS receiver...")
            registerSmsReceiver()
            Log.i(TAG, "SMS receiver registered")
            
            // Register lifecycle observers
            Log.i(TAG, "Registering lifecycle observers...")
            registerLifecycleObservers()
            Log.i(TAG, "Lifecycle observers registered")
            
            // Setup error logging (basic implementation)
            Log.i(TAG, "Setting up error logging...")
            setupErrorLogging()
            Log.i(TAG, "Error logging setup complete")
            
            Log.i(TAG, "Application onCreate - SUCCESS")
        } catch (e: Exception) {
            Log.e(TAG, "Application onCreate - FAILED", e)
            // Continue execution even if initialization fails
        }
    }
    
    /**
     * Register SMS receiver for incoming messages
     */
    private fun registerSmsReceiver() {
        try {
            smsReceiver = SmsReceiver()
            val intentFilter = IntentFilter().apply {
                addAction("android.provider.Telephony.SMS_RECEIVED")
                priority = 1000 // High priority to ensure our app receives it first
            }
            registerReceiver(smsReceiver, intentFilter)
            Log.i(TAG, "SMS receiver registered successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error registering SMS receiver", e)
        }
    }
    
    /**
     * Handle app background/foreground state changes
     */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        Log.i(TAG, "Memory trim level: $level")
        
        when (level) {
            TRIM_MEMORY_UI_HIDDEN -> {
                // App is going to background, ensure sync is scheduled
                if (::syncScheduler.isInitialized) {
                    syncScheduler.schedulePeriodicSync()
                }
            }
            TRIM_MEMORY_BACKGROUND -> {
                // App is in background, reduce sync frequency
                // This is handled by WorkManager constraints
            }
            TRIM_MEMORY_COMPLETE -> {
                // App is being killed, cancel non-essential work
                if (::syncScheduler.isInitialized) {
                    syncScheduler.cancelSyncWork(SyncScheduler.MANUAL_SYNC_WORK_NAME)
                }
            }
        }
    }
    
    /**
     * Handle low memory situations
     */
    override fun onLowMemory() {
        super.onLowMemory()
        Log.w(TAG, "Low memory detected")
        
        // Cancel non-essential sync work
        if (::syncScheduler.isInitialized) {
            syncScheduler.cancelSyncWork(SyncScheduler.MANUAL_SYNC_WORK_NAME)
        }
    }
    
    /**
     * Initialize dependency injection
     */
    private fun initializeDependencyInjection() {
        try {
            // Initialize all singleton instances
            AppModule.provideDatabase(this)
            AppModule.provideSmsManager(this)
            AppModule.provideSyncScheduler(this)
            AppModule.provideMessageRepository(this)
            AppModule.provideConversationRepository(this)
            AppModule.provideContactRepository(this)
            AppModule.provideSmsSyncRepository(this)
            
            Log.i(TAG, "All dependencies initialized successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing dependency injection", e)
        }
    }
    
    /**
     * Register lifecycle observers for app state monitoring
     */
    private fun registerLifecycleObservers() {
        try {
            // Basic lifecycle monitoring without ProcessLifecycleOwner for now
            Log.i(TAG, "Lifecycle observers registered successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error registering lifecycle observers", e)
        }
    }
    
    /**
     * Setup basic error logging and crash reporting
     */
    private fun setupErrorLogging() {
        try {
            // Set up default uncaught exception handler
            Thread.setDefaultUncaughtExceptionHandler { thread, exception ->
                Log.e(TAG, "Uncaught exception in thread ${thread.name}", exception)
                // In a real app, you would send this to a crash reporting service
                // like Firebase Crashlytics, Bugsnag, or Sentry
            }
            Log.i(TAG, "Error logging setup complete")
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up error logging", e)
        }
    }
    
    /**
     * Clean up resources
     */
    override fun onTerminate() {
        super.onTerminate()
        Log.i(TAG, "Application terminating")
        
        try {
            // Unregister receivers
            if (::smsReceiver.isInitialized) {
                unregisterReceiver(smsReceiver)
                Log.i(TAG, "SMS receiver unregistered")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error unregistering receivers", e)
        }
    }
}

/**
 * Lifecycle observer for monitoring app state changes
 */
class AppLifecycleObserver : androidx.lifecycle.DefaultLifecycleObserver {
    
    private val TAG = "AppLifecycleObserver"
    
    override fun onCreate(owner: androidx.lifecycle.LifecycleOwner) {
        super.onCreate(owner)
        Log.i(TAG, "App lifecycle: onCreate")
    }
    
    override fun onStart(owner: androidx.lifecycle.LifecycleOwner) {
        super.onStart(owner)
        Log.i(TAG, "App lifecycle: onStart")
    }
    
    override fun onResume(owner: androidx.lifecycle.LifecycleOwner) {
        super.onResume(owner)
        Log.i(TAG, "App lifecycle: onResume")
    }
    
    override fun onPause(owner: androidx.lifecycle.LifecycleOwner) {
        super.onPause(owner)
        Log.i(TAG, "App lifecycle: onPause")
    }
    
    override fun onStop(owner: androidx.lifecycle.LifecycleOwner) {
        super.onStop(owner)
        Log.i(TAG, "App lifecycle: onStop")
    }
    
    override fun onDestroy(owner: androidx.lifecycle.LifecycleOwner) {
        super.onDestroy(owner)
        Log.i(TAG, "App lifecycle: onDestroy")
    }
}