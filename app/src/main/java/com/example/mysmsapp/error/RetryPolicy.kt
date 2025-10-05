package com.example.mysmsapp.error

import android.util.Log
import com.example.mysmsapp.utils.LoggingUtils
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

/**
 * Retry policy for failed message sending
 * Implements exponential backoff and retry limits
 */
class RetryPolicy(
    private val maxRetries: Int = 3,
    private val baseDelayMs: Long = 1000,
    private val maxDelayMs: Long = 30000,
    private val backoffMultiplier: Double = 2.0
) {


    /**
     * Execute a function with retry logic
     */
    suspend fun <T> executeWithRetry(
        operation: suspend () -> T,
        onRetry: (attempt: Int, error: Throwable) -> Unit = { _, _ -> },
        onFinalFailure: (error: Throwable) -> Unit = { }
    ): Result<T> {
        var lastError: Throwable? = null
        
        repeat(maxRetries) { attempt ->
            try {
                val result = operation()
                LoggingUtils.General.d("Operation succeeded on attempt ${attempt + 1}")
                return Result.success(result)
            } catch (error: Throwable) {
                lastError = error
                LoggingUtils.General.w("Operation failed on attempt ${attempt + 1}: ${error.message}")
                
                onRetry(attempt + 1, error)
                
                if (attempt < maxRetries - 1) {
                    val delayMs = calculateDelay(attempt)
                    LoggingUtils.General.d("Retrying in ${delayMs}ms")
                    delay(delayMs)
                }
            }
        }
        
        LoggingUtils.General.e("Operation failed after $maxRetries attempts")
        onFinalFailure(lastError ?: Exception("Unknown error"))
        return Result.failure(lastError ?: Exception("Unknown error"))
    }

    /**
     * Execute a function with retry logic for message sending
     */
    suspend fun executeMessageSendWithRetry(
        messageId: Long,
        operation: suspend () -> Unit,
        onRetry: (attempt: Int, error: Throwable) -> Unit = { _, _ -> },
        onFinalFailure: (error: Throwable) -> Unit = { }
    ): Result<Unit> {
        return executeWithRetry(
            operation = operation,
            onRetry = { attempt, error ->
                LoggingUtils.General.w("Message $messageId send failed on attempt $attempt: ${error.message}")
                onRetry(attempt, error)
            },
            onFinalFailure = { error ->
                LoggingUtils.General.e("Message $messageId send failed after $maxRetries attempts: ${error.message}")
                onFinalFailure(error)
            }
        )
    }

    /**
     * Calculate delay for next retry attempt
     */
    private fun calculateDelay(attempt: Int): Long {
        val delay = (baseDelayMs * Math.pow(backoffMultiplier, attempt.toDouble())).toLong()
        return minOf(delay, maxDelayMs)
    }

    /**
     * Check if an error is retryable
     */
    fun isRetryableError(error: Throwable): Boolean {
        return when (error) {
            is NetworkException -> true
            is TemporarySmsException -> true
            is SimNotReadyException -> true
            is MmsSendException -> true
            else -> false
        }
    }

    /**
     * Get retry delay for a specific error type
     */
    fun getRetryDelayForError(error: Throwable, attempt: Int): Long {
        return when (error) {
            is NetworkException -> calculateDelay(attempt)
            is TemporarySmsException -> calculateDelay(attempt)
            is SimNotReadyException -> 5000L // 5 seconds for SIM issues
            is MmsSendException -> calculateDelay(attempt) * 2 // Longer delay for MMS
            else -> calculateDelay(attempt)
        }
    }

    /**
     * Create a retry policy for specific use cases
     */
    companion object {
        fun forMessageSending(): RetryPolicy {
            return RetryPolicy(
                maxRetries = 3,
                baseDelayMs = 2000,
                maxDelayMs = 30000,
                backoffMultiplier = 2.0
            )
        }

        fun forMmsSending(): RetryPolicy {
            return RetryPolicy(
                maxRetries = 2,
                baseDelayMs = 5000,
                maxDelayMs = 60000,
                backoffMultiplier = 3.0
            )
        }

        fun forNetworkOperations(): RetryPolicy {
            return RetryPolicy(
                maxRetries = 5,
                baseDelayMs = 1000,
                maxDelayMs = 10000,
                backoffMultiplier = 1.5
            )
        }

        fun forDatabaseOperations(): RetryPolicy {
            return RetryPolicy(
                maxRetries = 2,
                baseDelayMs = 500,
                maxDelayMs = 2000,
                backoffMultiplier = 2.0
            )
        }
    }
}

// Custom exceptions for different error types

class NetworkException(message: String, cause: Throwable? = null) : Exception(message, cause)
class TemporarySmsException(message: String, cause: Throwable? = null) : Exception(message, cause)
class SimNotReadyException(message: String, cause: Throwable? = null) : Exception(message, cause)
class MmsSendException(message: String, cause: Throwable? = null) : Exception(message, cause)
class PermanentSmsException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Retry manager for handling retry operations across the app
 */
object RetryManager {
    private const val TAG = "RetryManager"
    
    private val messageSendPolicy = RetryPolicy.forMessageSending()
    private val mmsSendPolicy = RetryPolicy.forMmsSending()
    private val networkPolicy = RetryPolicy.forNetworkOperations()
    private val databasePolicy = RetryPolicy.forDatabaseOperations()

    /**
     * Retry message sending
     */
    suspend fun retryMessageSend(
        messageId: Long,
        operation: suspend () -> Unit,
        onRetry: (attempt: Int, error: Throwable) -> Unit = { _, _ -> },
        onFinalFailure: (error: Throwable) -> Unit = { }
    ): Result<Unit> {
        Log.i(TAG, "Retrying message send for message $messageId")
        return messageSendPolicy.executeMessageSendWithRetry(
            messageId = messageId,
            operation = operation,
            onRetry = onRetry,
            onFinalFailure = onFinalFailure
        )
    }

    /**
     * Retry MMS sending
     */
    suspend fun retryMmsSend(
        messageId: Long,
        operation: suspend () -> Unit,
        onRetry: (attempt: Int, error: Throwable) -> Unit = { _, _ -> },
        onFinalFailure: (error: Throwable) -> Unit = { }
    ): Result<Unit> {
        Log.i(TAG, "Retrying MMS send for message $messageId")
        return mmsSendPolicy.executeMessageSendWithRetry(
            messageId = messageId,
            operation = operation,
            onRetry = onRetry,
            onFinalFailure = onFinalFailure
        )
    }

    /**
     * Retry network operations
     */
    suspend fun <T> retryNetworkOperation(
        operation: suspend () -> T,
        onRetry: (attempt: Int, error: Throwable) -> Unit = { _, _ -> },
        onFinalFailure: (error: Throwable) -> Unit = { }
    ): Result<T> {
        Log.i(TAG, "Retrying network operation")
        return networkPolicy.executeWithRetry(
            operation = operation,
            onRetry = onRetry,
            onFinalFailure = onFinalFailure
        )
    }

    /**
     * Retry database operations
     */
    suspend fun <T> retryDatabaseOperation(
        operation: suspend () -> T,
        onRetry: (attempt: Int, error: Throwable) -> Unit = { _, _ -> },
        onFinalFailure: (error: Throwable) -> Unit = { }
    ): Result<T> {
        Log.i(TAG, "Retrying database operation")
        return databasePolicy.executeWithRetry(
            operation = operation,
            onRetry = onRetry,
            onFinalFailure = onFinalFailure
        )
    }
}
