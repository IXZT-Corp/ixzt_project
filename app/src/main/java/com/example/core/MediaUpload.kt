package com.example.core

import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Uploads media bytes to Firebase Storage and returns the download URL that gets
 * stored in Firestore instead of the bytes. Throws on failure; never logs the URL
 * or the bytes (signed download URLs grant bearer access).
 */
suspend fun uploadMediaBytes(path: String, bytes: ByteArray, contentType: String): String =
    withContext(Dispatchers.IO) {
        val metadata = StorageMetadata.builder().setContentType(contentType).build()
        val ref = FirebaseStorage.getInstance().reference.child(path)
        ref.putBytes(bytes, metadata).await()
        ref.downloadUrl.await().toString()
    }

/**
 * Maps the app's extOrMime tokens ("JPG", "M4A", "MP4_HD", "PDF", "image/jpeg", ...)
 * to a content type accepted by storage.rules. Unknown values fall back to
 * application/octet-stream, which storage.rules allows for chat attachments.
 */
fun guessMediaContentType(extOrMime: String): String {
    val token = extOrMime.trim().lowercase()
    if (token.isEmpty()) return "application/octet-stream"
    if ('/' in token) return token // already a mime type like image/jpeg
    return when (token.substringAfterLast('.', token)) {
        "jpg", "jpeg", "jpg_hd" -> "image/jpeg"
        "png" -> "image/png"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "m4a", "aac" -> "audio/mp4"
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "ogg", "oga" -> "audio/ogg"
        "mp4", "mp4_hd", "mov", "mkv", "3gp" -> "video/mp4"
        "pdf" -> "application/pdf"
        "txt" -> "text/plain"
        else -> "application/octet-stream"
    }
}
