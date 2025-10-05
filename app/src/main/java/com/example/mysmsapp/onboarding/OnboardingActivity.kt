package com.example.mysmsapp.onboarding

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Telephony
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.mysmsapp.MainActivity
import com.example.mysmsapp.R
import com.example.mysmsapp.databinding.ActivityOnboardingBinding
import com.example.mysmsapp.utils.PermissionUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Onboarding activity for first-time app launch
 * Handles welcome screen, permissions, default SMS app setup, and initial sync
 */
class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private var currentStep = 0
    private val totalSteps = 5

    companion object {
        private const val TAG = "OnboardingActivity"
        private const val PERMISSION_REQUEST_CODE = 1001
        private const val DEFAULT_SMS_APP_REQUEST_CODE = 1002
    }

    // Permission launcher
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        handlePermissionResults(permissions)
    }

    // Default SMS app launcher
    private val defaultSmsAppLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        handleDefaultSmsAppResult(result.resultCode)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        Log.i(TAG, "OnboardingActivity created")
        setupUI()
        startOnboarding()
    }

    private fun setupUI() {
        // Set up progress indicator
        binding.progressBar.max = totalSteps
        binding.progressBar.progress = 0

        // Set up step indicator
        binding.stepIndicator.text = "Step 1 of $totalSteps"

        // Set up button listeners
        binding.btnNext.setOnClickListener { handleNextStep() }
        binding.btnSkip.setOnClickListener { skipOnboarding() }
        binding.btnRetry.setOnClickListener { retryCurrentStep() }
        binding.btnCancel.setOnClickListener { cancelOnboarding() }

        // Initially hide error and retry elements
        binding.errorLayout.visibility = View.GONE
        binding.btnRetry.visibility = View.GONE
    }

    private fun startOnboarding() {
        Log.i(TAG, "Starting onboarding flow")
        showWelcomeScreen()
    }

    private fun showWelcomeScreen() {
        currentStep = 1
        updateProgress()
        
        binding.title.text = getString(R.string.onboarding_welcome_title)
        binding.description.text = getString(R.string.onboarding_welcome_description)
        binding.btnNext.text = getString(R.string.onboarding_get_started)
        binding.btnSkip.visibility = View.VISIBLE
        
        Log.i(TAG, "Showing welcome screen")
    }

    private fun showPermissionsExplanation() {
        currentStep = 2
        updateProgress()
        
        binding.title.text = getString(R.string.onboarding_permissions_title)
        binding.description.text = getString(R.string.onboarding_permissions_description)
        binding.btnNext.text = getString(R.string.onboarding_grant_permissions)
        binding.btnSkip.visibility = View.GONE
        
        Log.i(TAG, "Showing permissions explanation")
    }

    private fun requestPermissions() {
        currentStep = 3
        updateProgress()
        
        binding.title.text = getString(R.string.onboarding_requesting_permissions)
        binding.description.text = getString(R.string.onboarding_permissions_please_grant)
        binding.btnNext.visibility = View.GONE
        binding.btnSkip.visibility = View.GONE
        
        // Request permissions
        val permissions = arrayOf(
            Manifest.permission.SEND_SMS,
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CONTACTS
        )
        
        permissionLauncher.launch(permissions)
        Log.i(TAG, "Requesting permissions")
    }

    private fun showDefaultSmsAppExplanation() {
        currentStep = 4
        updateProgress()
        
        binding.title.text = getString(R.string.onboarding_default_sms_title)
        binding.description.text = getString(R.string.onboarding_default_sms_description)
        binding.btnNext.text = getString(R.string.onboarding_set_default_sms)
        binding.btnNext.visibility = View.VISIBLE
        binding.btnSkip.visibility = View.GONE
        
        Log.i(TAG, "Showing default SMS app explanation")
    }

    private fun requestDefaultSmsApp() {
        currentStep = 5
        updateProgress()
        
        binding.title.text = getString(R.string.onboarding_setting_default_sms)
        binding.description.text = getString(R.string.onboarding_default_sms_please_set)
        binding.btnNext.visibility = View.GONE
        binding.btnSkip.visibility = View.GONE
        
        // Request to be default SMS app
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val roleManager = getSystemService(ROLE_SERVICE) as RoleManager
                if (roleManager.isRoleAvailable(RoleManager.ROLE_SMS)) {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
                    defaultSmsAppLauncher.launch(intent)
                } else {
                    // Fallback for older versions
                    showDefaultSmsAppManualInstructions()
                }
            } else {
                // For older versions, try to open settings
                try {
                    val intent = Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT)
                    intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, packageName)
                    startActivity(intent)
                    // Continue after a delay
                    lifecycleScope.launch {
                        delay(3000)
                        checkDefaultSmsAppStatus()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to open default SMS app settings", e)
                    showDefaultSmsAppManualInstructions()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting default SMS app", e)
            showDefaultSmsAppManualInstructions()
        }
        
        Log.i(TAG, "Requesting default SMS app")
    }
    
    private fun checkDefaultSmsAppStatus() {
        val isDefault = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT) {
            Telephony.Sms.getDefaultSmsPackage(this) == packageName
        } else {
            true // Assume true for older versions
        }
        
        if (isDefault) {
            Log.i(TAG, "App is now default SMS app")
            proceedToSync()
        } else {
            Log.w(TAG, "App is not default SMS app")
            showDefaultSmsAppError()
        }
    }

    private fun proceedToSync() {
        Log.i(TAG, "Proceeding to sync")
        
        // Mark onboarding as completed
        val sharedPreferences = getSharedPreferences("mysmsapp_prefs", MODE_PRIVATE)
        sharedPreferences.edit()
            .putBoolean("first_launch", false)
            .putBoolean("onboarding_completed", true)
            .apply()
        
        // Navigate to sync progress
        val intent = Intent(this, SyncProgressActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun handleNextStep() {
        when (currentStep) {
            1 -> showPermissionsExplanation()
            2 -> requestPermissions()
            3 -> showDefaultSmsAppExplanation()
            4 -> requestDefaultSmsApp()
            5 -> proceedToSync()
            else -> proceedToSync()
        }
    }

    private fun handlePermissionResults(permissions: Map<String, Boolean>) {
        val allGranted = permissions.values.all { it }
        
        if (allGranted) {
            Log.i(TAG, "All permissions granted")
            // Go to step 3: Default SMS app explanation
            showDefaultSmsAppExplanation()
        } else {
            Log.w(TAG, "Some permissions denied: $permissions")
            showPermissionError()
        }
    }

    private fun handleDefaultSmsAppResult(resultCode: Int) {
        if (resultCode == RESULT_OK) {
            Log.i(TAG, "Default SMS app set successfully")
            proceedToSync()
        } else {
            Log.w(TAG, "Default SMS app not set, showing manual instructions")
            showDefaultSmsAppManualInstructions()
        }
    }

    private fun showPermissionError() {
        binding.title.text = getString(R.string.onboarding_permissions_error_title)
        binding.description.text = getString(R.string.onboarding_permissions_error_description)
        binding.errorLayout.visibility = View.VISIBLE
        binding.btnRetry.visibility = View.VISIBLE
        binding.btnRetry.text = getString(R.string.onboarding_retry_permissions)
        
        Log.w(TAG, "Showing permission error")
    }

    private fun showDefaultSmsAppError() {
        binding.title.text = getString(R.string.onboarding_default_sms_error_title)
        binding.description.text = getString(R.string.onboarding_default_sms_error_description)
        binding.errorLayout.visibility = View.VISIBLE
        binding.btnRetry.visibility = View.VISIBLE
        binding.btnRetry.text = getString(R.string.onboarding_retry_default_sms)
        
        Log.w(TAG, "Showing default SMS app error")
    }
    
    private fun showDefaultSmsAppManualInstructions() {
        binding.title.text = "Manual Setup Required"
        binding.description.text = "Please go to Settings > Apps > Default apps > SMS app and select MySMSapp. Then tap 'Continue' below."
        binding.errorLayout.visibility = View.GONE
        binding.btnNext.visibility = View.VISIBLE
        binding.btnNext.text = "Continue"
        binding.btnSkip.visibility = View.VISIBLE
        binding.btnSkip.text = "Skip for Now"
        
        Log.i(TAG, "Showing manual setup instructions")
    }

    private fun retryCurrentStep() {
        binding.errorLayout.visibility = View.GONE
        binding.btnRetry.visibility = View.GONE
        
        when (currentStep) {
            3 -> requestPermissions()
            5 -> requestDefaultSmsApp()
            else -> handleNextStep()
        }
    }

    private fun skipOnboarding() {
        Log.i(TAG, "Onboarding skipped by user")
        
        // Show confirmation dialog
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Skip Setup?")
            .setMessage("You can set up permissions and default SMS app later in settings. Continue to the app?")
            .setPositiveButton("Skip Setup") { _, _ ->
                // Mark onboarding as completed
                val sharedPrefs = getSharedPreferences("mysmsapp_prefs", MODE_PRIVATE)
                sharedPrefs.edit()
                    .putBoolean("first_launch", false)
                    .putBoolean("onboarding_completed", true)
                    .apply()
                
                navigateToMainActivity()
            }
            .setNegativeButton("Continue Setup") { _, _ ->
                // Do nothing, stay on current step
            }
            .setCancelable(true)
            .show()
    }

    private fun cancelOnboarding() {
        Log.i(TAG, "Onboarding cancelled")
        finish()
    }

    private fun navigateToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun updateProgress() {
        binding.progressBar.progress = currentStep
        binding.stepIndicator.text = "Step $currentStep of $totalSteps"
    }

    private fun checkPermissions(): Boolean {
        val permissions = arrayOf(
            Manifest.permission.SEND_SMS,
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CONTACTS
        )
        
        return permissions.all { permission ->
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun isDefaultSmsApp(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT) {
            Telephony.Sms.getDefaultSmsPackage(this) == packageName
        } else {
            true // Assume true for older versions
        }
    }
}
