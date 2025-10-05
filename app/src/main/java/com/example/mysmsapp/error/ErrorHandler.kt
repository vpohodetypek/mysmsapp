package com.example.mysmsapp.error

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.mysmsapp.R
import com.example.mysmsapp.utils.PermissionUtils

/**
 * Centralized error handling for the SMS app
 * Handles all types of errors with appropriate user feedback
 */
object ErrorHandler {

    private const val TAG = "ErrorHandler"

    /**
     * Handle permission-related errors
     */
    fun handlePermissionError(context: Context, error: PermissionError) {
        Log.w(TAG, "Permission error: ${error.message}", error.cause)
        
        when (error.type) {
            PermissionErrorType.MISSING_SMS_PERMISSIONS -> {
                showPermissionDialog(context, "SMS permissions are required to send and receive messages.")
            }
            PermissionErrorType.MISSING_CONTACT_PERMISSIONS -> {
                showPermissionDialog(context, "Contact permissions are required to display contact names.")
            }
            PermissionErrorType.MISSING_PHONE_PERMISSIONS -> {
                showPermissionDialog(context, "Phone permissions are required for SMS functionality.")
            }
            PermissionErrorType.PERMISSION_DENIED_PERMANENTLY -> {
                showSettingsDialog(context, "Permissions were denied permanently. Please enable them in settings.")
            }
        }
    }

    /**
     * Handle default SMS app errors
     */
    fun handleDefaultSmsAppError(context: Context, error: DefaultSmsAppError) {
        Log.w(TAG, "Default SMS app error: ${error.message}", error.cause)
        
        when (error.type) {
            DefaultSmsAppErrorType.NOT_DEFAULT_APP -> {
                showDefaultSmsAppDialog(context, "This app is not set as the default SMS app. Please set it as default to receive messages.")
            }
            DefaultSmsAppErrorType.CANNOT_BECOME_DEFAULT -> {
                showDefaultSmsAppDialog(context, "Unable to set as default SMS app. Please set it manually in settings.")
            }
        }
    }

    /**
     * Handle message sending errors
     */
    fun handleMessageSendError(context: Context, error: MessageSendError) {
        Log.w(TAG, "Message send error: ${error.message}", error.cause)
        
        when (error.type) {
            MessageSendErrorType.NETWORK_ERROR -> {
                showRetryDialog(context, "Network error. Please check your connection and try again.")
            }
            MessageSendErrorType.INVALID_PHONE_NUMBER -> {
                showErrorToast(context, "Invalid phone number. Please check the number and try again.")
            }
            MessageSendErrorType.MESSAGE_TOO_LONG -> {
                showErrorToast(context, "Message is too long. Please shorten it and try again.")
            }
            MessageSendErrorType.SENDING_FAILED -> {
                showRetryDialog(context, "Failed to send message. Would you like to try again?")
            }
            MessageSendErrorType.MMS_NOT_SUPPORTED -> {
                showErrorToast(context, "MMS is not supported on this device.")
            }
        }
    }

    /**
     * Handle empty state errors
     */
    fun handleEmptyStateError(context: Context, error: EmptyStateError) {
        Log.i(TAG, "Empty state: ${error.message}")
        
        when (error.type) {
            EmptyStateErrorType.NO_CONVERSATIONS -> {
                // This is handled by UI, just log it
                Log.i(TAG, "No conversations found")
            }
            EmptyStateErrorType.NO_MESSAGES -> {
                Log.i(TAG, "No messages found in conversation")
            }
            EmptyStateErrorType.NO_CONTACTS -> {
                Log.i(TAG, "No contacts found")
            }
        }
    }

    /**
     * Handle network errors
     */
    fun handleNetworkError(context: Context, error: NetworkError) {
        Log.w(TAG, "Network error: ${error.message}", error.cause)
        
        when (error.type) {
            NetworkErrorType.NO_INTERNET -> {
                showErrorToast(context, "No internet connection. MMS messages require internet.")
            }
            NetworkErrorType.SLOW_CONNECTION -> {
                showErrorToast(context, "Connection is slow. MMS may take longer to send.")
            }
            NetworkErrorType.MMS_SEND_FAILED -> {
                showRetryDialog(context, "MMS sending failed. Would you like to try again?")
            }
        }
    }

    /**
     * Handle dual SIM errors
     */
    fun handleDualSimError(context: Context, error: DualSimError) {
        Log.w(TAG, "Dual SIM error: ${error.message}", error.cause)
        
        when (error.type) {
            DualSimErrorType.NO_SIM_CARDS -> {
                showErrorToast(context, "No SIM cards detected. Please insert a SIM card.")
            }
            DualSimErrorType.SIM_NOT_READY -> {
                showErrorToast(context, "SIM card is not ready. Please wait and try again.")
            }
            DualSimErrorType.SIM_ERROR -> {
                showErrorToast(context, "SIM card error. Please check your SIM card.")
            }
        }
    }

    /**
     * Handle contact-related errors
     */
    fun handleContactError(context: Context, error: ContactError) {
        Log.w(TAG, "Contact error: ${error.message}", error.cause)
        
        when (error.type) {
            ContactErrorType.CONTACT_NOT_FOUND -> {
                Log.i(TAG, "Contact not found for phone number")
            }
            ContactErrorType.CONTACT_ACCESS_DENIED -> {
                showPermissionDialog(context, "Contact access denied. Please grant contact permissions.")
            }
            ContactErrorType.INVALID_PHONE_NUMBER -> {
                Log.w(TAG, "Invalid phone number format")
            }
        }
    }

    /**
     * Handle general errors
     */
    fun handleGeneralError(context: Context, error: GeneralError) {
        Log.e(TAG, "General error: ${error.message}", error.cause)
        
        when (error.type) {
            GeneralErrorType.UNKNOWN_ERROR -> {
                showErrorToast(context, "An unexpected error occurred. Please try again.")
            }
            GeneralErrorType.DATABASE_ERROR -> {
                showErrorToast(context, "Database error. Please restart the app.")
            }
            GeneralErrorType.STORAGE_ERROR -> {
                showErrorToast(context, "Storage error. Please check available space.")
            }
        }
    }

    // Private helper methods for showing dialogs and toasts

    private fun showPermissionDialog(context: Context, message: String) {
        AlertDialog.Builder(context)
            .setTitle("Permission Required")
            .setMessage(message)
            .setPositiveButton("Grant Permission") { _, _ ->
                // This would typically trigger permission request
                Log.i(TAG, "User requested to grant permission")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showSettingsDialog(context: Context, message: String) {
        AlertDialog.Builder(context)
            .setTitle("Settings Required")
            .setMessage(message)
            .setPositiveButton("Open Settings") { _, _ ->
                // Open app settings
                Log.i(TAG, "User requested to open settings")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDefaultSmsAppDialog(context: Context, message: String) {
        AlertDialog.Builder(context)
            .setTitle("Default SMS App")
            .setMessage(message)
            .setPositiveButton("Set as Default") { _, _ ->
                // Open default SMS app settings
                Log.i(TAG, "User requested to set as default SMS app")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showRetryDialog(context: Context, message: String) {
        AlertDialog.Builder(context)
            .setTitle("Retry")
            .setMessage(message)
            .setPositiveButton("Retry") { _, _ ->
                // Trigger retry mechanism
                Log.i(TAG, "User requested retry")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showErrorToast(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    /**
     * Log error for debugging
     */
    fun logError(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.e(tag, message, throwable)
        } else {
            Log.e(tag, message)
        }
    }

    /**
     * Log warning for debugging
     */
    fun logWarning(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.w(tag, message, throwable)
        } else {
            Log.w(tag, message)
        }
    }

    /**
     * Log info for debugging
     */
    fun logInfo(tag: String, message: String) {
        Log.i(tag, message)
    }
}

// Error data classes

sealed class AppError(open val message: String, open val cause: Throwable? = null)

data class PermissionError(
    override val message: String,
    val type: PermissionErrorType,
    override val cause: Throwable? = null
) : AppError(message, cause)

data class DefaultSmsAppError(
    override val message: String,
    val type: DefaultSmsAppErrorType,
    override val cause: Throwable? = null
) : AppError(message, cause)

data class MessageSendError(
    override val message: String,
    val type: MessageSendErrorType,
    override val cause: Throwable? = null
) : AppError(message, cause)

data class EmptyStateError(
    override val message: String,
    val type: EmptyStateErrorType,
    override val cause: Throwable? = null
) : AppError(message, cause)

data class NetworkError(
    override val message: String,
    val type: NetworkErrorType,
    override val cause: Throwable? = null
) : AppError(message, cause)

data class DualSimError(
    override val message: String,
    val type: DualSimErrorType,
    override val cause: Throwable? = null
) : AppError(message, cause)

data class ContactError(
    override val message: String,
    val type: ContactErrorType,
    override val cause: Throwable? = null
) : AppError(message, cause)

data class GeneralError(
    override val message: String,
    val type: GeneralErrorType,
    override val cause: Throwable? = null
) : AppError(message, cause)

// Error type enums

enum class PermissionErrorType {
    MISSING_SMS_PERMISSIONS,
    MISSING_CONTACT_PERMISSIONS,
    MISSING_PHONE_PERMISSIONS,
    PERMISSION_DENIED_PERMANENTLY
}

enum class DefaultSmsAppErrorType {
    NOT_DEFAULT_APP,
    CANNOT_BECOME_DEFAULT
}

enum class MessageSendErrorType {
    NETWORK_ERROR,
    INVALID_PHONE_NUMBER,
    MESSAGE_TOO_LONG,
    SENDING_FAILED,
    MMS_NOT_SUPPORTED
}

enum class EmptyStateErrorType {
    NO_CONVERSATIONS,
    NO_MESSAGES,
    NO_CONTACTS
}

enum class NetworkErrorType {
    NO_INTERNET,
    SLOW_CONNECTION,
    MMS_SEND_FAILED
}

enum class DualSimErrorType {
    NO_SIM_CARDS,
    SIM_NOT_READY,
    SIM_ERROR
}

enum class ContactErrorType {
    CONTACT_NOT_FOUND,
    CONTACT_ACCESS_DENIED,
    INVALID_PHONE_NUMBER
}

enum class GeneralErrorType {
    UNKNOWN_ERROR,
    DATABASE_ERROR,
    STORAGE_ERROR
}
