package com.momai.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.momai.MainActivity
import com.momai.R
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Firebase Cloud Messaging service for handling push notifications
 */
@AndroidEntryPoint
class MomAIFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var tokenManager: TokenManager

    @Inject
    lateinit var apiService: ApiService

    override fun onNewToken(token: String) {
        super.onNewToken(token)

        // Save token locally
        tokenManager.saveDeviceToken(token)

        // Register with backend if user is authenticated
        if (tokenManager.hasToken()) {
            registerTokenWithBackend(token)
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        // Handle data payload
        remoteMessage.data.isNotEmpty().let {
            handleDataPayload(remoteMessage.data)
        }

        // Handle notification payload
        remoteMessage.notification?.let { notification ->
            sendNotification(
                title = notification.title ?: "MOM AI",
                body = notification.body ?: "",
                data = remoteMessage.data
            )
        }
    }

    private fun handleDataPayload(data: Map<String, String>) {
        val type = data["type"] ?: return

        when (type) {
            "appointment_reminder" -> {
                val appointmentId = data["appointmentId"]
                val title = data["title"] ?: "Appointment Reminder"
                val message = data["message"] ?: "You have an upcoming appointment"
                sendNotification(title, message, data)
            }
            "booking_complete" -> {
                val requestId = data["requestId"]
                val title = data["title"] ?: "Booking Successful"
                val message = data["message"] ?: "Your appointment has been booked"
                sendNotification(title, message, data)
            }
            "booking_failed" -> {
                val requestId = data["requestId"]
                val title = data["title"] ?: "Booking Failed"
                val message = data["message"] ?: "Unable to book your appointment"
                sendNotification(title, message, data)
            }
            "subscription_update" -> {
                val title = data["title"] ?: "Subscription Update"
                val message = data["message"] ?: "Your subscription has been updated"
                sendNotification(title, message, data)
            }
            else -> {
                // Generic notification
                val title = data["title"] ?: "MOM AI"
                val message = data["message"] ?: "You have a new notification"
                sendNotification(title, message, data)
            }
        }
    }

    private fun sendNotification(
        title: String,
        body: String,
        data: Map<String, String> = emptyMap()
    ) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)

            // Add extras based on notification type
            data.forEach { (key, value) ->
                putExtra(key, value)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = getString(R.string.default_notification_channel_id)
        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setSound(defaultSoundUri)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setColor(getColor(R.color.baby_blue))

        // Set style for longer messages
        if (body.length > 40) {
            notificationBuilder.setStyle(
                NotificationCompat.BigTextStyle().bigText(body)
            )
        }

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create notification channel for Android O and above
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "MOM AI Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for appointments and AI booking updates"
                enableLights(true)
                lightColor = getColor(R.color.baby_blue)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Use a unique notification ID based on data or timestamp
        val notificationId = data["notificationId"]?.toIntOrNull()
            ?: System.currentTimeMillis().toInt()

        notificationManager.notify(notificationId, notificationBuilder.build())
    }

    private fun registerTokenWithBackend(token: String) {
        // This would typically be done in a coroutine/background thread
        // For now, we just mark it as needing registration
        // The actual registration will happen when the app launches
        tokenManager.setDeviceTokenRegistered(false)
    }
}
