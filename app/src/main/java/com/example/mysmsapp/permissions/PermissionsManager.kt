package com.example.mysmsapp.permissions

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import androidx.activity.result.ActivityResultCaller
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class PermissionsManager(private val context: Context) {
    val requiredPermissions: Array<String> = arrayOf(
        Manifest.permission.READ_SMS,
        Manifest.permission.SEND_SMS,
        Manifest.permission.RECEIVE_SMS,
        Manifest.permission.RECEIVE_MMS,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.WAKE_LOCK
    )
    
    val notificationPermissions: Array<String> = arrayOf(
        Manifest.permission.POST_NOTIFICATIONS
    )

    fun hasAllPermissions(): Boolean {
        return requiredPermissions.all { hasPermission(it) }
    }
    
    fun hasNotificationPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissions.all { hasPermission(it) }
        } else {
            true // Notifications are granted by default on older versions
        }
    }

    fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun requestPermissions(activity: Activity, requestCode: Int = REQUEST_PERMISSIONS) {
        ActivityCompat.requestPermissions(activity, requiredPermissions, requestCode)
    }
    
    fun requestNotificationPermissions(activity: Activity, requestCode: Int = REQUEST_NOTIFICATIONS) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(activity, notificationPermissions, requestCode)
        }
    }

    fun isDefaultSmsApp(): Boolean {
        val defaultPkg = Telephony.Sms.getDefaultSmsPackage(context)
        return defaultPkg == context.packageName
    }

    fun requestDefaultSmsApp(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager?.isRoleAvailable(RoleManager.ROLE_SMS) == true && !roleManager.isRoleHeld(RoleManager.ROLE_SMS)) {
                val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
                activity.startActivityForResult(intent, REQUEST_DEFAULT_SMS)
                return
            }
        }
        val intent = Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT)
        intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
        activity.startActivityForResult(intent, REQUEST_DEFAULT_SMS)
    }

    companion object {
        const val REQUEST_PERMISSIONS = 1001
        const val REQUEST_DEFAULT_SMS = 1002
        const val REQUEST_NOTIFICATIONS = 1003
    }
}


