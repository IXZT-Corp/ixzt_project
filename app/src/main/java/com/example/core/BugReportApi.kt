package com.example.core

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * HTTPS client for the Report Bug beta endpoint (Cloud Function `reportBug`).
 * Sends the Firebase ID token as a Bearer header. Never logs the token or the
 * report payload — bug descriptions and screenshot URLs must not reach Logcat.
 *
 * Server-side limits mirror [BugReportLimits]; keep both in sync when changing.
 */
object BugReportLimits {
    const val TITLE_MIN = 5
    const val TITLE_MAX = 200
    const val DESCRIPTION_MIN = 10
    const val DESCRIPTION_MAX = 5000
    const val LONG_TEXT_MAX = 4000 // steps / expected / actual
}

// shortcut: endpoint hardcoded — AppConfig has no remote field for API URLs.
// Upgrade path: add appConfig.bugReportEndpoint and resolve it from AppConfig.
private const val REPORT_ENDPOINT =
    "https://us-central1-ai-studio-android-ixzt-ed82b6d6-d029-425b-a64c-785477b25ada.cloudfunctions.net/reportBug"

data class BugReportSubmission(
    val title: String,
    val description: String,
    val steps: String?,
    val expected: String?,
    val actual: String?,
    val screenshotUrl: String?,
    val appVersion: String,
    val deviceModel: String,
)

data class BugReportAccepted(
    val reportId: String,
    val status: String,
    val issueNumber: Int?,
    val htmlUrl: String?,
    val duplicate: Boolean,
)

/** Strips control characters except newline/tab, then trims. Shared by form + payload. */
fun sanitizeBugText(value: String): String =
    value.replace(Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]"), "").trim()

/**
 * Client-side validation: returns field-key -> Indonesian error message.
 * Empty map means the form is valid. The server re-validates strictly.
 */
fun validateBugReport(
    title: String,
    description: String,
    steps: String,
    expected: String,
    actual: String,
): Map<String, String> {
    val errors = mutableMapOf<String, String>()
    val t = sanitizeBugText(title)
    val d = sanitizeBugText(description)
    if (t.length < BugReportLimits.TITLE_MIN) {
        errors["title"] = "Judul minimal ${BugReportLimits.TITLE_MIN} karakter"
    } else if (t.length > BugReportLimits.TITLE_MAX) {
        errors["title"] = "Judul maksimal ${BugReportLimits.TITLE_MAX} karakter"
    }
    if (d.length < BugReportLimits.DESCRIPTION_MIN) {
        errors["description"] = "Deskripsi minimal ${BugReportLimits.DESCRIPTION_MIN} karakter"
    } else if (d.length > BugReportLimits.DESCRIPTION_MAX) {
        errors["description"] = "Deskripsi maksimal ${BugReportLimits.DESCRIPTION_MAX} karakter"
    }
    if (sanitizeBugText(steps).length > BugReportLimits.LONG_TEXT_MAX) {
        errors["steps"] = "Maksimal ${BugReportLimits.LONG_TEXT_MAX} karakter"
    }
    if (sanitizeBugText(expected).length > BugReportLimits.LONG_TEXT_MAX) {
        errors["expected"] = "Maksimal ${BugReportLimits.LONG_TEXT_MAX} karakter"
    }
    if (sanitizeBugText(actual).length > BugReportLimits.LONG_TEXT_MAX) {
        errors["actual"] = "Maksimal ${BugReportLimits.LONG_TEXT_MAX} karakter"
    }
    return errors
}

/**
 * POSTs the report to the `reportBug` Cloud Function with the current user's
 * ID token. Result failure messages are user-safe Indonesian text — they never
 * contain the token, raw server errors, or payload content.
 */
suspend fun submitBugReport(submission: BugReportSubmission): Result<BugReportAccepted> =
    withContext(Dispatchers.IO) {
        val token = try {
            FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token
        } catch (e: Exception) {
            null
        }
        if (token.isNullOrBlank()) {
            return@withContext Result.failure(IOException("Sesi tidak valid — masuk ulang lalu coba lagi"))
        }

        val body = JSONObject().apply {
            put("title", submission.title)
            put("description", submission.description)
            submission.steps?.takeIf { it.isNotBlank() }?.let { put("steps", it) }
            submission.expected?.takeIf { it.isNotBlank() }?.let { put("expected", it) }
            submission.actual?.takeIf { it.isNotBlank() }?.let { put("actual", it) }
            submission.screenshotUrl?.let { put("screenshotUrl", it) }
            put("appVersion", submission.appVersion)
            put("deviceModel", submission.deviceModel)
        }.toString()

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(REPORT_ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(text) }.getOrNull()

            if ((code == 200 || code == 202) && json != null && json.has("reportId")) {
                Result.success(
                    BugReportAccepted(
                        reportId = json.getString("reportId"),
                        status = json.optString("status", "PENDING"),
                        issueNumber = if (json.isNull("issueNumber")) null else json.optInt("issueNumber").takeIf { it > 0 },
                        htmlUrl = if (json.isNull("htmlUrl")) null else json.optString("htmlUrl").takeIf { it.isNotBlank() },
                        duplicate = json.optBoolean("duplicate", false),
                    )
                )
            } else {
                val message = when (code) {
                    400 -> "Isi laporan tidak valid — periksa kembali"
                    401 -> "Sesi berakhir — masuk ulang lalu coba lagi"
                    429 -> "Terlalu banyak laporan — tunggu beberapa menit"
                    else -> "Server sedang bermasalah — coba lagi nanti"
                }
                Result.failure(IOException(message))
            }
        } catch (e: IOException) {
            Result.failure(IOException("Tidak ada koneksi atau timeout — coba lagi"))
        } catch (e: Exception) {
            Result.failure(IOException("Gagal mengirim laporan — coba lagi"))
        } finally {
            conn?.disconnect()
        }
    }
