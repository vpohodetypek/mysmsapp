package com.example.mysmsapp.sms

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.data.entity.Conversation
import com.example.mysmsapp.data.entity.Message
import com.example.mysmsapp.data.util.ThreadIdUtil
import com.example.mysmsapp.error.ErrorHandler
import com.example.mysmsapp.error.RetryManager
import com.example.mysmsapp.error.TemporarySmsException
import com.example.mysmsapp.error.NetworkException
import com.example.mysmsapp.error.SimNotReadyException
import com.example.mysmsapp.error.MmsSendException
import com.example.mysmsapp.error.PermanentSmsException
import com.example.mysmsapp.error.MessageSendError
import com.example.mysmsapp.error.MessageSendErrorType
import com.example.mysmsapp.error.GeneralError
import com.example.mysmsapp.error.GeneralErrorType
import com.example.mysmsapp.utils.LoggingUtils
import com.example.mysmsapp.utils.PhoneNumberUtils
import com.example.mysmsapp.utils.TextUtils
import com.example.mysmsapp.utils.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppSmsManager(private val context: Context) {
    
    private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    
    suspend fun sendSmsMessage(address: String, body: String, subscriptionId: Int?) = withContext(Dispatchers.IO) {
        try {
            // Validate inputs
            validateSmsInputs(address, body)
            
            // Check permissions
            checkSmsPermissions()
            
            // Check SIM status
            checkSimStatus()
            
            // Normalize phone number
            val normalized = normalizePhoneNumber(address)
            val recipientsKey = ThreadIdUtil.recipientsKey(listOf(normalized))
            val threadId = ThreadIdUtil.generateThreadId(recipientsKey)
            val db = AppDatabase.getInstance(context)

            val timestamp = System.currentTimeMillis()
            val pendingMessage = Message(
                threadId = threadId,
                address = normalized,
                body = body,
                date = timestamp,
                dateSent = timestamp,
                type = 4, // outbox
                read = true,
                status = 0,
                subscriptionId = subscriptionId ?: -1,
                isGroup = false,
                protocol = 0
            )
            val messageId = db.messageDao().insert(pendingMessage)

            // Update conversation
            updateConversation(db, threadId, body, timestamp, recipientsKey)

            // Send SMS with retry logic
            RetryManager.retryMessageSend(
                messageId = messageId,
                operation = {
                    sendSmsWithManager(normalized, body, messageId, threadId, subscriptionId)
                },
                onRetry = { attempt, error ->
                    LoggingUtils.Sms.w("SMS send retry attempt $attempt for message $messageId: ${error.message}")
                },
                onFinalFailure = { error ->
                    LoggingUtils.Sms.e("SMS send failed after retries for message $messageId: ${error.message}")
                    // Mark as failed - this will be handled by the sent receiver
                    LoggingUtils.Sms.e("SMS send marked as failed: messageId=$messageId")
                }
            )

        } catch (e: Exception) {
            LoggingUtils.Sms.e("Failed to send SMS: ${e.message}", e)
            ErrorHandler.handleMessageSendError(context, MessageSendError(
                message = "Failed to send SMS: ${e.message}",
                type = when (e) {
                    is TemporarySmsException -> MessageSendErrorType.SENDING_FAILED
                    is NetworkException -> MessageSendErrorType.NETWORK_ERROR
                    is SimNotReadyException -> MessageSendErrorType.SENDING_FAILED
                    else -> MessageSendErrorType.SENDING_FAILED
                },
                cause = e
            ))
            throw e
        }
    }
    
    private fun validateSmsInputs(address: String, body: String) {
        if (address.isBlank()) {
            throw IllegalArgumentException("Phone number cannot be empty")
        }
        
        if (body.isBlank()) {
            throw IllegalArgumentException("Message body cannot be empty")
        }
        
        // Check message length
        val smsCount = TextUtils.calculateSmsCount(body)
        if (smsCount.smsCount > 10) { // Limit to 10 parts
            throw IllegalArgumentException("Message is too long (${smsCount.smsCount} parts). Maximum 10 parts allowed.")
        }
        
        // Validate phone number format
        if (!PhoneNumberUtils.isValidPhoneNumber(address)) {
            throw IllegalArgumentException("Invalid phone number format: $address")
        }
    }
    
    private fun checkSmsPermissions() {
        if (!PermissionUtils.areSmsPermissionsGranted(context)) {
            throw SecurityException("SMS permissions not granted")
        }
    }
    
    private fun checkSimStatus() {
        when (telephonyManager.simState) {
            TelephonyManager.SIM_STATE_ABSENT -> {
                throw SimNotReadyException("No SIM card detected")
            }
            TelephonyManager.SIM_STATE_PIN_REQUIRED -> {
                throw SimNotReadyException("SIM card PIN required")
            }
            TelephonyManager.SIM_STATE_PUK_REQUIRED -> {
                throw SimNotReadyException("SIM card PUK required")
            }
            TelephonyManager.SIM_STATE_NETWORK_LOCKED -> {
                throw SimNotReadyException("SIM card network locked")
            }
            TelephonyManager.SIM_STATE_READY -> {
                // SIM is ready
            }
            else -> {
                throw SimNotReadyException("SIM card not ready")
            }
        }
    }
    
    private fun normalizePhoneNumber(address: String): String {
        return try {
            PhoneNumberUtils.normalizePhoneNumber(address)
        } catch (e: Exception) {
            LoggingUtils.Sms.w("Failed to normalize phone number: $address", e)
            address // Return original if normalization fails
        }
    }
    
    private suspend fun updateConversation(db: AppDatabase, threadId: Long, body: String, timestamp: Long, recipientsKey: String) {
        try {
            val conversation = db.conversationDao().getByThreadId(threadId)
            if (conversation == null) {
                db.conversationDao().insert(
                    Conversation(
                        threadId = threadId,
                        snippet = body.take(200),
                        date = timestamp,
                        messageCount = 1,
                        recipients = recipientsKey,
                        read = true,
                        archived = false,
                        pinned = false,
                        muted = false
                    )
                )
            } else {
                db.conversationDao().update(
                    conversation.copy(
                        snippet = body.take(200),
                        date = timestamp,
                        messageCount = conversation.messageCount + 1,
                        read = true
                    )
                )
            }
        } catch (e: Exception) {
            LoggingUtils.Database.e("Failed to update conversation: ${e.message}", e)
        }
    }
    
    private suspend fun sendSmsWithManager(
        address: String, 
        body: String, 
        messageId: Long, 
        threadId: Long, 
        subscriptionId: Int?
    ) {
        try {
            val smsManager = getSmsManager(subscriptionId)
            val sentIntent = Intent(ACTION_SMS_SENT)
                .putExtra(EXTRA_MESSAGE_ID, messageId)
                .putExtra(EXTRA_THREAD_ID, threadId)
            val deliveredIntent = Intent(ACTION_SMS_DELIVERED)
                .putExtra(EXTRA_MESSAGE_ID, messageId)
                .putExtra(EXTRA_THREAD_ID, threadId)

            val sentPi = PendingIntent.getBroadcast(
                context,
                messageId.toInt(),
                sentIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
            )
            val deliveredPi = PendingIntent.getBroadcast(
                context,
                (messageId + 1).toInt(),
                deliveredIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
            )

            val parts = smsManager.divideMessage(body)
            if (parts.size > 1) {
                LoggingUtils.Sms.i("Sending multipart SMS with ${parts.size} parts")
                val sentList = java.util.ArrayList<PendingIntent>(parts.size).apply {
                    repeat(parts.size) { add(sentPi) }
                }
                val deliveredList = java.util.ArrayList<PendingIntent>(parts.size).apply {
                    repeat(parts.size) { add(deliveredPi) }
                }
                smsManager.sendMultipartTextMessage(address, null, parts, sentList, deliveredList)
            } else {
                LoggingUtils.Sms.i("Sending single SMS")
                smsManager.sendTextMessage(address, null, body, sentPi, deliveredPi)
            }

            // Update to queued
            val db = AppDatabase.getInstance(context)
            db.messageDao().updateType(messageId, 6)
            LoggingUtils.Sms.i("SMS queued for sending: messageId=$messageId")
            
        } catch (e: Exception) {
            LoggingUtils.Sms.e("Failed to send SMS with manager: ${e.message}", e)
            throw when (e) {
                is SecurityException -> TemporarySmsException("SMS permission denied", e)
                is IllegalArgumentException -> PermanentSmsException("Invalid SMS parameters", e)
                else -> TemporarySmsException("SMS sending failed", e)
            }
        }
    }
    
    private fun getSmsManager(subscriptionId: Int?): SmsManager {
        return try {
            if (subscriptionId != null && Build.VERSION.SDK_INT >= 22) {
                SmsManager.getSmsManagerForSubscriptionId(subscriptionId)
            } else {
                SmsManager.getDefault()
            }
        } catch (e: Exception) {
            LoggingUtils.Sms.w("Failed to get SMS manager for subscription $subscriptionId, using default", e)
            SmsManager.getDefault()
        }
    }
    
    private suspend fun handleSmsSendFailure(db: AppDatabase, messageId: Long, error: Throwable) {
        try {
            db.messageDao().updateType(messageId, 5) // failed
            db.messageDao().updateStatus(messageId, ERROR_GENERIC)
            LoggingUtils.Sms.e("SMS send marked as failed: messageId=$messageId")
        } catch (e: Exception) {
            LoggingUtils.Database.e("Failed to update message status after send failure: ${e.message}", e)
        }
    }

    suspend fun sendMmsMessage(address: String, body: String?, attachments: List<Uri>?): Unit = withContext(Dispatchers.IO) {
        try {
            // Validate MMS inputs
            validateMmsInputs(address, body, attachments)
            
            // Check MMS permissions
            checkMmsPermissions()
            
            // Check network connectivity for MMS
            checkNetworkForMms()
            
            LoggingUtils.Mms.i("MMS sending not fully implemented - requires APN configuration")
            throw MmsSendException("MMS sending requires additional configuration")
            
        } catch (e: Exception) {
            LoggingUtils.Mms.e("Failed to send MMS: ${e.message}", e)
            ErrorHandler.handleMessageSendError(context, MessageSendError(
                message = "Failed to send MMS: ${e.message}",
                type = MessageSendErrorType.MMS_NOT_SUPPORTED,
                cause = e
            ))
            throw e
        }
    }
    
    private fun validateMmsInputs(address: String, body: String?, attachments: List<Uri>?) {
        if (address.isBlank()) {
            throw IllegalArgumentException("Phone number cannot be empty")
        }
        
        if (body.isNullOrBlank() && attachments.isNullOrEmpty()) {
            throw IllegalArgumentException("MMS must have either body text or attachments")
        }
        
        // Validate phone number format
        if (!PhoneNumberUtils.isValidPhoneNumber(address)) {
            throw IllegalArgumentException("Invalid phone number format: $address")
        }
        
        // Check attachment size limits
        attachments?.let { atts ->
            if (atts.size > 10) {
                throw IllegalArgumentException("Too many attachments. Maximum 10 allowed.")
            }
        }
    }
    
    private fun checkMmsPermissions() {
        if (!PermissionUtils.areMmsPermissionsGranted(context)) {
            throw SecurityException("MMS permissions not granted")
        }
    }
    
    private fun checkNetworkForMms() {
        // This would check network connectivity
        // For now, just log that network check is needed
        LoggingUtils.Network.i("MMS requires network connectivity check")
    }

    suspend fun markAsRead(threadId: Long) = withContext(Dispatchers.IO) {
        try {
            val db = AppDatabase.getInstance(context)
            db.messageDao().markThreadRead(threadId, true)
            db.conversationDao().markRead(threadId, true)
            LoggingUtils.Database.i("Marked thread as read: threadId=$threadId")
        } catch (e: Exception) {
            LoggingUtils.Database.e("Failed to mark thread as read: ${e.message}", e)
            ErrorHandler.handleGeneralError(context, GeneralError(
                message = "Failed to mark thread as read: ${e.message}",
                type = GeneralErrorType.DATABASE_ERROR,
                cause = e
            ))
        }
    }

    suspend fun deleteMessage(messageId: Long) = withContext(Dispatchers.IO) {
        try {
            val db = AppDatabase.getInstance(context)
            val msg = db.messageDao().getById(messageId) ?: run {
                LoggingUtils.Database.w("Message not found for deletion: messageId=$messageId")
                return@withContext
            }
            
            db.messageDao().delete(msg)
            
            // Update conversation after message deletion
            updateConversationAfterMessageDeletion(db, msg.threadId)
            
            LoggingUtils.Database.i("Deleted message: messageId=$messageId")
        } catch (e: Exception) {
            LoggingUtils.Database.e("Failed to delete message: ${e.message}", e)
            ErrorHandler.handleGeneralError(context, GeneralError(
                message = "Failed to delete message: ${e.message}",
                type = GeneralErrorType.DATABASE_ERROR,
                cause = e
            ))
        }
    }
    
    private suspend fun updateConversationAfterMessageDeletion(db: AppDatabase, threadId: Long) {
        try {
            val latest = db.messageDao().getLatestInThread(threadId)
            val convo = db.conversationDao().getByThreadId(threadId)
            
            if (convo != null) {
                val newSnippet = latest?.body?.take(200) ?: ""
                val newDate = latest?.date ?: convo.date
                val newCount = db.messageDao().countByThread(threadId)
                
                db.conversationDao().update(
                    convo.copy(
                        snippet = newSnippet, 
                        date = newDate, 
                        messageCount = newCount
                    )
                )
            }
        } catch (e: Exception) {
            LoggingUtils.Database.e("Failed to update conversation after message deletion: ${e.message}", e)
        }
    }

    suspend fun deleteThread(threadId: Long) = withContext(Dispatchers.IO) {
        try {
            val db = AppDatabase.getInstance(context)
            db.messageDao().deleteByThreadId(threadId)
            db.conversationDao().deleteThread(threadId)
            LoggingUtils.Database.i("Deleted thread: threadId=$threadId")
        } catch (e: Exception) {
            LoggingUtils.Database.e("Failed to delete thread: ${e.message}", e)
            ErrorHandler.handleGeneralError(context, GeneralError(
                message = "Failed to delete thread: ${e.message}",
                type = GeneralErrorType.DATABASE_ERROR,
                cause = e
            ))
        }
    }
    
    /**
     * Handle dual SIM scenarios
     */
    fun getAvailableSimCards(): List<SimCardInfo> {
        return try {
            val subscriptionManager = if (Build.VERSION.SDK_INT >= 22) {
                context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? android.telephony.SubscriptionManager
            } else null
            
            if (subscriptionManager != null && Build.VERSION.SDK_INT >= 22) {
                val subscriptions = subscriptionManager.activeSubscriptionInfoList
                subscriptions?.map { info ->
                    SimCardInfo(
                        subscriptionId = info.subscriptionId,
                        displayName = info.displayName?.toString() ?: "SIM ${info.subscriptionId}",
                        carrierName = info.carrierName?.toString() ?: "Unknown",
                        isActive = true
                    )
                } ?: emptyList()
            } else {
                // Fallback for older versions
                listOf(SimCardInfo(
                    subscriptionId = -1,
                    displayName = "Default SIM",
                    carrierName = "Unknown",
                    isActive = true
                ))
            }
        } catch (e: Exception) {
            LoggingUtils.General.e("Failed to get SIM card info: ${e.message}", e)
            emptyList()
        }
    }
    
    /**
     * Handle group messages
     */
    suspend fun sendGroupMessage(addresses: List<String>, body: String, subscriptionId: Int?) = withContext(Dispatchers.IO) {
        try {
            if (addresses.isEmpty()) {
                throw IllegalArgumentException("No recipients provided for group message")
            }
            
            if (addresses.size > 50) {
                throw IllegalArgumentException("Too many recipients. Maximum 50 allowed for group messages.")
            }
            
            // Validate all phone numbers
            addresses.forEach { address ->
                if (!PhoneNumberUtils.isValidPhoneNumber(address)) {
                    throw IllegalArgumentException("Invalid phone number in group: $address")
                }
            }
            
            // Send to each recipient individually
            addresses.forEach { address ->
                try {
                    sendSmsMessage(address, body, subscriptionId)
                } catch (e: Exception) {
                    LoggingUtils.Sms.w("Failed to send group message to $address: ${e.message}")
                    // Continue with other recipients
                }
            }
            
            LoggingUtils.Sms.i("Group message sent to ${addresses.size} recipients")
        } catch (e: Exception) {
            LoggingUtils.Sms.e("Failed to send group message: ${e.message}", e)
            ErrorHandler.handleMessageSendError(context, MessageSendError(
                message = "Failed to send group message: ${e.message}",
                type = MessageSendErrorType.SENDING_FAILED,
                cause = e
            ))
            throw e
        }
    }

    companion object {
        private const val TAG = "AppSmsManager"
        const val ACTION_SMS_SENT = "com.example.mysmsapp.SMS_SENT"
        const val ACTION_SMS_DELIVERED = "com.example.mysmsapp.SMS_DELIVERED"
        const val EXTRA_MESSAGE_ID = "extra_message_id"
        const val EXTRA_THREAD_ID = "extra_thread_id"
        const val ERROR_GENERIC = 1
    }
}

/**
 * Data class for SIM card information
 */
data class SimCardInfo(
    val subscriptionId: Int,
    val displayName: String,
    val carrierName: String,
    val isActive: Boolean
)


