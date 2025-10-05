package com.example.mysmsapp.utils

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.util.LruCache
import com.example.mysmsapp.error.ContactError
import com.example.mysmsapp.error.ContactErrorType
import com.example.mysmsapp.error.ErrorHandler
import com.example.mysmsapp.utils.LoggingUtils
import java.io.InputStream

/**
 * Utility class for contact operations including querying contacts from device,
 * getting contact photos, name lookup by phone number, and caching contact information.
 */
object ContactHelper {

    private const val CACHE_SIZE = 100 // Maximum number of contacts to cache

    // Contact cache for performance
    private val contactCache = LruCache<String, ContactInfo>(CACHE_SIZE)
    private val photoCache = LruCache<String, Bitmap>(50) // Smaller cache for photos

    /**
     * Data class to hold contact information
     */
    data class ContactInfo(
        val id: String,
        val name: String,
        val phoneNumber: String,
        val photoUri: String? = null,
        val hasPhoto: Boolean = false
    )

    /**
     * Get contact name by phone number with error handling
     */
    fun getContactNameByPhone(context: Context, phoneNumber: String): String {
        return try {
            if (phoneNumber.isBlank()) {
                LoggingUtils.Contacts.w("Empty phone number provided")
                return "Unknown"
            }

            // Check cache first
            val cachedContact = contactCache.get(phoneNumber)
            if (cachedContact != null) {
                LoggingUtils.Contacts.d("Contact found in cache for $phoneNumber")
                return cachedContact.name
            }

            // Query database
            val contactInfo = queryContactByPhone(context, phoneNumber)
            if (contactInfo != null) {
                // Cache the result
                contactCache.put(phoneNumber, contactInfo)
                LoggingUtils.Contacts.d("Contact found in database for $phoneNumber: ${contactInfo.name}")
                contactInfo.name
            } else {
                LoggingUtils.Contacts.d("No contact found for $phoneNumber")
                "Unknown"
            }
        } catch (e: SecurityException) {
            LoggingUtils.Contacts.e("Permission denied accessing contacts for $phoneNumber", e)
            ErrorHandler.handleContactError(context, ContactError(
                message = "Permission denied accessing contacts",
                type = ContactErrorType.CONTACT_ACCESS_DENIED,
                cause = e
            ))
            "Unknown"
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error getting contact name for phone: $phoneNumber", e)
            ErrorHandler.handleContactError(context, ContactError(
                message = "Error getting contact name: ${e.message}",
                type = ContactErrorType.CONTACT_NOT_FOUND,
                cause = e
            ))
            "Unknown"
        }
    }

    /**
     * Get contact photo by phone number with error handling
     */
    fun getContactPhotoByPhone(context: Context, phoneNumber: String): Bitmap? {
        return try {
            if (phoneNumber.isBlank()) {
                LoggingUtils.Contacts.w("Empty phone number provided for photo lookup")
                return null
            }

            // Check photo cache first
            val cachedPhoto = photoCache.get(phoneNumber)
            if (cachedPhoto != null) {
                LoggingUtils.Contacts.d("Contact photo found in cache for $phoneNumber")
                return cachedPhoto
            }

            // Get contact info
            val contactInfo = getContactInfoByPhone(context, phoneNumber)
            if (contactInfo?.hasPhoto == true && contactInfo.photoUri != null) {
                val photo = loadContactPhoto(context, contactInfo.photoUri)
                if (photo != null) {
                    // Cache the photo
                    photoCache.put(phoneNumber, photo)
                    LoggingUtils.Contacts.d("Contact photo loaded and cached for $phoneNumber")
                }
                photo
            } else {
                LoggingUtils.Contacts.d("No photo available for contact $phoneNumber")
                null
            }
        } catch (e: SecurityException) {
            LoggingUtils.Contacts.e("Permission denied accessing contact photo for $phoneNumber", e)
            ErrorHandler.handleContactError(context, ContactError(
                message = "Permission denied accessing contact photo",
                type = ContactErrorType.CONTACT_ACCESS_DENIED,
                cause = e
            ))
            null
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error getting contact photo for phone: $phoneNumber", e)
            ErrorHandler.handleContactError(context, ContactError(
                message = "Error getting contact photo: ${e.message}",
                type = ContactErrorType.CONTACT_NOT_FOUND,
                cause = e
            ))
            null
        }
    }

    /**
     * Get complete contact information by phone number
     */
    fun getContactInfoByPhone(context: Context, phoneNumber: String): ContactInfo? {
        return try {
            if (phoneNumber.isBlank()) return null

            // Check cache first
            val cachedContact = contactCache.get(phoneNumber)
            if (cachedContact != null) {
                return cachedContact
            }

            // Query database
            val contactInfo = queryContactByPhone(context, phoneNumber)
            if (contactInfo != null) {
                // Cache the result
                contactCache.put(phoneNumber, contactInfo)
            }
            contactInfo
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error getting contact info for phone: $phoneNumber", e)
            null
        }
    }

    /**
     * Query contact by phone number from database
     */
    private fun queryContactByPhone(context: Context, phoneNumber: String): ContactInfo? {
        var cursor: Cursor? = null
        return try {
            val contentResolver = context.contentResolver
            val normalizedPhone = PhoneNumberUtils.normalizePhoneNumber(phoneNumber)
            
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Photo.PHOTO_URI
            )
            
            val selection = "${ContactsContract.CommonDataKinds.Phone.NUMBER} = ?"
            val selectionArgs = arrayOf(phoneNumber)
            
            cursor = contentResolver.query(uri, projection, selection, selectionArgs, null)
            
            if (cursor != null && cursor.moveToFirst()) {
                val contactId = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME))
                val number = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
                val photoUri = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Photo.PHOTO_URI))
                
                ContactInfo(
                    id = contactId,
                    name = name ?: "Unknown",
                    phoneNumber = number ?: phoneNumber,
                    photoUri = photoUri,
                    hasPhoto = !photoUri.isNullOrBlank()
                )
            } else {
                null
            }
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error querying contact by phone: $phoneNumber", e)
            null
        } finally {
            cursor?.close()
        }
    }

    /**
     * Load contact photo from URI
     */
    private fun loadContactPhoto(context: Context, photoUri: String): Bitmap? {
        var inputStream: InputStream? = null
        return try {
            if (photoUri.isBlank()) return null

            val uri = Uri.parse(photoUri)
            inputStream = context.contentResolver.openInputStream(uri)
            
            if (inputStream != null) {
                BitmapFactory.decodeStream(inputStream)
            } else {
                null
            }
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error loading contact photo: $photoUri", e)
            null
        } finally {
            inputStream?.close()
        }
    }

    /**
     * Get all contacts from device
     */
    fun getAllContacts(context: Context): List<ContactInfo> {
        val contacts = mutableListOf<ContactInfo>()
        var cursor: Cursor? = null
        
        return try {
            val contentResolver = context.contentResolver
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Photo.PHOTO_URI
            )
            
            val selection = "${ContactsContract.CommonDataKinds.Phone.HAS_PHONE_NUMBER} = ?"
            val selectionArgs = arrayOf("1")
            
            cursor = contentResolver.query(
                uri, 
                projection, 
                selection, 
                selectionArgs, 
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )
            
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    val contactId = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID))
                    val name = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME))
                    val number = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
                    val photoUri = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Photo.PHOTO_URI))
                    
                    val contactInfo = ContactInfo(
                        id = contactId,
                        name = name ?: "Unknown",
                        phoneNumber = number ?: "",
                        photoUri = photoUri,
                        hasPhoto = !photoUri.isNullOrBlank()
                    )
                    
                    contacts.add(contactInfo)
                }
            }
            
            contacts
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error getting all contacts", e)
            emptyList()
        } finally {
            cursor?.close()
        }
    }

    /**
     * Search contacts by name or phone number
     */
    fun searchContacts(context: Context, query: String): List<ContactInfo> {
        val contacts = mutableListOf<ContactInfo>()
        var cursor: Cursor? = null
        
        return try {
            if (query.isBlank()) return emptyList()

            val contentResolver = context.contentResolver
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Photo.PHOTO_URI
            )
            
            val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
            val selectionArgs = arrayOf("%$query%", "%$query%")
            
            cursor = contentResolver.query(
                uri, 
                projection, 
                selection, 
                selectionArgs, 
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )
            
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    val contactId = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID))
                    val name = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME))
                    val number = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
                    val photoUri = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Photo.PHOTO_URI))
                    
                    val contactInfo = ContactInfo(
                        id = contactId,
                        name = name ?: "Unknown",
                        phoneNumber = number ?: "",
                        photoUri = photoUri,
                        hasPhoto = !photoUri.isNullOrBlank()
                    )
                    
                    contacts.add(contactInfo)
                }
            }
            
            contacts
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error searching contacts: $query", e)
            emptyList()
        } finally {
            cursor?.close()
        }
    }

    /**
     * Get contact photo URI by phone number
     */
    fun getContactPhotoUri(context: Context, phoneNumber: String): String? {
        return try {
            if (phoneNumber.isBlank()) return null

            val contactInfo = getContactInfoByPhone(context, phoneNumber)
            contactInfo?.photoUri
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error getting contact photo URI for phone: $phoneNumber", e)
            null
        }
    }

    /**
     * Check if contact exists for phone number
     */
    fun contactExists(context: Context, phoneNumber: String): Boolean {
        return try {
            if (phoneNumber.isBlank()) return false

            val contactInfo = getContactInfoByPhone(context, phoneNumber)
            contactInfo != null
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error checking if contact exists for phone: $phoneNumber", e)
            false
        }
    }

    /**
     * Get contact display name (name or phone number)
     */
    fun getContactDisplayName(context: Context, phoneNumber: String): String {
        return try {
            if (phoneNumber.isBlank()) return "Unknown"

            val contactInfo = getContactInfoByPhone(context, phoneNumber)
            if (contactInfo != null && contactInfo.name != "Unknown") {
                contactInfo.name
            } else {
                PhoneNumberUtils.formatPhoneNumberForDisplay(phoneNumber)
            }
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error getting contact display name for phone: $phoneNumber", e)
            phoneNumber
        }
    }

    /**
     * Clear contact cache
     */
    fun clearCache() {
        try {
            contactCache.evictAll()
            photoCache.evictAll()
            LoggingUtils.Contacts.d("Contact cache cleared")
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error clearing contact cache", e)
        }
    }

    /**
     * Get cache statistics
     */
    fun getCacheStats(): Map<String, Int> {
        return try {
            mapOf(
                "contact_cache_size" to contactCache.size(),
                "contact_cache_max_size" to contactCache.maxSize(),
                "photo_cache_size" to photoCache.size(),
                "photo_cache_max_size" to photoCache.maxSize()
            )
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error getting cache stats", e)
            emptyMap()
        }
    }

    /**
     * Preload contacts for better performance
     */
    fun preloadContacts(context: Context, limit: Int = 50) {
        try {
            val contacts = getAllContacts(context).take(limit)
            contacts.forEach { contact ->
                contactCache.put(contact.phoneNumber, contact)
            }
            LoggingUtils.Contacts.d("Preloaded ${contacts.size} contacts")
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error preloading contacts", e)
        }
    }

    /**
     * Get contact by ID
     */
    fun getContactById(context: Context, contactId: String): ContactInfo? {
        var cursor: Cursor? = null
        return try {
            if (contactId.isBlank()) return null

            val contentResolver = context.contentResolver
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Photo.PHOTO_URI
            )
            
            val selection = "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?"
            val selectionArgs = arrayOf(contactId)
            
            cursor = contentResolver.query(uri, projection, selection, selectionArgs, null)
            
            if (cursor != null && cursor.moveToFirst()) {
                val name = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME))
                val number = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
                val photoUri = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Photo.PHOTO_URI))
                
                ContactInfo(
                    id = contactId,
                    name = name ?: "Unknown",
                    phoneNumber = number ?: "",
                    photoUri = photoUri,
                    hasPhoto = !photoUri.isNullOrBlank()
                )
            } else {
                null
            }
        } catch (e: Exception) {
            LoggingUtils.Contacts.e("Error getting contact by ID: $contactId", e)
            null
        } finally {
            cursor?.close()
        }
    }
}
