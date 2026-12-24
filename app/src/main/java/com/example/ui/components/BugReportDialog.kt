package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.core.BugReportAccepted
import com.example.core.BugReportSubmission
import com.example.core.sanitizeBugText
import com.example.core.submitBugReport
import com.example.core.uploadMediaBytes
import com.example.core.validateBugReport
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.LocalIxztPalette
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private data class BugReportHistoryItem(
    val reportId: String,
    val title: String,
    val status: String,
    val attempts: Int,
    val issueNumber: Int?,
    val htmlUrl: String?,
    val errorCode: String?,
    val createdAtMillis: Long,
)

// Mirrors MAX_ATTEMPTS in functions/index.js — keep in sync.
private const val MAX_ATTEMPTS = 5

/**
 * Report Bug (Beta) dialog: form (5 fields + optional screenshot), client-side
 * validation, HTTPS submit with the Firebase ID token, and a live history list
 * of the user's own reports (PENDING / RETRY / CREATED / FAILED) read from the
 * `bug_reports` collection. The dialog owns its state — no ViewModel, because
 * nothing here outlives the dialog.
 */
@Composable
fun BugReportDialog(
    uid: String,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalIxztPalette.current
    val scope = rememberCoroutineScope()
    val db = remember {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("") }
    var expected by remember { mutableStateOf("") }
    var actual by remember { mutableStateOf("") }
    var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var submitError by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    var screenshotUri by remember { mutableStateOf<Uri?>(null) }
    var history by remember { mutableStateOf<List<BugReportHistoryItem>>(emptyList()) }

    // Owner-only list rule + `where("uid", …)` query; sorted client-side because
    // orderBy(createdAt) would need a composite index we deliberately avoid.
    DisposableEffect(uid) {
        if (uid.isBlank()) return@DisposableEffect onDispose { }
        val registration = db.collection("bug_reports")
            .where("uid", "==", uid)
            .addSnapshotListener { snap, err ->
                if (err == null && snap != null) {
                    history = snap.documents.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        BugReportHistoryItem(
                            reportId = doc.id,
                            title = data["title"] as? String ?: "",
                            status = data["status"] as? String ?: "PENDING",
                            attempts = (data["attempts"] as? Number)?.toInt() ?: 0,
                            issueNumber = (data["issueNumber"] as? Number)?.toInt(),
                            htmlUrl = data["htmlUrl"] as? String,
                            errorCode = data["errorCode"] as? String,
                            createdAtMillis = (data["createdAt"] as? com.google.firebase.firestore.Timestamp)
                                ?.toDate()?.time ?: 0L,
                        )
                    }.sortedByDescending { it.createdAtMillis }.take(10)
                }
            }
        onDispose { registration.remove() }
    }

    val screenshotPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> screenshotUri = uri }

    fun submit() {
        if (uid.isBlank()) {
            submitError = "Masuk akun dulu untuk mengirim laporan"
            return
        }
        val cleanTitle = sanitizeBugText(title)
        val cleanDescription = sanitizeBugText(description)
        val validation = validateBugReport(cleanTitle, cleanDescription, steps, expected, actual)
        errors = validation
        if (validation.isNotEmpty()) return
        submitError = null
        submitting = true
        scope.launch {
            var screenshotUrl: String? = null
            val picked = screenshotUri
            if (picked != null) {
                // A failed screenshot must not lose the report itself.
                runCatching { uploadBugScreenshot(context, picked, uid) }
                    .onSuccess { screenshotUrl = it }
                    .onFailure { onToast("Screenshot gagal diunggah — laporan tetap dikirim") }
            }
            val submission = BugReportSubmission(
                title = cleanTitle,
                description = cleanDescription,
                steps = sanitizeBugText(steps).takeIf { it.isNotEmpty() },
                expected = sanitizeBugText(expected).takeIf { it.isNotEmpty() },
                actual = sanitizeBugText(actual).takeIf { it.isNotEmpty() },
                screenshotUrl = screenshotUrl,
                appVersion = BuildConfig.VERSION_NAME,
                deviceModel = Build.MODEL,
            )
            submitBugReport(submission)
                .onSuccess { result: BugReportAccepted ->
                    // Reset the form but keep the dialog open: the live history
                    // list shows the new PENDING row and flips to CREATED itself.
                    title = ""
                    description = ""
                    steps = ""
                    expected = ""
                    actual = ""
                    screenshotUri = null
                    onToast(
                        if (result.duplicate) "Laporan serupa sudah ada — menampilkan statusnya"
                        else "Laporan diterima (PENDING) — diproses ke GitHub dalam ~1 menit"
                    )
                }
                .onFailure { submitError = it.message ?: "Gagal mengirim laporan" }
            submitting = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        containerColor = palette.surface1,
        title = { Text("Lapor Bug (Beta)", color = palette.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BugReportField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Judul (wajib)",
                    hint = "5–200 karakter",
                    error = errors["title"],
                    singleLine = true,
                )
                BugReportField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Deskripsi (wajib)",
                    hint = "Apa yang terjadi? minimal 10 karakter",
                    error = errors["description"],
                    minLines = 3,
                )
                BugReportField(
                    value = steps,
                    onValueChange = { steps = it },
                    label = "Langkah Reproduksi",
                    hint = "1. buka… 2. ketuk… (opsional, maks 4000)",
                    error = errors["steps"],
                    minLines = 2,
                )
                BugReportField(
                    value = expected,
                    onValueChange = { expected = it },
                    label = "Expected Result",
                    hint = "Seharusnya terjadi… (opsional)",
                    error = errors["expected"],
                    minLines = 2,
                )
                BugReportField(
                    value = actual,
                    onValueChange = { actual = it },
                    label = "Actual Result",
                    hint = "Yang benar-benar terjadi… (opsional)",
                    error = errors["actual"],
                    minLines = 2,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = {
                        screenshotPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }) {
                        Text(
                            text = if (screenshotUri == null) "+ Screenshot (opsional)" else "Screenshot ✓ siap",
                            color = if (screenshotUri == null) palette.accent else IosEmerald,
                            fontSize = 12.sp,
                        )
                    }
                    if (screenshotUri != null) {
                        TextButton(onClick = { screenshotUri = null }) {
                            Text("Hapus", color = palette.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
                Text(
                    text = "Screenshot (jika ada) akan dilampirkan ke issue GitHub — jangan unggah yang berisi data pribadi.",
                    color = palette.textSecondary,
                    fontSize = 10.5.sp,
                )

                submitError?.let {
                    Text(it, color = IosCrimson, fontSize = 12.sp)
                }

                Text(
                    text = "Riwayat Laporan",
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp),
                )
                if (history.isEmpty()) {
                    Text("Belum ada laporan.", color = palette.textSecondary, fontSize = 12.sp)
                }
                history.forEach { item ->
                    BugReportHistoryRow(item = item, onOpenLink = { url ->
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { submit() },
                enabled = !submitting,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            ) {
                Text(if (submitting) "Mengirim…" else "Kirim Laporan")
            }
        },
        dismissButton = {
            TextButton(onClick = { if (!submitting) onDismiss() }) { Text("Tutup") }
        },
    )
}

@Composable
private fun BugReportField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String,
    error: String?,
    singleLine: Boolean = false,
    minLines: Int = 1,
) {
    val palette = LocalIxztPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = {
            Text(
                text = error ?: hint,
                color = if (error != null) IosCrimson else palette.textSecondary,
                fontSize = 10.5.sp,
            )
        },
        singleLine = singleLine,
        minLines = minLines,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun BugReportHistoryRow(
    item: BugReportHistoryItem,
    onOpenLink: (String) -> Unit,
) {
    val palette = LocalIxztPalette.current
    val statusColor = when (item.status) {
        "CREATED" -> IosEmerald
        "FAILED" -> IosCrimson
        else -> IosAmber
    }
    val statusLabel = when (item.status) {
        "CREATED" -> item.issueNumber?.let { "CREATED • #$it" } ?: "CREATED"
        "FAILED" -> "FAILED (${safeBugErrorCode(item.errorCode)})"
        else -> if (item.attempts > 0) "RETRY (${item.attempts}/$MAX_ATTEMPTS)" else "PENDING"
    }
    val dateText = if (item.createdAtMillis > 0L) {
        SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(item.createdAtMillis))
    } else ""

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = palette.textPrimary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (dateText.isEmpty()) statusLabel else "$statusLabel • $dateText",
                color = statusColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (item.status == "CREATED" && item.htmlUrl != null) {
            Text(
                text = "Buka #${item.issueNumber ?: ""} ↗",
                color = palette.accent,
                fontSize = 12.sp,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .clickable { onOpenLink(item.htmlUrl) },
            )
        }
    }
}

private fun safeBugErrorCode(code: String?): String = when (code) {
    "GITHUB_AUTH", "GITHUB_REPO" -> "konfigurasi GitHub"
    "GITHUB_VALIDATION" -> "validasi GitHub"
    "GITHUB_RATE_LIMIT" -> "limit GitHub"
    "MAX_ATTEMPTS" -> "gagal berulang"
    "NETWORK" -> "jaringan"
    else -> "server"
}

/**
 * Reads the picked image, downscales/re-encodes to JPEG (max 1600 px, q85 —
 * far below the 15 MB storage.rules cap), then uploads under
 * `users/{uid}/bug_reports/` so the existing storage rules and the account
 * cascade cleanup cover it with zero rules changes.
 *
 * shortcut: one JPEG screenshot only; no multi-attachment or PNG fidelity.
 * Upgrade path: attachment list picker + WebP and per-attachment progress.
 */
private suspend fun uploadBugScreenshot(context: Context, uri: Uri, uid: String): String =
    withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Gagal membaca screenshot")
        val bytes = runCatching { fitScreenshotJpeg(raw) }.getOrDefault(raw)
        uploadMediaBytes("users/$uid/bug_reports/${UUID.randomUUID()}.jpg", bytes, "image/jpeg")
    }

private fun fitScreenshotJpeg(raw: ByteArray): ByteArray {
    val bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return raw
    val scale = (1600f / maxOf(bitmap.width, bitmap.height)).coerceAtMost(1f)
    val scaled = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    } else {
        bitmap
    }
    val out = ByteArrayOutputStream().use { stream ->
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, stream)
        stream.toByteArray()
    }
    if (scaled !== bitmap) bitmap.recycle()
    return out
}
