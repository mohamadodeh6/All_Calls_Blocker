package com.example.myapplication

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.app. NotificationCompat

@RequiresApi(Build.VERSION_CODES.O)
class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "auto_reject_channel"
        const val CHANNEL_NAME = "Rejected Calls"
        const val CHANNEL_DESCRIPTION = "Notifications for rejected calls"
        private var notificationId = 1000
    }

    private val blockedNumbersManager = BlockedNumbersManager(context)

    init {
        createNotificationChannel()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun createNotificationChannel() {
        val importance = NotificationManager. IMPORTANCE_DEFAULT
        val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
            description = CHANNEL_DESCRIPTION
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    fun showRejectedCallNotification(phoneNumber: String, reason: String) {
        val notificationManager = context.getSystemService(Context. NOTIFICATION_SERVICE) as NotificationManager

        // Intent to open the app when notification is tapped
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent. FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Get contact name if available
        val contactName = if (phoneNumber.isNotEmpty()) {
            blockedNumbersManager.getContactName(phoneNumber)
        } else {
            null
        }

        // Build display text
        val displayName:  String
        val displayDetails: String

        when {
            phoneNumber.isEmpty() -> {
                displayName = "Hidden Number"
                displayDetails = "Private/Unknown caller"
            }
            contactName != null -> {
                displayName = contactName
                displayDetails = phoneNumber
            }
            else -> {
                displayName = phoneNumber
                displayDetails = "Unknown caller"
            }
        }

        // Build notification content
        val contentTitle = "Call Rejected:  $displayName"
        val contentText = "Reason: $reason"

        val bigTextStyle = NotificationCompat.BigTextStyle()
            .setBigContentTitle("Call Rejected")
            .bigText(buildString {
                append("📞 ")
                if (contactName != null) {
                    append("$contactName\n")
                    append("📱 $phoneNumber\n")
                } else if (phoneNumber.isNotEmpty()) {
                    append("$phoneNumber\n")
                } else {
                    append("Hidden Number\n")
                }
                append("🚫 Reason: $reason")
            })

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android. R.drawable.ic_menu_call)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setStyle(bigTextStyle)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(notificationId++, notification)
    }
}