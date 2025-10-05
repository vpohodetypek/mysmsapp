package com.example.mysmsapp.sync

import android.content.Context
import android.util.Log
import androidx.work.*
import java.util.concurrent.TimeUnit

/**
 * Manages scheduling of SMS synchronization work using WorkManager.
 * Handles periodic sync, one-time sync, and configuration changes.
 */
class SyncScheduler(private val context: Context) {

    companion object {
        const val TAG = "SyncScheduler"
        
        // Work names
        const val PERIODIC_SYNC_WORK_NAME = "periodic_sms_sync"
        const val INITIAL_SYNC_WORK_NAME = "initial_sms_sync"
        const val MANUAL_SYNC_WORK_NAME = "manual_sms_sync"
        
        // Sync intervals
        private const val PERIODIC_SYNC_INTERVAL_HOURS = 2L // Sync every 2 hours
        private const val FLEX_INTERVAL_MINUTES = 15L // Allow 15 minutes flexibility
        
        // Work timeouts
        private const val SYNC_TIMEOUT_MINUTES = 30L
    }

    private val workManager = WorkManager.getInstance(context)

    /**
     * Schedule periodic SMS synchronization
     */
    fun schedulePeriodicSync() {
        Log.i(TAG, "Scheduling periodic SMS sync")
        
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED) // SMS is local, no network needed
            .setRequiresBatteryNotLow(true) // Don't sync when battery is low
            .setRequiresStorageNotLow(true) // Don't sync when storage is low
            .setRequiresCharging(false) // Allow sync even when not charging
            .build()

        val periodicWorkRequest = PeriodicWorkRequestBuilder<SmsSyncWorker>(
            PERIODIC_SYNC_INTERVAL_HOURS, TimeUnit.HOURS,
            FLEX_INTERVAL_MINUTES, TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    SmsSyncWorker.KEY_SYNC_TYPE to SmsSyncWorker.SYNC_TYPE_PERIODIC,
                    SmsSyncWorker.KEY_FORCE_SYNC to false
                )
            )
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .addTag("sms_sync")
            .addTag("periodic")
            .build()

        // Cancel existing periodic work and schedule new one
        workManager.cancelUniqueWork(PERIODIC_SYNC_WORK_NAME)
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.REPLACE,
            periodicWorkRequest
        )

        Log.i(TAG, "Periodic sync scheduled: every $PERIODIC_SYNC_INTERVAL_HOURS hours")
    }

    /**
     * Schedule one-time initial sync
     */
    fun scheduleInitialSync() {
        Log.i(TAG, "Scheduling initial SMS sync")
        
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .setRequiresBatteryNotLow(false) // Allow initial sync even with low battery
            .setRequiresStorageNotLow(true)
            .setRequiresCharging(false)
            .build()

        val initialWorkRequest = OneTimeWorkRequestBuilder<SmsSyncWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    SmsSyncWorker.KEY_SYNC_TYPE to SmsSyncWorker.SYNC_TYPE_INITIAL,
                    SmsSyncWorker.KEY_FORCE_SYNC to true
                )
            )
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .addTag("sms_sync")
            .addTag("initial")
            .build()

        workManager.enqueueUniqueWork(
            INITIAL_SYNC_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            initialWorkRequest
        )

        Log.i(TAG, "Initial sync scheduled")
    }

    /**
     * Schedule manual sync (triggered by user action)
     */
    fun scheduleManualSync() {
        Log.i(TAG, "Scheduling manual SMS sync")
        
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .setRequiresBatteryNotLow(false) // Allow manual sync even with low battery
            .setRequiresStorageNotLow(true)
            .setRequiresCharging(false)
            .build()

        val manualWorkRequest = OneTimeWorkRequestBuilder<SmsSyncWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    SmsSyncWorker.KEY_SYNC_TYPE to SmsSyncWorker.SYNC_TYPE_MANUAL,
                    SmsSyncWorker.KEY_FORCE_SYNC to true
                )
            )
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .addTag("sms_sync")
            .addTag("manual")
            .build()

        workManager.enqueueUniqueWork(
            MANUAL_SYNC_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            manualWorkRequest
        )

        Log.i(TAG, "Manual sync scheduled")
    }

    /**
     * Schedule immediate sync for new SMS received
     */
    fun scheduleImmediateSync() {
        Log.i(TAG, "Scheduling immediate SMS sync")
        
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .setRequiresBatteryNotLow(false)
            .setRequiresStorageNotLow(true)
            .setRequiresCharging(false)
            .build()

        val immediateWorkRequest = OneTimeWorkRequestBuilder<SmsSyncWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    SmsSyncWorker.KEY_SYNC_TYPE to SmsSyncWorker.SYNC_TYPE_PERIODIC,
                    SmsSyncWorker.KEY_FORCE_SYNC to false
                )
            )
            .setBackoffCriteria(
                BackoffPolicy.LINEAR,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .addTag("sms_sync")
            .addTag("immediate")
            .build()

        workManager.enqueue(immediateWorkRequest)
        Log.i(TAG, "Immediate sync scheduled")
    }

    /**
     * Cancel all sync work
     */
    fun cancelAllSyncWork() {
        Log.i(TAG, "Cancelling all SMS sync work")
        
        workManager.cancelUniqueWork(PERIODIC_SYNC_WORK_NAME)
        workManager.cancelUniqueWork(INITIAL_SYNC_WORK_NAME)
        workManager.cancelUniqueWork(MANUAL_SYNC_WORK_NAME)
        workManager.cancelAllWorkByTag("sms_sync")
        
        Log.i(TAG, "All sync work cancelled")
    }

    /**
     * Cancel specific sync work
     */
    fun cancelSyncWork(workName: String) {
        Log.i(TAG, "Cancelling sync work: $workName")
        workManager.cancelUniqueWork(workName)
    }

    /**
     * Check if sync work is running
     */
    suspend fun isSyncWorkRunning(): Boolean {
        val workInfos = workManager.getWorkInfosByTag("sms_sync").get()
        return workInfos.any { it.state == WorkInfo.State.RUNNING }
    }

    /**
     * Get sync work status
     */
    suspend fun getSyncWorkStatus(): List<WorkInfo> {
        return workManager.getWorkInfosByTag("sms_sync").get()
    }

    /**
     * Schedule sync on app startup
     */
    fun scheduleStartupSync() {
        Log.i(TAG, "Scheduling startup sync")
        
        // First, schedule initial sync if needed
        scheduleInitialSync()
        
        // Then schedule periodic sync
        schedulePeriodicSync()
        
        Log.i(TAG, "Startup sync scheduled")
    }

    /**
     * Handle configuration changes (e.g., timezone changes, locale changes)
     */
    fun handleConfigurationChange() {
        Log.i(TAG, "Handling configuration change")
        
        // Cancel existing periodic work
        workManager.cancelUniqueWork(PERIODIC_SYNC_WORK_NAME)
        
        // Reschedule with new configuration
        schedulePeriodicSync()
        
        Log.i(TAG, "Configuration change handled")
    }

    /**
     * Schedule sync with custom parameters
     */
    fun scheduleCustomSync(
        syncType: String,
        forceSync: Boolean = false,
        delayMinutes: Long = 0
    ) {
        Log.i(TAG, "Scheduling custom sync: type=$syncType, force=$forceSync, delay=$delayMinutes")
        
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .setRequiresBatteryNotLow(!forceSync)
            .setRequiresStorageNotLow(true)
            .setRequiresCharging(false)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<SmsSyncWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    SmsSyncWorker.KEY_SYNC_TYPE to syncType,
                    SmsSyncWorker.KEY_FORCE_SYNC to forceSync
                )
            )
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .addTag("sms_sync")
            .addTag("custom")
            .build()

        workManager.enqueue(workRequest)
        Log.i(TAG, "Custom sync scheduled")
    }

    /**
     * Get work statistics
     */
    suspend fun getWorkStatistics(): Map<String, Any> {
        val workInfos = workManager.getWorkInfosByTag("sms_sync").get()
        
        val runningCount = workInfos.count { it.state == WorkInfo.State.RUNNING }
        val enqueuedCount = workInfos.count { it.state == WorkInfo.State.ENQUEUED }
        val succeededCount = workInfos.count { it.state == WorkInfo.State.SUCCEEDED }
        val failedCount = workInfos.count { it.state == WorkInfo.State.FAILED }
        
        return mapOf(
            "running" to runningCount,
            "enqueued" to enqueuedCount,
            "succeeded" to succeededCount,
            "failed" to failedCount,
            "total" to workInfos.size
        )
    }
}
