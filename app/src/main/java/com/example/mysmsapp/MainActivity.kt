package com.example.mysmsapp

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Telephony
import android.util.Log
import android.view.Menu
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.mysmsapp.databinding.ActivityMainBinding
import com.example.mysmsapp.onboarding.OnboardingActivity
import com.example.mysmsapp.utils.PermissionUtils
import com.google.android.material.navigation.NavigationView
import com.google.android.material.snackbar.Snackbar
import androidx.navigation.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import com.example.mysmsapp.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityMainBinding
    private lateinit var sharedPreferences: SharedPreferences

    companion object {
        private const val TAG = "MainActivity"
        private const val PREFS_NAME = "mysmsapp_prefs"
        private const val KEY_FIRST_LAUNCH = "first_launch"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    }

    // Permission launcher
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        handlePermissionResults(permissions)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize shared preferences
        sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

        // Check if this is first launch
        if (isFirstLaunch()) {
            Log.i(TAG, "First launch detected, starting onboarding")
            startOnboarding()
            return
        }

        // Check if onboarding was completed
        val onboardingCompleted = sharedPreferences.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        
        if (!onboardingCompleted) {
            // Onboarding was skipped, show a gentle reminder
            showOnboardingSkippedDialog()
            return
        }
        
        // If onboarding was completed, assume the user has already set the app as default
        // Skip the default SMS app check to avoid the annoying dialog
        Log.i(TAG, "Onboarding completed, skipping default SMS app check")
        setupMainActivity()
    }

    private fun isFirstLaunch(): Boolean {
        return sharedPreferences.getBoolean(KEY_FIRST_LAUNCH, true)
    }

    private fun setOnboardingCompleted() {
        sharedPreferences.edit()
            .putBoolean(KEY_FIRST_LAUNCH, false)
            .putBoolean(KEY_ONBOARDING_COMPLETED, true)
            .apply()
    }

    private fun startOnboarding() {
        val intent = Intent(this, OnboardingActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun checkPermissions(): Boolean {
        return PermissionUtils.areAllRequiredPermissionsGranted(this)
    }

    private fun isDefaultSmsApp(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT) {
            val defaultSmsPackage = Telephony.Sms.getDefaultSmsPackage(this)
            val isDefault = defaultSmsPackage == packageName
            Log.i(TAG, "Default SMS app check: defaultSmsPackage=$defaultSmsPackage, packageName=$packageName, isDefault=$isDefault")
            
            // Additional check: if we can't determine, assume false to be safe
            if (defaultSmsPackage == null) {
                Log.w(TAG, "Default SMS package is null, assuming not default")
                false
            } else {
                isDefault
            }
        } else {
            Log.i(TAG, "Android version < KITKAT, assuming default SMS app")
            true // Assume true for older versions
        }
    }

    private fun showPermissionPrompts() {
        if (!checkPermissions()) {
            showPermissionDialog()
        } else if (!isDefaultSmsApp()) {
            showDefaultSmsAppDialog()
        } else {
            setupMainActivity()
        }
    }

    private fun showPermissionDialog() {
        AlertDialog.Builder(this)
            .setTitle("Permissions Required")
            .setMessage("MySMSapp needs SMS permissions to function properly. Please grant the required permissions.")
            .setPositiveButton("Grant Permissions") { _, _ ->
                requestPermissions()
            }
            .setNegativeButton("Cancel") { _, _ ->
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun showDefaultSmsAppDialog() {
        AlertDialog.Builder(this)
            .setTitle("Set as Default SMS App")
            .setMessage("To receive SMS messages, MySMSapp needs to be your default SMS app. Please set it as default in settings.")
            .setPositiveButton("Open Settings") { _, _ ->
                openDefaultSmsAppSettings()
            }
            .setNegativeButton("Continue Anyway") { _, _ ->
                // Allow user to continue even if not default SMS app
                Log.i(TAG, "User chose to continue without setting as default SMS app")
                setupMainActivity()
            }
            .setCancelable(true)
            .setOnCancelListener {
                // Allow user to continue even if not default SMS app
                Log.i(TAG, "User cancelled default SMS app dialog")
                setupMainActivity()
            }
            .show()
    }

    private fun requestPermissions() {
        val allPermissions = arrayOf(
            Manifest.permission.SEND_SMS,
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CONTACTS
        )
        
        // Only request permissions that are not already granted
        val deniedPermissions = PermissionUtils.getDeniedPermissions(this, allPermissions)
        
        Log.i(TAG, "Requesting permissions: $deniedPermissions")
        
        if (deniedPermissions.isNotEmpty()) {
            permissionLauncher.launch(deniedPermissions.toTypedArray())
        } else {
            Log.i(TAG, "All permissions already granted")
            // All permissions granted, check default SMS app
            if (isDefaultSmsApp()) {
                setupMainActivity()
            } else {
                showDefaultSmsAppDialog()
            }
        }
    }

    private fun handlePermissionResults(permissions: Map<String, Boolean>) {
        val allGranted = permissions.values.all { it }
        
        if (allGranted) {
            Log.i(TAG, "All permissions granted")
            if (isDefaultSmsApp()) {
                setupMainActivity()
            } else {
                showDefaultSmsAppDialog()
            }
        } else {
            Log.w(TAG, "Some permissions denied: $permissions")
            Snackbar.make(binding.root, "Permissions are required for the app to function", Snackbar.LENGTH_LONG).show()
            finish()
        }
    }

    private fun openDefaultSmsAppSettings() {
        val intent = Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
        startActivity(intent)
    }
    
    private fun showOnboardingSkippedDialog() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Setup Recommended")
            .setMessage("To use MySMSapp effectively, we recommend setting up permissions and making it your default SMS app. You can do this now or later in settings.")
            .setPositiveButton("Setup Now") { _, _ ->
                startOnboarding()
            }
            .setNegativeButton("Continue Anyway") { _, _ ->
                setupMainActivity()
            }
            .setCancelable(false)
            .show()
    }

    private fun setupMainActivity() {
        Log.i(TAG, "Setting up main activity")
        
        setSupportActionBar(binding.appBarMain.toolbar)
        
        // Set the title to app name
        supportActionBar?.title = getString(R.string.app_name)

        binding.appBarMain.fab.setOnClickListener { view ->
            // Navigate to compose screen
            try {
                Log.d(TAG, "FAB clicked, attempting to navigate to compose")
                val navController = findNavController(R.id.nav_host_fragment_content_main)
                Log.d(TAG, "Current destination: ${navController.currentDestination?.id}")
                navController.navigate(R.id.action_conversationList_to_compose)
            } catch (e: Exception) {
                Log.e(TAG, "Error navigating to compose", e)
                Snackbar.make(view, "Unable to open compose screen: ${e.message}", Snackbar.LENGTH_LONG).show()
            }
        }
        val drawerLayout: DrawerLayout = binding.drawerLayout
        val navView: NavigationView = binding.navView
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        
        // Passing each menu ID as a set of Ids because each
        // menu should be considered as top level destinations.
        appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.conversationListFragment
            ), drawerLayout
        )
        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        // Inflate the menu; this adds items to the action bar if it is present.
        menuInflater.inflate(R.menu.main, menu)
        
        // Set up search functionality
        val searchItem = menu.findItem(R.id.action_search)
        val searchView = searchItem?.actionView as? androidx.appcompat.widget.SearchView
        searchView?.queryHint = getString(R.string.search)
        searchView?.setOnQueryTextListener(object : androidx.appcompat.widget.SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                // Pass search query to current fragment
                val navController = findNavController(R.id.nav_host_fragment_content_main)
                val currentFragment = navController.currentDestination?.id
                if (currentFragment == R.id.nav_home) {
                    // Notify conversation list fragment about search
                    // This is a simple approach - in production you'd use a more robust method
                }
                return true
            }
            override fun onQueryTextChange(newText: String?): Boolean {
                return true
            }
        })
        
        return true
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }
}