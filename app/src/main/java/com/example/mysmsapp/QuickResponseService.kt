package com.example.mysmsapp

import android.app.IntentService
import android.content.Intent
import android.util.Log

/**
 * Service to handle quick response messages from notifications
 * Required for SMS apps to appear in the default SMS app list
 */
class QuickResponseService : IntentService("QuickResponseService") {

    companion object {
        private const val TAG = "QuickResponseService"
        private const val ACTION_RESPOND_VIA_MESSAGE = "android.intent.action.RESPOND_VIA_MESSAGE"
    }

    override fun onHandleIntent(intent: Intent?) {
        Log.i(TAG, "QuickResponseService received intent: ${intent?.action}")
        
        if (intent?.action == ACTION_RESPOND_VIA_MESSAGE) {
            val message = intent?.getStringExtra(Intent.EXTRA_TEXT)
            val uri = intent?.data
            
            Log.i(TAG, "Quick response message: $message")
            Log.i(TAG, "Quick response URI: $uri")
            
            // Handle the quick response
            // In a full implementation, you would send the message here
            // For now, just log it
            Log.i(TAG, "Quick response handled successfully")
        }
    }
}
