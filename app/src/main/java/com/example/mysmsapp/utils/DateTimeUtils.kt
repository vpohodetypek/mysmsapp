package com.example.mysmsapp.utils

import android.content.Context
import android.util.Log
import java.text.SimpleDateFormat
import java.util.*

/**
 * Utility class for date and time operations including formatting, timezone handling,
 * and relative time display for SMS messages.
 */
object DateTimeUtils {

    private const val TAG = "DateTimeUtils"

    // Date format patterns
    private const val FORMAT_FULL_DATE = "EEEE, MMMM d, yyyy"
    private const val FORMAT_DATE = "MMM d, yyyy"
    private const val FORMAT_TIME_12H = "h:mm a"
    private const val FORMAT_TIME_24H = "HH:mm"
    private const val FORMAT_DATETIME = "MMM d, yyyy h:mm a"
    private const val FORMAT_TIMESTAMP = "yyyy-MM-dd HH:mm:ss"
    private const val FORMAT_TIME_ONLY = "h:mm a"
    private const val FORMAT_DATE_ONLY = "MMM d"

    // Time constants
    private const val MILLIS_PER_SECOND = 1000L
    private const val MILLIS_PER_MINUTE = 60 * MILLIS_PER_SECOND
    private const val MILLIS_PER_HOUR = 60 * MILLIS_PER_MINUTE
    private const val MILLIS_PER_DAY = 24 * MILLIS_PER_HOUR
    private const val MILLIS_PER_WEEK = 7 * MILLIS_PER_DAY

    /**
     * Format message timestamp for display (Just now, 5m ago, Yesterday, date)
     */
    fun formatMessageTimestamp(timestamp: Long, context: Context): String {
        return try {
            if (timestamp <= 0) return "Unknown"

            val now = System.currentTimeMillis()
            val timeDiff = now - timestamp

            when {
                timeDiff < MILLIS_PER_MINUTE -> "Just now"
                timeDiff < MILLIS_PER_HOUR -> formatMinutesAgo(timeDiff)
                timeDiff < MILLIS_PER_DAY -> formatHoursAgo(timeDiff)
                timeDiff < 2 * MILLIS_PER_DAY -> "Yesterday"
                timeDiff < MILLIS_PER_WEEK -> formatDaysAgo(timeDiff)
                else -> formatDate(timestamp)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error formatting message timestamp: $timestamp", e)
            formatDate(timestamp)
        }
    }

    /**
     * Format timestamp to readable format with timezone consideration
     */
    fun formatTimestamp(timestamp: Long, format: String = FORMAT_DATETIME): String {
        return try {
            if (timestamp <= 0) return "Unknown"

            val date = Date(timestamp)
            val formatter = SimpleDateFormat(format, Locale.getDefault())
            formatter.timeZone = TimeZone.getDefault()
            formatter.format(date)
        } catch (e: Exception) {
            Log.e(TAG, "Error formatting timestamp: $timestamp", e)
            "Unknown"
        }
    }

    /**
     * Format timestamp for conversation list (shows relative time)
     */
    fun formatConversationTimestamp(timestamp: Long): String {
        return try {
            if (timestamp <= 0) return ""

            val now = System.currentTimeMillis()
            val timeDiff = now - timestamp

            when {
                timeDiff < MILLIS_PER_DAY -> formatTime(timestamp)
                timeDiff < 2 * MILLIS_PER_DAY -> "Yesterday"
                timeDiff < MILLIS_PER_WEEK -> formatDayOfWeek(timestamp)
                else -> formatDateOnly(timestamp)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error formatting conversation timestamp: $timestamp", e)
            formatDateOnly(timestamp)
        }
    }

    /**
     * Format timestamp for message thread (shows full date/time)
     */
    fun formatMessageThreadTimestamp(timestamp: Long): String {
        return try {
            if (timestamp <= 0) return ""

            val now = System.currentTimeMillis()
            val timeDiff = now - timestamp

            when {
                timeDiff < MILLIS_PER_DAY -> formatTime(timestamp)
                timeDiff < 2 * MILLIS_PER_DAY -> "Yesterday at ${formatTime(timestamp)}"
                timeDiff < MILLIS_PER_WEEK -> "${formatDayOfWeek(timestamp)} at ${formatTime(timestamp)}"
                else -> formatFullDate(timestamp)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error formatting message thread timestamp: $timestamp", e)
            formatFullDate(timestamp)
        }
    }

    /**
     * Handle timezone differences between sender and receiver
     */
    fun adjustForTimezone(timestamp: Long, senderTimezone: String? = null): Long {
        return try {
            if (timestamp <= 0) return timestamp

            // For now, return the timestamp as-is
            // In a real implementation, you would adjust based on sender's timezone
            timestamp
        } catch (e: Exception) {
            Log.e(TAG, "Error adjusting timestamp for timezone: $timestamp", e)
            timestamp
        }
    }

    /**
     * Get current timestamp in milliseconds
     */
    fun getCurrentTimestamp(): Long {
        return System.currentTimeMillis()
    }

    /**
     * Check if timestamp is today
     */
    fun isToday(timestamp: Long): Boolean {
        return try {
            if (timestamp <= 0) return false

            val now = System.currentTimeMillis()
            val today = Calendar.getInstance()
            val messageDate = Calendar.getInstance()
            
            today.timeInMillis = now
            messageDate.timeInMillis = timestamp
            
            today.get(Calendar.YEAR) == messageDate.get(Calendar.YEAR) &&
            today.get(Calendar.DAY_OF_YEAR) == messageDate.get(Calendar.DAY_OF_YEAR)
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if timestamp is today: $timestamp", e)
            false
        }
    }

    /**
     * Check if timestamp is yesterday
     */
    fun isYesterday(timestamp: Long): Boolean {
        return try {
            if (timestamp <= 0) return false

            val now = System.currentTimeMillis()
            val yesterday = now - MILLIS_PER_DAY
            val timeDiff = now - timestamp

            timeDiff >= MILLIS_PER_DAY && timeDiff < 2 * MILLIS_PER_DAY
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if timestamp is yesterday: $timestamp", e)
            false
        }
    }

    /**
     * Format minutes ago
     */
    private fun formatMinutesAgo(timeDiff: Long): String {
        val minutes = (timeDiff / MILLIS_PER_MINUTE).toInt()
        return when (minutes) {
            1 -> "1m ago"
            else -> "${minutes}m ago"
        }
    }

    /**
     * Format hours ago
     */
    private fun formatHoursAgo(timeDiff: Long): String {
        val hours = (timeDiff / MILLIS_PER_HOUR).toInt()
        return when (hours) {
            1 -> "1h ago"
            else -> "${hours}h ago"
        }
    }

    /**
     * Format days ago
     */
    private fun formatDaysAgo(timeDiff: Long): String {
        val days = (timeDiff / MILLIS_PER_DAY).toInt()
        return when (days) {
            1 -> "1d ago"
            else -> "${days}d ago"
        }
    }

    /**
     * Format time only (12h format)
     */
    private fun formatTime(timestamp: Long): String {
        return formatTimestamp(timestamp, FORMAT_TIME_12H)
    }

    /**
     * Format date only
     */
    private fun formatDateOnly(timestamp: Long): String {
        return formatTimestamp(timestamp, FORMAT_DATE_ONLY)
    }

    /**
     * Format full date
     */
    private fun formatFullDate(timestamp: Long): String {
        return formatTimestamp(timestamp, FORMAT_FULL_DATE)
    }

    /**
     * Format day of week
     */
    private fun formatDayOfWeek(timestamp: Long): String {
        return try {
            val date = Date(timestamp)
            val formatter = SimpleDateFormat("EEEE", Locale.getDefault())
            formatter.format(date)
        } catch (e: Exception) {
            Log.e(TAG, "Error formatting day of week: $timestamp", e)
            formatDateOnly(timestamp)
        }
    }

    /**
     * Format date
     */
    private fun formatDate(timestamp: Long): String {
        return formatTimestamp(timestamp, FORMAT_DATE)
    }

    /**
     * Get relative time string (e.g., "2 hours ago", "3 days ago")
     */
    fun getRelativeTimeString(timestamp: Long): String {
        return try {
            if (timestamp <= 0) return "Unknown"

            val now = System.currentTimeMillis()
            val timeDiff = now - timestamp

            when {
                timeDiff < MILLIS_PER_MINUTE -> "Just now"
                timeDiff < MILLIS_PER_HOUR -> {
                    val minutes = (timeDiff / MILLIS_PER_MINUTE).toInt()
                    if (minutes == 1) "1 minute ago" else "$minutes minutes ago"
                }
                timeDiff < MILLIS_PER_DAY -> {
                    val hours = (timeDiff / MILLIS_PER_HOUR).toInt()
                    if (hours == 1) "1 hour ago" else "$hours hours ago"
                }
                timeDiff < MILLIS_PER_WEEK -> {
                    val days = (timeDiff / MILLIS_PER_DAY).toInt()
                    if (days == 1) "1 day ago" else "$days days ago"
                }
                else -> {
                    val weeks = (timeDiff / MILLIS_PER_WEEK).toInt()
                    if (weeks == 1) "1 week ago" else "$weeks weeks ago"
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting relative time string: $timestamp", e)
            "Unknown"
        }
    }

    /**
     * Parse date string to timestamp
     */
    fun parseDateString(dateString: String, format: String = FORMAT_DATETIME): Long {
        return try {
            if (dateString.isBlank()) return 0L

            val formatter = SimpleDateFormat(format, Locale.getDefault())
            formatter.timeZone = TimeZone.getDefault()
            formatter.parse(dateString)?.time ?: 0L
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing date string: $dateString", e)
            0L
        }
    }

    /**
     * Get timezone offset in hours
     */
    fun getTimezoneOffset(): Int {
        return try {
            val timezone = TimeZone.getDefault()
            timezone.getOffset(System.currentTimeMillis()) / (1000 * 60 * 60)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting timezone offset", e)
            0
        }
    }

    /**
     * Check if two timestamps are on the same day
     */
    fun isSameDay(timestamp1: Long, timestamp2: Long): Boolean {
        return try {
            if (timestamp1 <= 0 || timestamp2 <= 0) return false

            val date1 = Date(timestamp1)
            val date2 = Date(timestamp2)
            val formatter = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
            
            formatter.format(date1) == formatter.format(date2)
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if timestamps are same day: $timestamp1, $timestamp2", e)
            false
        }
    }

    /**
     * Get start of day timestamp
     */
    fun getStartOfDay(timestamp: Long): Long {
        return try {
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = timestamp
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            calendar.timeInMillis
        } catch (e: Exception) {
            Log.e(TAG, "Error getting start of day: $timestamp", e)
            timestamp
        }
    }

    /**
     * Get end of day timestamp
     */
    fun getEndOfDay(timestamp: Long): Long {
        return try {
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = timestamp
            calendar.set(Calendar.HOUR_OF_DAY, 23)
            calendar.set(Calendar.MINUTE, 59)
            calendar.set(Calendar.SECOND, 59)
            calendar.set(Calendar.MILLISECOND, 999)
            calendar.timeInMillis
        } catch (e: Exception) {
            Log.e(TAG, "Error getting end of day: $timestamp", e)
            timestamp
        }
    }

    /**
     * Format timestamp for database storage
     */
    fun formatForDatabase(timestamp: Long): String {
        return formatTimestamp(timestamp, FORMAT_TIMESTAMP)
    }

    /**
     * Get current time in readable format
     */
    fun getCurrentTimeString(): String {
        return formatTime(getCurrentTimestamp())
    }

    /**
     * Get current date in readable format
     */
    fun getCurrentDateString(): String {
        return formatDate(getCurrentTimestamp())
    }
}
