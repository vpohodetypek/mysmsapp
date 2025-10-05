package com.example.mysmsapp.data.repository

import android.content.ContentResolver
import android.provider.ContactsContract
import com.example.mysmsapp.data.AppDatabase
import com.example.mysmsapp.data.entity.Contact
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ContactRepository(
    private val db: AppDatabase,
    private val contentResolver: ContentResolver,
    private val io: CoroutineDispatcher = Dispatchers.IO
) {
    fun getContactByPhone(phoneNumber: String): Flow<Contact?> =
        db.contactDao().observeByPhoneNumber(phoneNumber)

    fun getAllContacts(): Flow<List<Contact>> =
        db.contactDao().observeAll()

    suspend fun updateContact(contact: Contact) = withContext(io) {
        db.contactDao().update(contact)
    }

    suspend fun syncContactsFromDevice() = withContext(io) {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI
        )
        val cursor = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            null
        )
        cursor?.use {
            val idIdx = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val numberIdx = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val nameIdx = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val photoIdx = it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
            while (it.moveToNext()) {
                val id = it.getLong(idIdx)
                val number = it.getString(numberIdx)
                val name = it.getString(nameIdx) ?: ""
                val photoUri = it.getString(photoIdx)
                val contact = Contact(
                    id = id,
                    phoneNumber = number,
                    displayName = name,
                    photoUri = photoUri,
                    lastUpdated = System.currentTimeMillis()
                )
                db.contactDao().insert(contact)
            }
        }
    }
}


