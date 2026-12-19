package com.example.data

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream

private const val TAG = "MediaStorageRepository"

// Maximum file sizes per MIME category (bytes)
const val MAX_IMAGE_BYTES = 10_000_000L      // 10 MB
const val MAX_VIDEO_BYTES = 50_000_000L      // 50 MB
const val MAX_AUDIO_BYTES = 16_000_000L      // 16 MB
const val MAX_DOCUMENT_BYTES = 25_000_000L   // 25 MB
const val MAX_THUMBNAIL_BYTES = 500_000L     // 500 KB

// Allowed MIME prefixes / exact types
val ALLOWED_IMAGE_MIMES = listOf("image/jpeg", "image/png", "image/webp", "image/gif")
val ALLOWED_VIDEO_MIMES = listOf("video/mp4", "video/webm", "video/quicktime")
val ALLOWED_AUDIO_MIMES = listOf("audio/mpeg", "audio/wav", "audio/ogg", "audio/m4a")
val ALLOWED_DOCUMENT_MIMES = listOf(
    "application/pdf",
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.ms-excel",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/vnd.ms-powerpoint",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "text/plain",
    "application/zip"
)

data class MediaUploadResult(
    val storagePath: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val mimeType: String,
    val title: String
)

data class MediaValidationResult(
    val valid: Boolean,
    val mimeType: String?,
    val sizeBytes: Long?,
    val error: String?
)

sealed class MediaTransferProgress {
    object Idle : MediaTransferProgress()
    data class Uploading(val bytesTransferred: Long, val totalBytes: Long) : MediaTransferProgress()
    data class Downloading(val bytesTransferred: Long, val totalBytes: Long) : MediaTransferProgress()
    data class Completed(val downloadUrl: String) : MediaTransferProgress()
    data class Failed(val error: String) : MediaTransferProgress()
}

/**
 * Repository for Firebase Storage media operations.
 * All media files are stored in Firebase Storage; Firestore only stores the storage path
 * and download URL as references.
 */
class MediaStorageRepository(private val context: Context) {

    private val storage = FirebaseStorage.getInstance()
    private val resolver: ContentResolver = context.contentResolver

    // -----------------------------------------------------------------------
    // Validation
    // -----------------------------------------------------------------------

    fun validateMedia(uri: Uri): MediaValidationResult {
        return try {
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            val sizeBytes = getFileSize(uri)

            val category = mimeCategory(mimeType)
            val maxSize = when (category) {
                "image" -> MAX_IMAGE_BYTES
                "video" -> MAX_VIDEO_BYTES
                "audio" -> MAX_AUDIO_BYTES
                "document" -> MAX_DOCUMENT_BYTES
                else -> MAX_DOCUMENT_BYTES
            }

            if (!isAllowedMime(mimeType, category)) {
                MediaValidationResult(false, mimeType, sizeBytes, "MIME type tidak didukung: $mimeType")
            } else if (sizeBytes > maxSize) {
                MediaValidationResult(false, mimeType, sizeBytes, "File terlalu besar (maks ${maxSize / 1024 / 1024} MB).")
            } else if (sizeBytes <= 0) {
                MediaValidationResult(false, mimeType, sizeBytes, "File kosong.")
            } else {
                MediaValidationResult(true, mimeType, sizeBytes, null)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Validation failed (${e.javaClass.simpleName})")
            MediaValidationResult(false, null, null, e.message)
        }
    }

    private fun mimeCategory(mime: String): String {
        return when {
            mime.startsWith("image/") -> "image"
            mime.startsWith("video/") -> "video"
            mime.startsWith("audio/") -> "audio"
            else -> "document"
        }
    }

    private fun isAllowedMime(mime: String, category: String): Boolean {
        return when (category) {
            "image" -> ALLOWED_IMAGE_MIMES.contains(mime)
            "video" -> ALLOWED_VIDEO_MIMES.contains(mime)
            "audio" -> ALLOWED_AUDIO_MIMES.contains(mime)
            else -> ALLOWED_DOCUMENT_MIMES.contains(mime)
        }
    }

    private fun getFileSize(uri: Uri): Long {
        return try {
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx).toLong() else -1L
                } else -1L
            } ?: -1L
        } catch (_: Exception) {
            -1L
        }
    }

    private fun getFileName(uri: Uri): String {
        return try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) ?: "file_${System.currentTimeMillis()}" else "file_${System.currentTimeMillis()}"
                } else "file_${System.currentTimeMillis()}"
            } ?: "file_${System.currentTimeMillis()}"
        } catch (_: Exception) {
            "file_${System.currentTimeMillis()}"
        }
    }

    // -----------------------------------------------------------------------
    // Upload with progress
    // -----------------------------------------------------------------------

    suspend fun uploadMedia(
        userId: String,
        uri: Uri,
        onProgress: (bytesTransferred: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): MediaUploadResult = withContext(Dispatchers.IO) {
        val validation = validateMedia(uri)
        require(validation.valid) { validation.error ?: "Validasi file gagal." }

        val mimeType = validation.mimeType!!
        val sizeBytes = validation.sizeBytes!!
        val title = getFileName(uri)
        val storagePath = "users/$userId/media/${System.currentTimeMillis()}_${title.replace(" ", "_")}"

        val ref: StorageReference = storage.reference.child(storagePath)
        val inputStream: InputStream = resolver.openInputStream(uri) ?: throw IllegalStateException("Tidak dapat membuka file.")

        // putStream takes ownership of the stream; Firebase reads it asynchronously
        // and reports progress via the listener below.
        val uploadTask = ref.putStream(inputStream, object : com.google.firebase.storage.OnProgressListener {
            override fun onProgress(snapshot: com.google.firebase.storage.UploadTask.TaskSnapshot) {
                onProgress(snapshot.bytesTransferred, snapshot.totalByteCount)
            }
        })

        val taskSnapshot = uploadTask.await()
        val downloadUrl = taskSnapshot.metadata!!.reference.downloadUrl.await().toString()

        Log.d(TAG, "Upload completed: $storagePath -> $downloadUrl")

        MediaUploadResult(
            storagePath = storagePath,
            downloadUrl = downloadUrl,
            sizeBytes = sizeBytes,
            mimeType = mimeType,
            title = title
        )
    }

    /**
     * Uploads a thumbnail bitmap (compressed JPEG) to storage.
     */
    suspend fun uploadThumbnail(userId: String, bitmap: Bitmap, title: String): String? = withContext(Dispatchers.IO) {
        try {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 72, out)
            val bytes = out.toByteArray()
            if (bytes.size > MAX_THUMBNAIL_BYTES) {
                // downscale
                val scale = Math.sqrt(MAX_THUMBNAIL_BYTES.toDouble() / bytes.size)
                val w = max(1, (bitmap.width * scale).toInt())
                val h = max(1, (bitmap.height * scale).toInt())
                val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
                val out2 = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 60, out2)
                out2.writeTo(out)
            }
            val storagePath = "users/$userId/thumbnails/${System.currentTimeMillis()}_thumb.jpg"
            val ref: StorageReference = storage.reference.child(storagePath)
            val task = ref.putBytes(out.toByteArray())
            task.await()
            val url = ref.downloadUrl.await().toString()
            Log.d(TAG, "Thumbnail uploaded: $storagePath")
            url
        } catch (e: Exception) {
            Log.e(TAG, "Thumbnail upload failed (${e.javaClass.simpleName})")
            null
        }
    }

    // -----------------------------------------------------------------------
    // Download URL resolution
    // -----------------------------------------------------------------------

    suspend fun getDownloadUrl(storagePath: String): String? = withContext(Dispatchers.IO) {
        try {
            val ref: StorageReference = storage.reference.child(storagePath)
            ref.downloadUrl.await().toString().also { url ->
                Log.d(TAG, "Resolved download URL: $storagePath -> $url")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to resolve download URL for $storagePath (${e.javaClass.simpleName})")
            null
        }
    }

    // -----------------------------------------------------------------------
    // Delete
    // -----------------------------------------------------------------------

    suspend fun deleteMedia(storagePath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val ref: StorageReference = storage.reference.child(storagePath)
            ref.delete().await()
            Log.d(TAG, "Deleted: $storagePath")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Delete failed for $storagePath (${e.javaClass.simpleName})")
            false
        }
    }

    // -----------------------------------------------------------------------
    // Image compression helper (returns compressed JPEG bytes)
    // -----------------------------------------------------------------------

    suspend fun compressImageUri(
        uri: Uri,
        maxDimension: Int = 1280,
        quality: Int = 80
    ): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val inputStream: InputStream? = resolver.openInputStream(uri) ?: return@withContext null
            val bitmap = BitmapFactory.decodeStream(inputStream) ?: return@withContext null
            inputStream.close()

            val scale = min(1f, maxDimension.toFloat() / max(bitmap.width, bitmap.height).toFloat())
            val targetW = max(1, (bitmap.width * scale).toInt())
            val targetH = max(1, (bitmap.height * scale).toInt())
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, targetW, targetH, true) else bitmap

            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.toByteArray()
        } catch (e: Exception) {
            Log.e(TAG, "Compress failed (${e.javaClass.simpleName})")
            null
        }
    }

    // -----------------------------------------------------------------------
    // Download URL resolution (Flow)
    // -----------------------------------------------------------------------

    fun observeDownload(storagePath: String): Flow<MediaTransferProgress> = callbackFlow {
        val ref: StorageReference = storage.reference.child(storagePath)
        try {
            val url = ref.downloadUrl.await().toString()
            offer(MediaTransferProgress.Completed(url))
        } catch (e: Exception) {
            offer(MediaTransferProgress.Failed(e.message ?: "Download gagal"))
        }
        awaitClose { }
    }.flowOn(Dispatchers.IO)
}

    // -----------------------------------------------------------------------
    // Migration: Base64 (Firestore) -> Firebase Storage
    // -----------------------------------------------------------------------

    /**
     * Migrates legacy Base64-encoded media from Firestore to Firebase Storage.
     * Uploads the decoded bytes and returns the new storage path + download URL.
     * Old Base64 data is NOT deleted during migration so legacy clients can
     * continue to access media until they are updated.
     */
    suspend fun migrateBase64ToStorage(
        userId: String,
        base64Data: String,
        title: String,
        mimeType: String,
        folder: String = "legacy"
    ): MediaUploadResult? = withContext(Dispatchers.IO) {
        if (base64Data.isBlank()) return@withContext null

        return try {
            val bytes = android.util.Base64.decode(base64Data, android.util.Base64.DEFAULT)
            val storagePath = "users/$userId/migrated/$folder/${System.currentTimeMillis()}_$title"
            val ref: StorageReference = storage.reference.child(storagePath)

            val metadata = com.google.firebase.storage.StorageMetadata.Builder()
                .setContentType(mimeType)
                .build()

            val uploadTask = ref.putBytes(bytes, metadata)
            val taskSnapshot = uploadTask.await()
            val downloadUrl = taskSnapshot.metadata!!.reference.downloadUrl.await().toString()

            Log.d(TAG, "Migrated Base64 -> Storage: $storagePath ($mimeType, ${bytes.size} bytes)")

            MediaUploadResult(
                storagePath = storagePath,
                downloadUrl = downloadUrl,
                sizeBytes = bytes.size.toLong(),
                mimeType = mimeType,
                title = title
            )
        } catch (e: Exception) {
            Log.e(TAG, "Migration failed for $title (${e.javaClass.simpleName})")
            null
        }
    }

    /**
     * Migrates a batch of legacy Base64 media items. Returns results per item
     * (null where migration failed). Callers can then update Firestore references
     * from mediaDataBase64 -> storagePath/downloadUrl.
     */
    suspend fun migrateBase64Batch(
        userId: String,
        items: List<Pair<String, String>>, // (base64Data, title)
        mimeType: String = "image/jpeg",
        folder: String = "legacy"
    ): List<MediaUploadResult?> = withContext(Dispatchers.IO) {
        val results = mutableListOf<MediaUploadResult?>()
        for ((b64, title) in items) {
            results.add(migrateBase64ToStorage(userId, b64, title, mimeType, folder))
        }
        results
    }
}
