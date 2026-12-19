package com.example.core

import android.content.Context
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Maps this device's FCM token to the signed-in account in Firestore
 * `fcm_tokens/{token}` (fields: `uid`, `updatedAt`) so the server can fan out
 * chat pushes to this device. The raw token is kept in EncryptedSharedPreferences;
 * every write is best-effort (App Check not yet configured or offline failures
 * simply retry on the next auth-state change / app start).
 */
object FcmTokenSync {

    private const val COLLECTION = "fcm_tokens"

    /**
     * Fetches the current FCM token (or accepts the one just delivered by
     * FirebaseMessagingService.onNewToken), stores it locally and (re)binds it to the
     * current account. Before sign-in the token is kept locally only — no crash.
     */
    fun sync(incomingToken: String? = null) {
        if (incomingToken != null) {
            applyToken(incomingToken)
            return
        }
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) applyToken(task.result)
        }
    }

    /**
     * Stops pushes to this device for the current account. Must run BEFORE
     * FirebaseAuth.signOut(): Firestore deletes require an authenticated caller.
     * Bounded by a timeout so a slow network can never block logout.
     */
    suspend fun clearRemote() {
        val context = FirebaseApp.getInstance().applicationContext
        val token = SecureStorage.getFcmToken(context)
        if (token.isBlank()) return
        withTimeoutOrNull(3_000) {
            try {
                firestore(context).collection(COLLECTION).document(token).delete().await()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Best-effort: a leftover mapping is overwritten on the next login of this device
                // and pruned by the server when FCM reports the token unregistered.
            }
        }
    }

    private fun applyToken(token: String) {
        val context = FirebaseApp.getInstance().applicationContext
        val previous = SecureStorage.getFcmToken(context)
        SecureStorage.setFcmToken(context, token)
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return // not signed in: local only
        val db = firestore(context)
        db.collection(COLLECTION).document(token)
            .set(mapOf("uid" to uid, "updatedAt" to FieldValue.serverTimestamp()))
        if (previous.isNotBlank() && previous != token) {
            // Token rotation: drop the mapping of the previous (now dead) token
            db.collection(COLLECTION).document(previous).delete()
        }
    }

    private fun firestore(context: Context): FirebaseFirestore =
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
}
