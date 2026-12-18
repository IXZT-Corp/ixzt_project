package com.example.core

/**
 * Pure-Kotlin PII & sensitive identifier masker for Logcat safety.
 * Keeps logs free of emails, handles, phone numbers, and Firestore document/user IDs.
 */
object PiiMasker {
    private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val HANDLE_REGEX = Regex("(?<![A-Za-z0-9._%+-])@[A-Za-z0-9._]{3,24}")
    private val PATH_ID_REGEX = Regex(
        "(users|public_directory|usernames|chats|stories|calls|contact_requests|anti_delete_vault|reports|audit_logs|messages|scheduled_messages)/([^/\\s]+)"
    )
    private val UID_TOKEN_REGEX = Regex("\\b(?=[A-Za-z0-9_-]{20,36}\\b)(?=.*[0-9])(?=.*[A-Za-z])[A-Za-z0-9_-]{20,36}\\b")
    private val PHONE_REGEX = Regex("(?<!\\w)\\+?[0-9]{9,15}(?!\\w)")

    fun maskPath(path: String?): String {
        if (path.isNullOrBlank()) return ""
        return PATH_ID_REGEX.replace(path) { match ->
            "${match.groupValues[1]}/[ID]"
        }.let { sanitize(it) }
    }

    fun sanitize(text: String?): String {
        if (text.isNullOrBlank()) return ""
        var out = EMAIL_REGEX.replace(text, "[EMAIL]")
        out = HANDLE_REGEX.replace(out, "@[HANDLE]")
        out = PATH_ID_REGEX.replace(out) { match -> "${match.groupValues[1]}/[ID]" }
        out = UID_TOKEN_REGEX.replace(out, "[ID]")
        out = PHONE_REGEX.replace(out, "[PHONE]")
        return out
    }
}
