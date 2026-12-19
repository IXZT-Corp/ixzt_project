package com.example.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * FCM entry point for chat push notifications.
 *
 * Sender contract (Cloud Functions / server — NOT implemented in this repo; needs a
 * Blaze plan + `firebase deploy --only functions`). Send an FCM **data message** with
 * `android.priority: high` so this service runs in foreground AND background and the
 * click deep link is always attached. A `notification`-only message displayed while the
 * app is backgrounded is shown by the system and opens the app without the deep link.
 *
 * Required `data` keys:
 *  - `chatId`   — `chats` doc id; must survive `^[a-z0-9._-]{1,40}$` (Firestore auto-ids qualify)
 *  - `senderId` — author uid; the author's own devices never show their own message
 *  - `title`, `body` — display strings (`title` falls back to `senderName`, then the app name)
 *  - `type`     — reserved for future routing ("message", "call", ...); ignored by this client
 *
 * Optional: `senderName`, `messageId`. The server must skip the sender's own tokens and prune
 * `fcm_tokens/{token}` docs when FCM reports UNREGISTERED / NOT_FOUND.
 *
 * shortcut: notifications are also posted while the app is foregrounded (heads-up over the
 * live chat); add a ProcessLifecycleOwner guard (lifecycle-process dep) if that proves noisy.
 */
class IxztMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        // Never log the token; sync is a local-only no-op until the user signs in.
        FcmTokenSync.sync(incomingToken = token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val myUid = FirebaseAuth.getInstance().currentUser?.uid ?: return // signed out: no chat content on screen
        val payload = remoteMessage.data
        if (payload["senderId"] == myUid) return // own message echoed back

        ensureNotificationChannel(this)

        val notificationPayload = remoteMessage.notification
        val chatId = payload["chatId"]?.takeIf { it.isNotBlank() }
        val title = payload["title"]?.takeIf { it.isNotBlank() }
            ?: payload["senderName"]?.takeIf { it.isNotBlank() }
            ?: notificationPayload?.title
            ?: getString(R.string.app_name)
        val body = payload["body"]?.takeIf { it.isNotBlank() }
            ?: notificationPayload?.body
            ?: "Pesan baru"

        val clickIntent = Intent(this, MainActivity::class.java).apply {
            if (chatId != null) {
                action = Intent.ACTION_VIEW
                data = Uri.parse("ixzt://c/${Uri.encode(chatId)}")
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            chatId?.hashCode() ?: 0,
            clickIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        // No log statements here: title/body may contain message content
        NotificationManagerCompat.from(this).notify(chatId ?: "ixzt", notification)
    }
}

// Must match default_notification_channel_id in AndroidManifest.xml
private const val CHANNEL_ID = "ixzt_messages"

/** Idempotent; safe to call from the activity and the messaging service. */
fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.getSystemService(NotificationManager::class.java)
            ?.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Pesan", NotificationManager.IMPORTANCE_HIGH)
            )
    }
}
