package com.example.mysmsapp.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.graphics.drawable.IconCompat
import com.example.mysmsapp.MainActivity
import com.example.mysmsapp.R
import com.example.mysmsapp.data.entity.Conversation
import com.example.mysmsapp.data.entity.Message

object NotificationHelper {
    private const val CHANNEL_MESSAGES = "messages"
    private const val CHANNEL_ERRORS = "errors"
    private const val GROUP_MESSAGES = "group_messages"
    private const val KEY_QUICK_REPLY = "key_quick_reply"
    private const val ACTION_MARK_READ = "action_mark_read"
    private const val ACTION_QUICK_REPLY = "action_quick_reply"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            
            // Messages channel
            if (manager?.getNotificationChannel(CHANNEL_MESSAGES) == null) {
                val messagesChannel = NotificationChannel(
                    CHANNEL_MESSAGES,
                    "Messages",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Incoming SMS messages"
                    enableLights(true)
                    lightColor = Color.BLUE
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 250, 250, 250)
                    setSound(
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
                manager.createNotificationChannel(messagesChannel)
            }

            // Errors channel
            if (manager?.getNotificationChannel(CHANNEL_ERRORS) == null) {
                val errorsChannel = NotificationChannel(
                    CHANNEL_ERRORS,
                    "Errors",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "SMS sending errors and system notifications"
                    enableLights(false)
                    enableVibration(false)
                }
                manager.createNotificationChannel(errorsChannel)
            }
        }
    }

    fun showIncomingMessage(context: Context, conversation: Conversation, message: Message) {
        ensureChannels(context)
        
        val conversationId = conversation.threadId.toInt()
        val senderName = conversation.recipients.takeIf { it.isNotBlank() } ?: "Unknown"
        
        // Create conversation intent
        val conversationIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("threadId", conversation.threadId)
            putExtra("address", conversation.recipients)
        }
        val conversationPendingIntent = PendingIntent.getActivity(
            context, conversationId, conversationIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        // Mark as read action
        val markReadIntent = Intent(context, NotificationReceiver::class.java).apply {
            action = ACTION_MARK_READ
            putExtra("threadId", conversation.threadId)
        }
        val markReadPendingIntent = PendingIntent.getBroadcast(
            context, conversationId + 1000, markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        // Quick reply action
        val quickReplyIntent = Intent(context, NotificationReceiver::class.java).apply {
            action = ACTION_QUICK_REPLY
            putExtra("threadId", conversation.threadId)
            putExtra("address", conversation.recipients)
        }
        val quickReplyPendingIntent = PendingIntent.getBroadcast(
            context, conversationId + 2000, quickReplyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        // Remote input for quick reply
        val remoteInput = RemoteInput.Builder(KEY_QUICK_REPLY)
            .setLabel("Reply")
            .build()

        // Quick reply action
        val quickReplyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_launcher_foreground,
            "Reply",
            quickReplyPendingIntent
        ).addRemoteInput(remoteInput).build()

        // Mark as read action
        val markReadAction = NotificationCompat.Action.Builder(
            R.drawable.ic_launcher_foreground,
            "Mark as read",
            markReadPendingIntent
        ).build()

        // Create person for messaging style
        val person = Person.Builder()
            .setName(senderName)
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_launcher_foreground))
            .build()

        // Create messaging style notification
        val messagingStyle = NotificationCompat.MessagingStyle(person)
            .addMessage(message.body, message.date, person)

        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(senderName)
            .setContentText(message.body)
            .setStyle(messagingStyle)
            .setGroup(GROUP_MESSAGES)
            .setGroupSummary(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(conversationPendingIntent)
            .addAction(quickReplyAction)
            .addAction(markReadAction)
            .setShowWhen(true)
            .setWhen(message.date)
            .build()

        // Show individual notification
        NotificationManagerCompat.from(context).notify(conversationId, notification)
        
        // Show group summary
        showGroupSummary(context)
    }

    fun showGroupSummary(context: Context) {
        val summaryIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val summaryPendingIntent = PendingIntent.getActivity(
            context, 0, summaryIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        val summaryNotification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("New messages")
            .setContentText("You have new SMS messages")
            .setGroup(GROUP_MESSAGES)
            .setGroupSummary(true)
            .setContentIntent(summaryPendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(0, summaryNotification)
    }

    fun cancelNotification(context: Context, threadId: Long) {
        NotificationManagerCompat.from(context).cancel(threadId.toInt())
    }

    fun cancelAllNotifications(context: Context) {
        NotificationManagerCompat.from(context).cancelAll()
    }

    fun showErrorNotification(context: Context, title: String, message: String) {
        ensureChannels(context)
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ERRORS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
            
        NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt(), notification)
    }
}


