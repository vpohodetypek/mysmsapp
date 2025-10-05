package com.example.mysmsapp.utils

import android.util.Log
import java.util.regex.Pattern

/**
 * Utility class for text operations including SMS character counting,
 * special character handling, and content validation.
 */
object TextUtils {

    private const val TAG = "TextUtils"

    // SMS character limits
    private const val SMS_SINGLE_LIMIT = 160
    private const val SMS_MULTIPART_LIMIT = 153 // 160 - 7 for UDH
    private const val SMS_MAX_PARTS = 255

    // Special characters that affect SMS encoding
    private val EXTENDED_CHARS = setOf(
        '€', '^', '{', '}', '\\', '[', ']', '~', '|', '€'
    )

    // Unicode ranges for different character sets
    private val GSM_7BIT_CHARS = Pattern.compile("^[\\x00-\\x7F]*$")
    private val GSM_EXTENDED_CHARS = Pattern.compile("^[\\x00-\\x7F\\x80-\\xFF]*$")
    private val UNICODE_CHARS = Pattern.compile("^[\\x00-\\xFFFF]*$")

    /**
     * Calculate SMS message count (160 chars per SMS)
     */
    fun calculateSmsCount(text: String): SmsCountInfo {
        return try {
            if (text.isBlank()) return SmsCountInfo(0, 1, 0, SmsEncoding.UNICODE)

            val encoding = determineSmsEncoding(text)
            val charCount = text.length
            val smsCount = calculateSmsParts(text, encoding)
            val remainingChars = calculateRemainingChars(text, encoding, smsCount)

            SmsCountInfo(
                charCount = charCount,
                smsCount = smsCount,
                remainingChars = remainingChars,
                encoding = encoding
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating SMS count for text: ${text.take(50)}...", e)
            SmsCountInfo(0, 1, 0, SmsEncoding.UNICODE)
        }
    }

    /**
     * Handle special characters in SMS
     */
    fun handleSpecialCharacters(text: String): String {
        return try {
            if (text.isBlank()) return text

            var processedText = text

            // Replace problematic characters
            processedText = processedText.replace("€", "EUR")
            processedText = processedText.replace("^", "^")
            processedText = processedText.replace("{", "(")
            processedText = processedText.replace("}", ")")
            processedText = processedText.replace("\\", "/")
            processedText = processedText.replace("[", "(")
            processedText = processedText.replace("]", ")")
            processedText = processedText.replace("~", "-")
            processedText = processedText.replace("|", "I")

            processedText
        } catch (e: Exception) {
            Log.e(TAG, "Error handling special characters: ${text.take(50)}...", e)
            text
        }
    }

    /**
     * Validate message content
     */
    fun validateMessageContent(text: String): MessageValidationResult {
        return try {
            if (text.isBlank()) {
                return MessageValidationResult(
                    isValid = false,
                    errorMessage = "Message cannot be empty",
                    warnings = emptyList()
                )
            }

            val warnings = mutableListOf<String>()
            var isValid = true
            var errorMessage = ""

            // Check length
            val smsCount = calculateSmsCount(text)
            if (smsCount.smsCount > SMS_MAX_PARTS) {
                isValid = false
                errorMessage = "Message is too long (maximum ${SMS_MAX_PARTS} SMS parts allowed)"
            }

            // Check for problematic characters
            val hasExtendedChars = text.any { it in EXTENDED_CHARS }
            if (hasExtendedChars) {
                warnings.add("Message contains special characters that may affect encoding")
            }

            // Check for very long words (potential spam)
            val longWords = text.split("\\s+".toRegex()).filter { it.length > 50 }
            if (longWords.isNotEmpty()) {
                warnings.add("Message contains very long words")
            }

            // Check for repeated characters (potential spam)
            val hasRepeatedChars = text.matches(".*(.)\\1{10,}.*".toRegex())
            if (hasRepeatedChars) {
                warnings.add("Message contains many repeated characters")
            }

            MessageValidationResult(
                isValid = isValid,
                errorMessage = errorMessage,
                warnings = warnings
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error validating message content: ${text.take(50)}...", e)
            MessageValidationResult(
                isValid = false,
                errorMessage = "Error validating message",
                warnings = emptyList()
            )
        }
    }

    /**
     * Truncate text to fit within SMS limits
     */
    fun truncateForSms(text: String, maxParts: Int = 1): String {
        return try {
            if (text.isBlank()) return text

            val encoding = determineSmsEncoding(text)
            val maxChars = if (encoding == SmsEncoding.GSM_7BIT) {
                SMS_SINGLE_LIMIT * maxParts
            } else {
                SMS_MULTIPART_LIMIT * maxParts
            }

            if (text.length <= maxChars) {
                text
            } else {
                text.substring(0, maxChars)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error truncating text for SMS: ${text.take(50)}...", e)
            text
        }
    }

    /**
     * Determine SMS encoding type
     */
    fun determineSmsEncoding(text: String): SmsEncoding {
        return try {
            when {
                GSM_7BIT_CHARS.matcher(text).matches() -> SmsEncoding.GSM_7BIT
                GSM_EXTENDED_CHARS.matcher(text).matches() -> SmsEncoding.GSM_7BIT_EXTENDED
                else -> SmsEncoding.UNICODE
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error determining SMS encoding: ${text.take(50)}...", e)
            SmsEncoding.UNICODE
        }
    }

    /**
     * Calculate number of SMS parts
     */
    private fun calculateSmsParts(text: String, encoding: SmsEncoding): Int {
        return try {
            val charCount = text.length
            val limit = when (encoding) {
                SmsEncoding.GSM_7BIT -> SMS_SINGLE_LIMIT
                SmsEncoding.GSM_7BIT_EXTENDED -> SMS_SINGLE_LIMIT
                SmsEncoding.UNICODE -> SMS_SINGLE_LIMIT
            }

            if (charCount <= limit) {
                1
            } else {
                val multipartLimit = when (encoding) {
                    SmsEncoding.GSM_7BIT -> SMS_MULTIPART_LIMIT
                    SmsEncoding.GSM_7BIT_EXTENDED -> SMS_MULTIPART_LIMIT
                    SmsEncoding.UNICODE -> SMS_MULTIPART_LIMIT
                }
                ((charCount - limit) / multipartLimit) + 1
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating SMS parts: ${text.take(50)}...", e)
            1
        }
    }

    /**
     * Calculate remaining characters
     */
    private fun calculateRemainingChars(text: String, encoding: SmsEncoding, smsCount: Int): Int {
        return try {
            val charCount = text.length
            val limit = when (encoding) {
                SmsEncoding.GSM_7BIT -> if (smsCount == 1) SMS_SINGLE_LIMIT else SMS_MULTIPART_LIMIT
                SmsEncoding.GSM_7BIT_EXTENDED -> if (smsCount == 1) SMS_SINGLE_LIMIT else SMS_MULTIPART_LIMIT
                SmsEncoding.UNICODE -> if (smsCount == 1) SMS_SINGLE_LIMIT else SMS_MULTIPART_LIMIT
            }

            val totalLimit = limit * smsCount
            maxOf(0, totalLimit - charCount)
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating remaining chars: ${text.take(50)}...", e)
            0
        }
    }

    /**
     * Check if text contains only ASCII characters
     */
    fun isAsciiOnly(text: String): Boolean {
        return try {
            text.all { it.code < 128 }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking ASCII only: ${text.take(50)}...", e)
            false
        }
    }

    /**
     * Check if text contains Unicode characters
     */
    fun containsUnicode(text: String): Boolean {
        return try {
            text.any { it.code > 127 }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking Unicode: ${text.take(50)}...", e)
            false
        }
    }

    /**
     * Escape special characters for SMS
     */
    fun escapeSpecialCharacters(text: String): String {
        return try {
            var escaped = text
            escaped = escaped.replace("\\", "\\\\")
            escaped = escaped.replace("\"", "\\\"")
            escaped = escaped.replace("\'", "\\\'")
            escaped = escaped.replace("\n", "\\n")
            escaped = escaped.replace("\r", "\\r")
            escaped = escaped.replace("\t", "\\t")
            escaped
        } catch (e: Exception) {
            Log.e(TAG, "Error escaping special characters: ${text.take(50)}...", e)
            text
        }
    }

    /**
     * Unescape special characters
     */
    fun unescapeSpecialCharacters(text: String): String {
        return try {
            var unescaped = text
            unescaped = unescaped.replace("\\n", "\n")
            unescaped = unescaped.replace("\\r", "\r")
            unescaped = unescaped.replace("\\t", "\t")
            unescaped = unescaped.replace("\\\"", "\"")
            unescaped = unescaped.replace("\\\'", "\'")
            unescaped = unescaped.replace("\\\\", "\\")
            unescaped
        } catch (e: Exception) {
            Log.e(TAG, "Error unescaping special characters: ${text.take(50)}...", e)
            text
        }
    }

    /**
     * Get text statistics
     */
    fun getTextStatistics(text: String): TextStatistics {
        return try {
            val charCount = text.length
            val wordCount = text.split("\\s+".toRegex()).filter { it.isNotBlank() }.size
            val lineCount = text.split("\n").size
            val smsCount = calculateSmsCount(text)
            val encoding = determineSmsEncoding(text)

            TextStatistics(
                charCount = charCount,
                wordCount = wordCount,
                lineCount = lineCount,
                smsCount = smsCount.smsCount,
                encoding = encoding,
                hasUnicode = containsUnicode(text),
                isAsciiOnly = isAsciiOnly(text)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error getting text statistics: ${text.take(50)}...", e)
            TextStatistics(0, 0, 0, 1, SmsEncoding.UNICODE, false, false)
        }
    }

    /**
     * Check if text is empty or whitespace only
     */
    fun isEmptyOrWhitespace(text: String): Boolean {
        return try {
            text.isBlank()
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if text is empty: ${text.take(50)}...", e)
            true
        }
    }

    /**
     * Normalize whitespace in text
     */
    fun normalizeWhitespace(text: String): String {
        return try {
            text.replace("\\s+".toRegex(), " ").trim()
        } catch (e: Exception) {
            Log.e(TAG, "Error normalizing whitespace: ${text.take(50)}...", e)
            text
        }
    }

    /**
     * Data classes for SMS operations
     */
    data class SmsCountInfo(
        val charCount: Int,
        val smsCount: Int,
        val remainingChars: Int,
        val encoding: SmsEncoding
    )

    data class MessageValidationResult(
        val isValid: Boolean,
        val errorMessage: String,
        val warnings: List<String>
    )

    data class TextStatistics(
        val charCount: Int,
        val wordCount: Int,
        val lineCount: Int,
        val smsCount: Int,
        val encoding: SmsEncoding,
        val hasUnicode: Boolean,
        val isAsciiOnly: Boolean
    )

    enum class SmsEncoding(val value: Int) {
        GSM_7BIT(0),
        GSM_7BIT_EXTENDED(1),
        UNICODE(2)
    }
}
