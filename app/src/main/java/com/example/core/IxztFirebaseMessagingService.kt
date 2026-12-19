package com.example.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

private const val TAG = "IxztFcmService"

private const val CHANNEL_MESSAGES = "ixzt_messages"
private const val CHANNEL_CALLS = "ixzt_calls"

class IxztFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM registration token refreshed.")
        IxztFcmTokenManager.storeToken(this, token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val data = remoteMessage.data
        if (data.isEmpty()) return

        val notificationType = data["type"] ?: return
        val title = data["title"] ?: "iXZT"
        val body = data["body"] ?: ""

        when (notificationType) {
            "message" -> handleMessageNotification(data, title, body)
            "call" -> handleCallNotification(data, title, body)
            else -> Log.w(TAG, "Unknown notification type: $notificationType")
        }
    }

    private fun handleMessageNotification(data: Map<String, String>, title: String, body: String) {
        val chatId = data["chatId"] ?: ""
        val senderName = data["senderName"] ?: "Unknown"

        val intent = Intent(this, com.example.MainActivity::class.java).apply {
            action = "IXZT_ACTION_OPEN_CHAT"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("chatId", chatId)
            putExtra("senderId", data["senderId"] ?: "")
            putExtra("senderName", senderName)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            chatId.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_MESSAGES)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText("$senderName: $body")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .build()

        NotificationManagerCompat.from(this).notify(NOTIF_ID_BASE + chatId.hashCode(), notification)
    }

    private fun handleCallNotification(data: Map<String, String>, title: String, body: String) {
        val callId = data["callId"] ?: ""
        val callerName = data["callerName"] ?: "Unknown"
        val callType = data["callType"] ?: "VOICE"

        val intent = Intent(this, com.example.MainActivity::class.java).apply {
            action = "IXZT_ACTION_INCOMING_CALL"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("callId", callId)
            putExtra("callerName", callerName)
            putExtra("callType", callType)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            callId.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_CALLS)
            .setSmallIcon(android.R.drawable.ic_call)
            .setContentTitle(title)
            .setContentText("Incoming $callType call from $callerName")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setFullScreenIntent(pendingIntent, true)
            .build()

        NotificationManagerCompat.from(this).notify(NOTIF_ID_BASE + callId.hashCode(), notification)
    }

    companion object {
        private const val NOTIF_ID_BASE = 10000

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            manager.createNotificationChannelIfMissing(
                CHANNEL_MESSAGES,
                "Incoming Messages",
                NotificationManager.IMPORTANCE_HIGH,
                "Notifications for new chat messages"
            )

            manager.createNotificationChannelIfMissing(
                CHANNEL_CALLS,
                "Incoming Calls",
                NotificationManager.IMPORTANCE_HIGH,
                "Notifications for incoming voice/video calls"
            )
        }
    }
}

private fun NotificationManager.createNotificationChannelIfMissing(
    id: String,
    name: String,
    importance: Int,
    description: String?
) {
    if (getNotificationChannel(id) == null) {
        createNotificationChannel(
            NotificationChannel(id, name, importance).apply {
                this.description = description
                enableLights = true
                enableVibration = true
            }
        )
    }
}
