package com.example.mysmsapp.utils

import android.content.Context
import android.telephony.PhoneNumberUtils
import android.util.Log
import java.util.*
import java.util.regex.Pattern

/**
 * Utility class for phone number operations including formatting, normalization,
 * country code extraction, and validation.
 */
object PhoneNumberUtils {

    private const val TAG = "PhoneNumberUtils"

    // Common country codes for validation
    private val COUNTRY_CODES = mapOf(
        "US" to "+1", "CA" to "+1", "GB" to "+44", "DE" to "+49", "FR" to "+33",
        "IT" to "+39", "ES" to "+34", "AU" to "+61", "JP" to "+81", "CN" to "+86",
        "IN" to "+91", "BR" to "+55", "RU" to "+7", "KR" to "+82", "MX" to "+52"
    )

    // Phone number patterns for validation
    private val PHONE_PATTERNS = mapOf(
        "US" to "^\\+?1?[2-9]\\d{2}[2-9]\\d{2}\\d{4}$",
        "INTERNATIONAL" to "^\\+[1-9]\\d{1,14}$",
        "LOCAL" to "^\\d{7,15}$"
    )

    /**
     * Format phone number for display with proper spacing and formatting
     */
    fun formatPhoneNumberForDisplay(phoneNumber: String, countryCode: String = "US"): String {
        return try {
            if (phoneNumber.isBlank()) return ""

            val normalized = normalizePhoneNumber(phoneNumber)
            when (countryCode) {
                "US", "CA" -> formatUSPhoneNumber(normalized)
                else -> formatInternationalPhoneNumber(normalized)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error formatting phone number: $phoneNumber", e)
            phoneNumber // Return original if formatting fails
        }
    }

    /**
     * Normalize phone number for comparison by removing formatting and standardizing
     */
    fun normalizePhoneNumber(phoneNumber: String): String {
        return try {
            if (phoneNumber.isBlank()) return ""

            // Remove all non-digit characters except +
            val cleaned = phoneNumber.replace(Regex("[^\\d+]"), "")
            
            // Handle different formats
            when {
                cleaned.startsWith("+") -> cleaned
                cleaned.startsWith("1") && cleaned.length == 11 -> "+$cleaned"
                cleaned.length == 10 -> "+1$cleaned" // Assume US number
                else -> "+$cleaned"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error normalizing phone number: $phoneNumber", e)
            phoneNumber
        }
    }

    /**
     * Extract country code from phone number
     */
    fun extractCountryCode(phoneNumber: String): String? {
        return try {
            if (phoneNumber.isBlank()) return null

            val normalized = normalizePhoneNumber(phoneNumber)
            if (!normalized.startsWith("+")) return null

            // Extract country code (1-3 digits after +)
            val countryCode = normalized.substring(1, minOf(4, normalized.length))
            
            // Find matching country code
            COUNTRY_CODES.entries.find { it.value == "+$countryCode" }?.key
        } catch (e: Exception) {
            Log.e(TAG, "Error extracting country code from: $phoneNumber", e)
            null
        }
    }

    /**
     * Validate phone number format
     */
    fun validatePhoneNumber(phoneNumber: String, countryCode: String = "US"): Boolean {
        return try {
            if (phoneNumber.isBlank()) return false

            val normalized = normalizePhoneNumber(phoneNumber)
            
            when {
                countryCode == "US" -> validateUSPhoneNumber(normalized)
                normalized.startsWith("+") -> validateInternationalPhoneNumber(normalized)
                else -> validateLocalPhoneNumber(normalized)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error validating phone number: $phoneNumber", e)
            false
        }
    }

    /**
     * Compare two phone numbers for equality (ignoring formatting)
     */
    fun arePhoneNumbersEqual(phone1: String, phone2: String): Boolean {
        return try {
            if (phone1.isBlank() || phone2.isBlank()) return false
            
            val normalized1 = normalizePhoneNumber(phone1)
            val normalized2 = normalizePhoneNumber(phone2)
            
            normalized1 == normalized2
        } catch (e: Exception) {
            Log.e(TAG, "Error comparing phone numbers: $phone1 vs $phone2", e)
            false
        }
    }

    /**
     * Get display name for phone number (e.g., "John Doe" or formatted number)
     */
    fun getDisplayName(context: Context, phoneNumber: String): String {
        return try {
            if (phoneNumber.isBlank()) return "Unknown"

            // Try to get contact name first
            val contactName = ContactHelper.getContactNameByPhone(context, phoneNumber)
            if (contactName.isNotEmpty()) {
                return contactName
            }

            // Fallback to formatted phone number
            formatPhoneNumberForDisplay(phoneNumber)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting display name for: $phoneNumber", e)
            phoneNumber
        }
    }

    /**
     * Format US phone number (XXX) XXX-XXXX
     */
    private fun formatUSPhoneNumber(phoneNumber: String): String {
        return try {
            val digits = phoneNumber.replace(Regex("[^\\d]"), "")
            when (digits.length) {
                10 -> "(${digits.substring(0, 3)}) ${digits.substring(3, 6)}-${digits.substring(6)}"
                11 -> if (digits.startsWith("1")) {
                    "(${digits.substring(1, 4)}) ${digits.substring(4, 7)}-${digits.substring(7)}"
                } else {
                    phoneNumber
                }
                else -> phoneNumber
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error formatting US phone number: $phoneNumber", e)
            phoneNumber
        }
    }

    /**
     * Format international phone number
     */
    private fun formatInternationalPhoneNumber(phoneNumber: String): String {
        return try {
            if (!phoneNumber.startsWith("+")) return phoneNumber
            
            val digits = phoneNumber.substring(1)
            when (digits.length) {
                in 7..15 -> {
                    val countryCode = digits.substring(0, minOf(3, digits.length - 7))
                    val number = digits.substring(countryCode.length)
                    "+$countryCode ${formatNumberWithSpaces(number)}"
                }
                else -> phoneNumber
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error formatting international phone number: $phoneNumber", e)
            phoneNumber
        }
    }

    /**
     * Add spaces to number for better readability
     */
    private fun formatNumberWithSpaces(number: String): String {
        return try {
            when (number.length) {
                in 7..10 -> {
                    val groups = mutableListOf<String>()
                    var remaining = number
                    
                    while (remaining.length > 3) {
                        groups.add(0, remaining.takeLast(3))
                        remaining = remaining.dropLast(3)
                    }
                    if (remaining.isNotEmpty()) {
                        groups.add(0, remaining)
                    }
                    
                    groups.joinToString(" ")
                }
                else -> number
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error formatting number with spaces: $number", e)
            number
        }
    }

    /**
     * Validate US phone number
     */
    private fun validateUSPhoneNumber(phoneNumber: String): Boolean {
        return try {
            val digits = phoneNumber.replace(Regex("[^\\d]"), "")
            val pattern = PHONE_PATTERNS["US"] ?: return false
            Pattern.matches(pattern, digits)
        } catch (e: Exception) {
            Log.e(TAG, "Error validating US phone number: $phoneNumber", e)
            false
        }
    }

    /**
     * Validate international phone number
     */
    private fun validateInternationalPhoneNumber(phoneNumber: String): Boolean {
        return try {
            if (!phoneNumber.startsWith("+")) return false
            val pattern = PHONE_PATTERNS["INTERNATIONAL"] ?: return false
            Pattern.matches(pattern, phoneNumber)
        } catch (e: Exception) {
            Log.e(TAG, "Error validating international phone number: $phoneNumber", e)
            false
        }
    }

    /**
     * Validate local phone number
     */
    private fun validateLocalPhoneNumber(phoneNumber: String): Boolean {
        return try {
            val digits = phoneNumber.replace(Regex("[^\\d]"), "")
            val pattern = PHONE_PATTERNS["LOCAL"] ?: return false
            Pattern.matches(pattern, digits)
        } catch (e: Exception) {
            Log.e(TAG, "Error validating local phone number: $phoneNumber", e)
            false
        }
    }

    /**
     * Get country code for a phone number
     */
    fun getCountryCodeForNumber(phoneNumber: String): String? {
        return try {
            val normalized = normalizePhoneNumber(phoneNumber)
            if (!normalized.startsWith("+")) return null
            
            val countryCode = normalized.substring(1, minOf(4, normalized.length))
            COUNTRY_CODES.entries.find { it.value == "+$countryCode" }?.key
        } catch (e: Exception) {
            Log.e(TAG, "Error getting country code for: $phoneNumber", e)
            null
        }
    }

    /**
     * Check if phone number is a valid format
     */
    fun isValidPhoneNumber(phoneNumber: String): Boolean {
        return try {
            if (phoneNumber.isBlank()) return false
            
            val normalized = normalizePhoneNumber(phoneNumber)
            val countryCode = getCountryCodeForNumber(normalized)
            
            when (countryCode) {
                "US", "CA" -> validateUSPhoneNumber(normalized)
                else -> validateInternationalPhoneNumber(normalized) || validateLocalPhoneNumber(normalized)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if phone number is valid: $phoneNumber", e)
            false
        }
    }

    /**
     * Get phone number type (mobile, landline, etc.)
     */
    fun getPhoneNumberType(phoneNumber: String): String {
        return try {
            val normalized = normalizePhoneNumber(phoneNumber)
            val countryCode = getCountryCodeForNumber(normalized)
            
            when (countryCode) {
                "US" -> getUSPhoneNumberType(normalized)
                else -> "unknown"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting phone number type for: $phoneNumber", e)
            "unknown"
        }
    }

    /**
     * Determine US phone number type
     */
    private fun getUSPhoneNumberType(phoneNumber: String): String {
        return try {
            val digits = phoneNumber.replace(Regex("[^\\d]"), "")
            if (digits.length == 11 && digits.startsWith("1")) {
                val areaCode = digits.substring(1, 4)
                val exchange = digits.substring(4, 7)
                
                when {
                    areaCode.startsWith("2") || areaCode.startsWith("3") || areaCode.startsWith("4") ||
                    areaCode.startsWith("5") || areaCode.startsWith("6") || areaCode.startsWith("7") ||
                    areaCode.startsWith("8") || areaCode.startsWith("9") -> "landline"
                    else -> "mobile"
                }
            } else {
                "unknown"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting US phone number type: $phoneNumber", e)
            "unknown"
        }
    }
}
