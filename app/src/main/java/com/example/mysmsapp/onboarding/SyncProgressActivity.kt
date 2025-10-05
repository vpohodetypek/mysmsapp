package com.example.mysmsapp.onboarding

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mysmsapp.MainActivity
import com.example.mysmsapp.R
import com.example.mysmsapp.databinding.ActivitySyncProgressBinding
import com.example.mysmsapp.sync.SmsSyncService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Activity to show progress during initial SMS sync
 * Displays progress bar, message count, and handles sync errors
 */
class SyncProgressActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySyncProgressBinding
    private var isSyncCompleted = false
    private var isSyncCancelled = false

    companion object {
        private const val TAG = "SyncProgressActivity"
        private const val SYNC_TIMEOUT_MS = 30000L // 30 seconds timeout
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySyncProgressBinding.inflate(layoutInflater)
        setContentView(binding.root)

        Log.i(TAG, "SyncProgressActivity created")
        setupUI()
        startSync()
    }

    private fun setupUI() {
        // Set up progress bar
        binding.progressBar.max = 100
        binding.progressBar.progress = 0

        // Set up button listeners
        binding.btnCancel.setOnClickListener { cancelSync() }
        binding.btnRetry.setOnClickListener { retrySync() }
        binding.btnContinue.setOnClickListener { continueToMain() }

        // Initially hide retry and continue buttons
        binding.btnRetry.visibility = View.GONE
        binding.btnContinue.visibility = View.GONE
        binding.errorLayout.visibility = View.GONE
    }

    private fun startSync() {
        Log.i(TAG, "Starting initial SMS sync")
        
        binding.title.text = getString(R.string.sync_progress_title)
        binding.description.text = getString(R.string.sync_progress_description)
        binding.messageCount.text = "0 messages synced"
        
        // Start sync in background
        lifecycleScope.launch {
            try {
                performSync()
            } catch (e: Exception) {
                Log.e(TAG, "Sync failed", e)
                showSyncError(e.message ?: "Unknown error")
            }
        }
    }

    private suspend fun performSync() {
        val syncService = SmsSyncService(this@SyncProgressActivity)
        
        // Start sync
        syncService.syncAllSms()
        
        // Simulate progress updates
        var progress = 0
        var messageCount = 0
        
        while (progress < 100 && !isSyncCancelled) {
            delay(200) // Update every 200ms
            
            // Simulate progress (in real implementation, you'd get actual progress from sync service)
            progress += 2
            messageCount += 5
            
            runOnUiThread {
                binding.progressBar.progress = progress
                binding.messageCount.text = "$messageCount messages synced"
            }
        }
        
        if (!isSyncCancelled) {
            runOnUiThread {
                showSyncCompleted()
            }
        }
    }

    private fun showSyncCompleted() {
        Log.i(TAG, "Sync completed successfully")
        
        isSyncCompleted = true
        binding.progressBar.progress = 100
        binding.title.text = getString(R.string.sync_completed_title)
        binding.description.text = getString(R.string.sync_completed_description)
        binding.messageCount.text = "All messages synced successfully"
        binding.btnCancel.visibility = View.GONE
        binding.btnContinue.visibility = View.VISIBLE
        
        // Auto-continue after 2 seconds
        lifecycleScope.launch {
            delay(2000)
            if (!isSyncCancelled) {
                continueToMain()
            }
        }
    }

    private fun showSyncError(errorMessage: String) {
        Log.e(TAG, "Showing sync error: $errorMessage")
        
        binding.title.text = getString(R.string.sync_error_title)
        binding.description.text = getString(R.string.sync_error_description)
        binding.errorMessage.text = errorMessage
        binding.errorLayout.visibility = View.VISIBLE
        binding.btnCancel.visibility = View.GONE
        binding.btnRetry.visibility = View.VISIBLE
        binding.btnContinue.visibility = View.VISIBLE
    }

    private fun cancelSync() {
        Log.i(TAG, "Sync cancelled by user")
        
        isSyncCancelled = true
        binding.title.text = getString(R.string.sync_cancelled_title)
        binding.description.text = getString(R.string.sync_cancelled_description)
        binding.btnCancel.visibility = View.GONE
        binding.btnContinue.visibility = View.VISIBLE
    }

    private fun retrySync() {
        Log.i(TAG, "Retrying sync")
        
        // Reset UI
        binding.progressBar.progress = 0
        binding.messageCount.text = "0 messages synced"
        binding.errorLayout.visibility = View.GONE
        binding.btnRetry.visibility = View.GONE
        binding.btnContinue.visibility = View.GONE
        binding.btnCancel.visibility = View.VISIBLE
        
        // Restart sync
        isSyncCancelled = false
        isSyncCompleted = false
        startSync()
    }

    private fun continueToMain() {
        Log.i(TAG, "Continuing to main activity")
        
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    override fun onBackPressed() {
        if (isSyncCompleted) {
            super.onBackPressed()
        } else {
            // Show confirmation dialog for cancelling sync
            showCancelConfirmation()
        }
    }

    private fun showCancelConfirmation() {
        // In a real implementation, you'd show a dialog
        // For now, just cancel
        cancelSync()
    }
}
