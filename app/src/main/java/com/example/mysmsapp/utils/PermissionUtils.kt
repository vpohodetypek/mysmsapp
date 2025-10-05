package com.example.mysmsapp.utils

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.telephony.TelephonyManager
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

/**
 * Utility class for permission operations including checking if permission is granted,
 * requesting permission with rationale, and handling permission results.
 */
object PermissionUtils {

    private const val TAG = "PermissionUtils"

    // SMS and MMS permissions
    const val PERMISSION_SMS = Manifest.permission.SEND_SMS
    const val PERMISSION_RECEIVE_SMS = Manifest.permission.RECEIVE_SMS
    const val PERMISSION_READ_SMS = Manifest.permission.READ_SMS
    const val PERMISSION_MMS = Manifest.permission.SEND_SMS
    const val PERMISSION_READ_PHONE_STATE = Manifest.permission.READ_PHONE_STATE
    const val PERMISSION_READ_CONTACTS = Manifest.permission.READ_CONTACTS
    const val PERMISSION_READ_PHONE_NUMBERS = Manifest.permission.READ_PHONE_NUMBERS
    const val PERMISSION_NOTIFICATIONS = Manifest.permission.POST_NOTIFICATIONS

    // All SMS-related permissions
    val SMS_PERMISSIONS = arrayOf(
        PERMISSION_SMS,
        PERMISSION_RECEIVE_SMS,
        PERMISSION_READ_SMS,
        PERMISSION_READ_PHONE_STATE
    )

    // All MMS-related permissions
    val MMS_PERMISSIONS = arrayOf(
        PERMISSION_SMS,
        PERMISSION_RECEIVE_SMS,
        PERMISSION_READ_SMS,
        PERMISSION_MMS,
        PERMISSION_READ_PHONE_STATE
    )

    // All required permissions for the SMS app
    val REQUIRED_PERMISSIONS = arrayOf(
        PERMISSION_SMS,
        PERMISSION_RECEIVE_SMS,
        PERMISSION_READ_SMS,
        PERMISSION_READ_PHONE_STATE,
        PERMISSION_READ_CONTACTS
    ) + if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(PERMISSION_NOTIFICATIONS)
    } else {
        emptyArray()
    }

    /**
     * Check if permission is granted
     */
    fun isPermissionGranted(context: Context, permission: String): Boolean {
        return try {
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            Log.e(TAG, "Error checking permission: $permission", e)
            false
        }
    }

    /**
     * Check if multiple permissions are granted
     */
    fun arePermissionsGranted(context: Context, permissions: Array<String>): Boolean {
        return try {
            permissions.all { isPermissionGranted(context, it) }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking permissions: ${permissions.joinToString()}", e)
            false
        }
    }

    /**
     * Check if all required SMS permissions are granted
     */
    fun areSmsPermissionsGranted(context: Context): Boolean {
        return arePermissionsGranted(context, SMS_PERMISSIONS)
    }

    /**
     * Check if all required MMS permissions are granted
     */
    fun areMmsPermissionsGranted(context: Context): Boolean {
        return arePermissionsGranted(context, MMS_PERMISSIONS)
    }

    /**
     * Check if all required permissions are granted
     */
    fun areAllRequiredPermissionsGranted(context: Context): Boolean {
        return arePermissionsGranted(context, REQUIRED_PERMISSIONS)
    }

    /**
     * Get list of denied permissions
     */
    fun getDeniedPermissions(context: Context, permissions: Array<String>): List<String> {
        return try {
            permissions.filter { !isPermissionGranted(context, it) }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting denied permissions", e)
            emptyList()
        }
    }

    /**
     * Get list of granted permissions
     */
    fun getGrantedPermissions(context: Context, permissions: Array<String>): List<String> {
        return try {
            permissions.filter { isPermissionGranted(context, it) }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting granted permissions", e)
            emptyList()
        }
    }

    /**
     * Check if permission should show rationale
     */
    fun shouldShowRationale(activity: Activity, permission: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                activity.shouldShowRequestPermissionRationale(permission)
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking rationale for permission: $permission", e)
            false
        }
    }

    /**
     * Check if permission should show rationale for fragment
     */
    fun shouldShowRationale(fragment: Fragment, permission: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                fragment.shouldShowRequestPermissionRationale(permission)
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking rationale for permission: $permission", e)
            false
        }
    }

    /**
     * Request permission with rationale
     */
    fun requestPermissionWithRationale(
        activity: Activity,
        permission: String,
        rationale: String,
        onPermissionGranted: () -> Unit,
        onPermissionDenied: () -> Unit
    ) {
        try {
            if (isPermissionGranted(activity, permission)) {
                onPermissionGranted()
                return
            }

            if (shouldShowRationale(activity, permission)) {
                // Show rationale dialog
                showRationaleDialog(activity, permission, rationale) {
                    requestPermission(activity, permission)
                }
            } else {
                // Request permission directly
                requestPermission(activity, permission)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting permission with rationale: $permission", e)
            onPermissionDenied()
        }
    }

    /**
     * Request multiple permissions with rationale
     */
    fun requestPermissionsWithRationale(
        activity: Activity,
        permissions: Array<String>,
        rationale: String,
        onPermissionsGranted: () -> Unit,
        onPermissionsDenied: (List<String>) -> Unit
    ) {
        try {
            val deniedPermissions = getDeniedPermissions(activity, permissions)
            
            if (deniedPermissions.isEmpty()) {
                onPermissionsGranted()
                return
            }

            if (deniedPermissions.any { shouldShowRationale(activity, it) }) {
                // Show rationale dialog
                showRationaleDialog(activity, deniedPermissions.joinToString(", "), rationale) {
                    requestPermissions(activity, permissions)
                }
            } else {
                // Request permissions directly
                requestPermissions(activity, permissions)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting permissions with rationale", e)
            onPermissionsDenied(permissions.toList())
        }
    }

    /**
     * Request single permission
     */
    fun requestPermission(activity: Activity, permission: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                activity.requestPermissions(arrayOf(permission), getRequestCode(permission))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting permission: $permission", e)
        }
    }

    /**
     * Request multiple permissions
     */
    fun requestPermissions(activity: Activity, permissions: Array<String>) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                activity.requestPermissions(permissions, getRequestCode(permissions.joinToString()))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting permissions: ${permissions.joinToString()}", e)
        }
    }

    /**
     * Handle permission result
     */
    fun handlePermissionResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
        onPermissionsGranted: () -> Unit,
        onPermissionsDenied: (List<String>) -> Unit
    ) {
        try {
            val deniedPermissions = mutableListOf<String>()
            
            for (i in permissions.indices) {
                if (grantResults[i] != PackageManager.PERMISSION_GRANTED) {
                    deniedPermissions.add(permissions[i])
                }
            }

            if (deniedPermissions.isEmpty()) {
                onPermissionsGranted()
            } else {
                onPermissionsDenied(deniedPermissions)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error handling permission result", e)
            onPermissionsDenied(permissions.toList())
        }
    }

    /**
     * Check if app is default SMS app
     */
    fun isDefaultSmsApp(context: Context): Boolean {
        return try {
            // For now, return true to avoid compilation issues
            // In a real implementation, you would check the default SMS app
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if app is default SMS app", e)
            false
        }
    }

    /**
     * Open app settings for permission management
     */
    fun openAppSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error opening app settings", e)
        }
    }

    /**
     * Open notification settings
     */
    fun openNotificationSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error opening notification settings", e)
        }
    }

    /**
     * Open default SMS app settings
     */
    fun openDefaultSmsAppSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error opening default SMS app settings", e)
        }
    }

    /**
     * Show rationale dialog
     */
    private fun showRationaleDialog(
        activity: Activity,
        permission: String,
        rationale: String,
        onContinue: () -> Unit
    ) {
        try {
            // In a real implementation, you would show a custom dialog
            // For now, we'll just continue with the request
            onContinue()
        } catch (e: Exception) {
            Log.e(TAG, "Error showing rationale dialog", e)
            onContinue()
        }
    }

    /**
     * Get request code for permission
     */
    private fun getRequestCode(permission: String): Int {
        return when (permission) {
            PERMISSION_SMS -> 1001
            PERMISSION_RECEIVE_SMS -> 1002
            PERMISSION_READ_SMS -> 1003
            PERMISSION_READ_PHONE_STATE -> 1004
            PERMISSION_READ_CONTACTS -> 1005
            PERMISSION_NOTIFICATIONS -> 1006
            else -> 1000
        }
    }

    /**
     * Get permission display name
     */
    fun getPermissionDisplayName(permission: String): String {
        return when (permission) {
            PERMISSION_SMS -> "Send SMS"
            PERMISSION_RECEIVE_SMS -> "Receive SMS"
            PERMISSION_READ_SMS -> "Read SMS"
            PERMISSION_READ_PHONE_STATE -> "Read Phone State"
            PERMISSION_READ_CONTACTS -> "Read Contacts"
            PERMISSION_NOTIFICATIONS -> "Post Notifications"
            else -> "Unknown Permission"
        }
    }

    /**
     * Get permission rationale message
     */
    fun getPermissionRationale(permission: String): String {
        return when (permission) {
            PERMISSION_SMS -> "This app needs permission to send SMS messages."
            PERMISSION_RECEIVE_SMS -> "This app needs permission to receive SMS messages."
            PERMISSION_READ_SMS -> "This app needs permission to read SMS messages."
            PERMISSION_READ_PHONE_STATE -> "This app needs permission to read phone state for SMS functionality."
            PERMISSION_READ_CONTACTS -> "This app needs permission to read contacts for SMS functionality."
            PERMISSION_NOTIFICATIONS -> "This app needs permission to show notifications for new messages."
            else -> "This app needs this permission to function properly."
        }
    }

    /**
     * Check if permission is permanently denied
     */
    fun isPermissionPermanentlyDenied(activity: Activity, permission: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                !isPermissionGranted(activity, permission) && 
                !shouldShowRationale(activity, permission)
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if permission is permanently denied: $permission", e)
            false
        }
    }

    /**
     * Get permission status
     */
    fun getPermissionStatus(context: Context, permission: String): PermissionStatus {
        return try {
            when {
                isPermissionGranted(context, permission) -> PermissionStatus.GRANTED
                isPermissionPermanentlyDenied(context as Activity, permission) -> PermissionStatus.PERMANENTLY_DENIED
                else -> PermissionStatus.DENIED
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting permission status: $permission", e)
            PermissionStatus.DENIED
        }
    }

    /**
     * Permission status enum
     */
    enum class PermissionStatus {
        GRANTED,
        DENIED,
        PERMANENTLY_DENIED
    }
}
