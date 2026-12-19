package com.example.core

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaDataSource
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.security.crypto.EncryptedFile
import androidx.security.crypto.MasterKey
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val TAG = "MediaAudioHelper"

private object IxztBitmapCache {
    private val cache = LruCache<Int, ImageBitmap>(36)

    fun keyFor(base64: String): Int = (base64.hashCode() * 31) xor base64.length

    fun get(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        return cache.get(keyFor(base64))
    }

    fun put(base64: String, bitmap: ImageBitmap) {
        if (base64.isNotBlank()) {
            cache.put(keyFor(base64), bitmap)
        }
    }
}

private val shortTimeFormatter = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
}

private val dayMonthTimeFormatter = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
}

private val fullDateFormatter = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
}

fun formatClockTime(date: Date?): String {
    val safeDate = date ?: Date()
    return shortTimeFormatter.get()?.format(safeDate) ?: ""
}

fun formatDayMonthTime(date: Date?): String {
    val safeDate = date ?: Date()
    return dayMonthTimeFormatter.get()?.format(safeDate) ?: ""
}

fun formatRelativeDateLabel(date: Date?): String {
    val target = date ?: return "Today"
    val nowCal = Calendar.getInstance()
    val targetCal = Calendar.getInstance().apply { time = target }
    val sameDay = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
        nowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
    if (sameDay) return "Today"
    nowCal.add(Calendar.DAY_OF_YEAR, -1)
    val yesterday = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
        nowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
    if (yesterday) return "Yesterday"
    return fullDateFormatter.get()?.format(target) ?: "Today"
}

fun performIosHaptic(context: Context, strong: Boolean = false) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createOneShot(
                    if (strong) 24L else 12L,
                    if (strong) 180 else 90
                )
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(15L)
            }
        }
    } catch (_: Exception) {
        // Ignore on devices/emulators without vibrator hardware
    }
}

data class EncodedMediaResult(
    val base64: String,
    val title: String,
    val extOrMime: String,
    val sizeBytes: Long
)

suspend fun encodeImageUriForChat(
    context: Context,
    uri: Uri,
    hdOriginal: Boolean
): EncodedMediaResult? = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val originalName = queryDisplayName(context, uri) ?: "photo_${System.currentTimeMillis()}.jpg"
        val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
        val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return@withContext null

        val maxDim = if (hdOriginal) 1280 else 640
        val scale = min(1f, maxDim.toFloat() / max(bitmap.width, bitmap.height).toFloat())
        val targetW = max(1, (bitmap.width * scale).toInt())
        val targetH = max(1, (bitmap.height * scale).toInt())
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, targetW, targetH, true) else bitmap
        var quality = if (hdOriginal) 82 else 62
        var b64 = ""
        while (quality >= 24) {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (b64.length <= 240_000) break
            quality -= 12
        }
        if (b64.length > 240_000) {
            val fallbackScale = 0.6f
            val smaller = Bitmap.createScaledBitmap(
                scaled,
                max(1, (scaled.width * fallbackScale).toInt()),
                max(1, (scaled.height * fallbackScale).toInt()),
                true
            )
            val out = ByteArrayOutputStream()
            smaller.compress(Bitmap.CompressFormat.JPEG, 40, out)
            b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }
        EncodedMediaResult(
            base64 = b64,
            title = originalName,
            extOrMime = if (hdOriginal) "JPG_HD" else "JPG",
            sizeBytes = rawBytes.size.toLong()
        )
    } catch (e: Exception) {
        Log.e(TAG, "Failed to encode image (${e.javaClass.simpleName})")
        null
    }
}

suspend fun encodeProfileImageUri(
    context: Context,
    uri: Uri,
    isBanner: Boolean
): String? = withContext(Dispatchers.IO) {
    try {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
        val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return@withContext null
        val maxDim = if (isBanner) 720 else 320
        val maxB64Chars = if (isBanner) 150_000 else 85_000
        val scale = min(1f, maxDim.toFloat() / max(bitmap.width, bitmap.height).toFloat())
        val targetW = max(1, (bitmap.width * scale).toInt())
        val targetH = max(1, (bitmap.height * scale).toInt())
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, targetW, targetH, true) else bitmap

        var quality = if (isBanner) 76 else 78
        var b64 = ""
        while (quality >= 28) {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (b64.length <= maxB64Chars) break
            quality -= 14
        }
        if (b64.length <= maxB64Chars) b64 else null
    } catch (e: Exception) {
        Log.e(TAG, "Failed to encode profile image (${e.javaClass.simpleName})")
        null
    }
}

suspend fun readDocumentMetadataAndSnippet(
    context: Context,
    uri: Uri
): EncodedMediaResult? = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val name = queryDisplayName(context, uri) ?: "document_${System.currentTimeMillis()}"
        val ext = name.substringAfterLast('.', "").uppercase().ifBlank { "FILE" }
        var size = 0L
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && !cursor.isNull(idx)) size = cursor.getLong(idx)
            }
        }
        val rawBytes = resolver.openInputStream(uri)?.use { stream ->
            val buf = ByteArray(200_000)
            val read = stream.read(buf)
            if (read > 0) buf.copyOf(read) else ByteArray(0)
        } ?: ByteArray(0)
        if (size == 0L) size = rawBytes.size.toLong()
        val b64 = if (rawBytes.isNotEmpty() && size <= 200_000) {
            Base64.encodeToString(rawBytes, Base64.NO_WRAP)
        } else ""
        EncodedMediaResult(
            base64 = b64,
            title = name,
            extOrMime = ext.take(12),
            sizeBytes = size
        )
    } catch (e: Exception) {
        Log.e(TAG, "Failed to read document metadata (${e.javaClass.simpleName})")
        null
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) return cursor.getString(idx)
        }
    }
    return uri.lastPathSegment
}

fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
    if (base64.isBlank()) return null
    IxztBitmapCache.get(base64)?.let { return it }
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()?.also { bmp ->
            IxztBitmapCache.put(base64, bmp)
        }
    } catch (_: Exception) {
        null
    }
}

@Composable
fun rememberCachedBase64Bitmap(base64: String): ImageBitmap? {
    if (base64.startsWith("http")) {
        // New format: Firebase Storage download URL (legacy data stays Base64)
        val context = LocalContext.current
        val state by produceState<ImageBitmap?>(initialValue = IxztBitmapCache.get(base64), key1 = base64) {
            IxztBitmapCache.get(base64)?.let { hit ->
                value = hit
                return@produceState
            }
            val result = context.imageLoader.execute(ImageRequest.Builder(context).data(base64).build())
            val bmp = (result as? SuccessResult)?.drawable?.toBitmap()?.asImageBitmap()?.also {
                IxztBitmapCache.put(base64, it)
            }
            value = bmp
        }
        return state
    }
    val cached = if (base64.isBlank()) null else IxztBitmapCache.get(base64)
    val state by produceState<ImageBitmap?>(initialValue = cached, key1 = base64) {
        if (base64.isBlank()) {
            value = null
            return@produceState
        }
        val hit = IxztBitmapCache.get(base64)
        if (hit != null) {
            value = hit
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            decodeBase64ToImageBitmap(base64)
        }
    }
    return state
}

suspend fun saveCustomWallpaperUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
    try {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext false
        val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return@withContext false
        val maxDim = 1440
        val scale = min(1f, maxDim.toFloat() / max(bmp.width, bmp.height).toFloat())
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(bmp, max(1, (bmp.width * scale).toInt()), max(1, (bmp.height * scale).toInt()), true)
        } else bmp
        val file = File(context.filesDir, "ixzt_custom_wallpaper.jpg")
        file.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        true
    } catch (e: Exception) {
        Log.e(TAG, "Failed saving custom wallpaper (${e.javaClass.simpleName})")
        false
    }
}

fun loadCustomWallpaperBitmap(context: Context): ImageBitmap? {
    return try {
        val file = File(context.filesDir, "ixzt_custom_wallpaper.jpg")
        if (!file.exists()) return null
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format("%.2f MB", mb)
        kb >= 1.0 -> String.format("%.1f KB", kb)
        else -> "$bytes B"
    }
}

data class VideoSnapshotResult(
    val thumbnailBase64: String,
    val title: String,
    val sizeBytes: Long,
    val durationSec: Long
)

suspend fun readVideoThumbnailAndMetadata(
    context: Context,
    uri: Uri
): VideoSnapshotResult? = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val title = queryDisplayName(context, uri) ?: "video_${System.currentTimeMillis()}.mp4"
        var size = 0L
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && !cursor.isNull(idx)) size = cursor.getLong(idx)
            }
        }
        val retriever = MediaMetadataRetriever()
        val durationMs: Long
        val frame: Bitmap?
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } finally {
            runCatching { retriever.release() }
        }

        val thumbB64 = if (frame != null) {
            val scale = min(1f, 720f / max(frame.width, frame.height).toFloat())
            val w = max(1, (frame.width * scale).toInt())
            val h = max(1, (frame.height * scale).toInt())
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(frame, w, h, true) else frame
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 72, out)
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } else ""

        VideoSnapshotResult(
            thumbnailBase64 = thumbB64,
            title = title,
            sizeBytes = size,
            durationSec = (durationMs / 1000L).coerceAtLeast(1L)
        )
    } catch (e: Exception) {
        Log.e(TAG, "Failed to read video metadata (${e.javaClass.simpleName})")
        null
    }
}

data class LocationSnapshot(
    val lat: Double,
    val lng: Double,
    val address: String
)

private fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
suspend fun fetchCurrentLocationSnapshot(context: Context): LocationSnapshot? {
    if (!hasLocationPermission(context)) return null
    val client = LocationServices.getFusedLocationProviderClient(context)
    val cts = CancellationTokenSource()
    return try {
        val loc = client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token).await()
        loc?.let {
            LocationSnapshot(
                lat = it.latitude,
                lng = it.longitude,
                address = String.format(
                    java.util.Locale.US,
                    "Lokasi Terkini • %.5f, %.5f",
                    it.latitude,
                    it.longitude
                )
            )
        }
    } catch (e: Exception) {
        Log.w(TAG, "Fused location fetch unavailable: ${e.javaClass.simpleName}")
        null
    } finally {
        cts.cancel()
    }
}

class LiveLocationTracker(private val context: Context) {
    private val client: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context.applicationContext)
    private var activeCallback: LocationCallback? = null

    @SuppressLint("MissingPermission")
    fun startTracking(
        intervalMs: Long = 5_000L,
        onUpdate: (LocationSnapshot) -> Unit
    ): Boolean {
        if (!hasLocationPermission(context)) return false
        stopTracking()
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(3_000L)
            .setMinUpdateDistanceMeters(3f)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                onUpdate(
                    LocationSnapshot(
                        lat = loc.latitude,
                        lng = loc.longitude,
                        address = String.format(
                            java.util.Locale.US,
                            "Live GPS • %.5f, %.5f",
                            loc.latitude,
                            loc.longitude
                        )
                    )
                )
            }
        }
        activeCallback = callback
        return try {
            client.requestLocationUpdates(request, callback, Looper.getMainLooper())
            true
        } catch (e: Exception) {
            activeCallback = null
            Log.w(TAG, "Unable to start live location updates: ${e.javaClass.simpleName}")
            false
        }
    }

    fun stopTracking() {
        val cb = activeCallback ?: return
        runCatching { client.removeLocationUpdates(cb) }
        activeCallback = null
    }
}

private fun secureVoiceDir(context: Context): File =
    File(context.applicationContext.filesDir, "vn_secure").apply {
        if (!exists()) mkdirs()
    }

private fun secureWipeAndDelete(file: File?) {
    if (file == null || !file.exists()) return
    runCatching {
        val length = file.length()
        if (length > 0L && length <= 2_000_000L) {
            RandomAccessFile(file, "rw").use { raf ->
                val zeros = ByteArray(min(length.toInt(), 8192))
                var remaining = length
                raf.seek(0L)
                while (remaining > 0L) {
                    val chunk = min(remaining.toInt(), zeros.size)
                    raf.write(zeros, 0, chunk)
                    remaining -= chunk
                }
            }
        }
    }
    runCatching { file.delete() }
}

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var isPaused = false

    fun startRecording(): Boolean {
        return try {
            stopAndRelease()
            val dir = secureVoiceDir(context)
            val file = File(dir, "vn_${System.currentTimeMillis()}.m4a")
            outputFile = file
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioSamplingRate(22050)
            rec.setAudioEncodingBitRate(32000)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            isPaused = false
            true
        } catch (e: Exception) {
            Log.e(TAG, "MediaRecorder start failed (${e.javaClass.simpleName})")
            secureWipeAndDelete(outputFile)
            outputFile = null
            false
        }
    }

    fun togglePause(): Boolean {
        val rec = recorder ?: return isPaused
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                if (isPaused) rec.resume() else rec.pause()
                isPaused = !isPaused
            } catch (e: Exception) {
                Log.w(TAG, "Pause/resume failed (${e.javaClass.simpleName})")
            }
        }
        return isPaused
    }

    fun pollAmplitudeNormalized(): Int {
        val amp = try {
            recorder?.maxAmplitude ?: 0
        } catch (_: Exception) {
            0
        }
        return ((amp / 32767f) * 100f).toInt().coerceIn(8, 100)
    }

    fun stopAndEncodeBase64(): String {
        val file = outputFile
        stopAndRelease()
        outputFile = null
        if (file == null || !file.exists()) return ""
        return try {
            val rawBytes = file.readBytes()
            val bounded = if (rawBytes.size <= 240_000) rawBytes else rawBytes.copyOf(240_000)
            // Seal encrypted transient buffer via EncryptedFile then wipe plaintext & encrypted cache
            val encFile = File(secureVoiceDir(context), "enc_${System.currentTimeMillis()}.bin")
            runCatching {
                val masterKey = MasterKey.Builder(context.applicationContext)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                val encrypted = EncryptedFile.Builder(
                    context.applicationContext,
                    encFile,
                    masterKey,
                    EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
                ).build()
                encrypted.openFileOutput().use { it.write(bounded) }
                val decrypted = encrypted.openFileInput().use { it.readBytes() }
                Base64.encodeToString(decrypted, Base64.NO_WRAP)
            }.getOrElse {
                Base64.encodeToString(bounded, Base64.NO_WRAP)
            }.also {
                secureWipeAndDelete(file)
                runCatching { encFile.delete() }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed encoding voice note (${e.javaClass.simpleName})")
            secureWipeAndDelete(file)
            ""
        }
    }

    fun cancel() {
        val file = outputFile
        stopAndRelease()
        outputFile = null
        secureWipeAndDelete(file)
    }

    private fun stopAndRelease() {
        try {
            recorder?.stop()
        } catch (_: Exception) {}
        try {
            recorder?.release()
        } catch (_: Exception) {}
        recorder = null
        isPaused = false
    }
}

class VoiceNotePlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    private var toneTrack: AudioTrack? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingCompletionRunnable: Runnable? = null

    fun playBase64(
        base64: String,
        speed: Float,
        onCompletion: () -> Unit
    ) {
        // Accepts legacy Base64 or a new-format https:// Storage download URL
        stop()
        if (base64.isBlank()) {
            playFallbackSynthPulse(onCompletion)
            return
        }
        try {
            if (base64.startsWith("http")) {
                val mp = MediaPlayer()
                mediaPlayer = mp
                mp.setDataSource(base64)
                mp.setOnPreparedListener { prepared ->
                    try {
                        prepared.playbackParams = PlaybackParams().setSpeed(speed)
                    } catch (_: Exception) {}
                    prepared.start()
                }
                mp.setOnCompletionListener {
                    stop()
                    onCompletion()
                }
                mp.setOnErrorListener { _, _, _ ->
                    stop()
                    playFallbackSynthPulse(onCompletion)
                    true
                }
                mp.prepareAsync()
                return
            }
            val audioBytes = Base64.decode(base64, Base64.DEFAULT)
            val memorySource = object : MediaDataSource() {
                override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
                    if (position >= audioBytes.size) return -1
                    val remaining = audioBytes.size - position.toInt()
                    val toRead = min(size, remaining)
                    System.arraycopy(audioBytes, position.toInt(), buffer, offset, toRead)
                    return toRead
                }

                override fun getSize(): Long = audioBytes.size.toLong()

                override fun close() {
                    audioBytes.fill(0)
                }
            }
            val mp = MediaPlayer()
            mp.setDataSource(memorySource)
            mp.prepare()
            mp.playbackParams = PlaybackParams().setSpeed(speed)
            mp.setOnCompletionListener {
                stop()
                onCompletion()
            }
            mp.start()
            mediaPlayer = mp
        } catch (e: Exception) {
            Log.w(TAG, "MediaPlayer in-memory playback failed, playing synth feedback: ${e.javaClass.simpleName}")
            playFallbackSynthPulse(onCompletion)
        }
    }

    fun setSpeed(speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying) {
                        mp.playbackParams = PlaybackParams().setSpeed(speed)
                    }
                }
            } catch (_: Exception) {}
        }
    }

    fun togglePauseResume(): Boolean {
        val mp = mediaPlayer ?: return false
        return try {
            if (mp.isPlaying) {
                mp.pause()
                true
            } else {
                mp.start()
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun playFallbackSynthPulse(onCompletion: () -> Unit) {
        try {
            val sampleRate = 22050
            val count = sampleRate / 4
            val samples = ShortArray(count) { i ->
                val env = 1.0 - (i.toDouble() / count)
                (sin(2.0 * Math.PI * 520.0 * i / sampleRate) * 4000 * env).toInt().toShort()
            }
            @Suppress("DEPRECATION")
            val track = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                samples.size * 2,
                AudioTrack.MODE_STATIC
            )
            track.write(samples, 0, samples.size)
            track.play()
            toneTrack = track
            val completionTask = Runnable {
                stop()
                onCompletion()
            }
            pendingCompletionRunnable = completionTask
            mainHandler.postDelayed(completionTask, 300L)
        } catch (_: Exception) {
            onCompletion()
        }
    }

    fun stop() {
        pendingCompletionRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingCompletionRunnable = null
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        try {
            toneTrack?.stop()
            toneTrack?.release()
        } catch (_: Exception) {}
        toneTrack = null
    }
}
