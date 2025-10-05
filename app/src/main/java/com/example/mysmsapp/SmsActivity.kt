package com.example.mysmsapp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity

/**
 * Activity that handles SMS/MMS intents
 * This activity is required for the app to appear in the "Default SMS app" list
 */
class SmsActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "SmsActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        Log.i(TAG, "SmsActivity created with intent: ${intent.action}")
        
        // Handle different SMS intents
        when (intent.action) {
            Intent.ACTION_SENDTO -> handleSendToIntent()
            Intent.ACTION_SEND -> handleSendIntent()
            Intent.ACTION_VIEW -> handleViewIntent()
            else -> {
                Log.w(TAG, "Unknown intent action: ${intent.action}")
                // Default to main activity
                startMainActivity()
            }
        }
    }

    private fun handleSendToIntent() {
        Log.i(TAG, "Handling SENDTO intent")
        
        val uri = intent.data
        if (uri != null) {
            val phoneNumber = when (uri.scheme) {
                "sms", "smsto" -> uri.schemeSpecificPart
                "mms", "mmsto" -> uri.schemeSpecificPart
                else -> null
            }
            
            if (phoneNumber != null) {
                Log.i(TAG, "Opening compose for number: $phoneNumber")
                // Navigate to compose screen with the phone number
                startComposeActivity(phoneNumber)
            } else {
                Log.w(TAG, "No phone number found in URI: $uri")
                startMainActivity()
            }
        } else {
            Log.w(TAG, "No URI found in SENDTO intent")
            startMainActivity()
        }
    }

    private fun handleSendIntent() {
        Log.i(TAG, "Handling SEND intent")
        
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        if (text != null) {
            Log.i(TAG, "Opening compose with text: $text")
            startComposeActivity(null, text)
        } else {
            startMainActivity()
        }
    }

    private fun handleViewIntent() {
        Log.i(TAG, "Handling VIEW intent")
        
        val uri = intent.data
        if (uri != null) {
            Log.i(TAG, "Opening view for URI: $uri")
            // For now, just go to main activity
            // In a full implementation, you might want to open a specific conversation
            startMainActivity()
        } else {
            startMainActivity()
        }
    }

    private fun startComposeActivity(phoneNumber: String? = null, text: String? = null) {
        // For now, just start the main activity
        // In a full implementation, you would navigate to a compose screen
        Log.i(TAG, "Starting compose activity with number: $phoneNumber, text: $text")
        startMainActivity()
    }

    private fun startMainActivity() {
        Log.i(TAG, "Starting main activity")
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
