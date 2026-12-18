package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AppConfig
import com.example.model.ChatRoom
import com.example.model.DeveloperAuditLog
import com.example.model.DeveloperReport
import com.example.model.GlobalAnnouncement
import com.example.model.IxztOwnerPrivilege
import com.example.model.StoryPost
import com.example.model.UserPrivate
import com.example.model.VerifiedBadgeType
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class IxztDeveloperRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireOwner(): Pair<String, String> {
        val user = auth.currentUser
            ?: throw IllegalStateException("Sesi Google tidak aktif.")
        val email = user.email.orEmpty()
        if (!IxztOwnerPrivilege.isOwnerEmail(email)) {
            throw SecurityException("Akses ditolak: Hak akses Permanent Developer hanya milik ${IxztOwnerPrivilege.OWNER_EMAIL}")
        }
        return user.uid to email
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    fun observeAppConfig(uid: String): Flow<AppConfig> = flow {
        if (uid.isBlank()) {
            emit(AppConfig())
            return@flow
        }
        emitAll(
            db.collection("app_config").document("global").snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppConfig::class.java, ServerTimestampBehavior.ESTIMATE) ?: AppConfig()
                    } else {
                        AppConfig()
                    }
                }
                .catch { emit(AppConfig()) }
        )
    }

    fun observeAnnouncements(uid: String): Flow<List<GlobalAnnouncement>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("global_announcements")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GlobalAnnouncement::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "global_announcements")
        )
    }

    fun observeAllUsersAdmin(uid: String): Flow<List<UserPrivate>> = flow {
        if (uid.isBlank() || !IxztOwnerPrivilege.isOwnerEmail(auth.currentUser?.email)) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").snapshots()
                .map { snap ->
                    snap.toObjects(UserPrivate::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.developer }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "users")
        )
    }

    fun observeAllChatsAdmin(uid: String): Flow<List<ChatRoom>> = flow {
        if (uid.isBlank() || !IxztOwnerPrivilege.isOwnerEmail(auth.currentUser?.email)) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("chats").snapshots()
                .map { snap ->
                    snap.toObjects(ChatRoom::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastMessageAt ?: it.updatedAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "chats")
        )
    }

    fun observeAllStoriesAdmin(uid: String): Flow<List<StoryPost>> = flow {
        if (uid.isBlank() || !IxztOwnerPrivilege.isOwnerEmail(auth.currentUser?.email)) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("stories").snapshots()
                .map { snap ->
                    snap.toObjects(StoryPost::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "stories")
        )
    }

    fun observeReportsAdmin(uid: String): Flow<List<DeveloperReport>> = flow {
        if (uid.isBlank() || !IxztOwnerPrivilege.isOwnerEmail(auth.currentUser?.email)) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("developer_reports").snapshots()
                .map { snap ->
                    snap.toObjects(DeveloperReport::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "developer_reports")
        )
    }

    fun observeAuditLogsAdmin(uid: String): Flow<List<DeveloperAuditLog>> = flow {
        if (uid.isBlank() || !IxztOwnerPrivilege.isOwnerEmail(auth.currentUser?.email)) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("developer_audit_logs").snapshots()
                .map { snap ->
                    snap.toObjects(DeveloperAuditLog::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "developer_audit_logs")
        )
    }

    suspend fun submitReport(
        reporterName: String,
        targetType: String,
        targetId: String,
        targetName: String,
        reason: String
    ): Result<Unit> {
        var path = "developer_reports"
        return try {
            val uid = auth.currentUser?.uid ?: throw IllegalStateException("Harus login Google.")
            val cleanReason = reason.trim().take(1000)
            require(cleanReason.isNotBlank()) { "Alasan atau masukan tidak boleh kosong." }
            val ref = db.collection("developer_reports").document()
            path = ref.path
            ref.set(
                mapOf(
                    "reporterUid" to uid,
                    "reporterName" to reporterName.ifBlank { "Pengguna iXZT" }.take(60),
                    "targetType" to targetType.take(24),
                    "targetId" to targetId.take(128),
                    "targetName" to targetName.take(80),
                    "reason" to cleanReason,
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLog(action: String, targetId: String, detail: String) {
        runCatching {
            val (actorUid, actorEmail) = requireOwner()
            db.collection("developer_audit_logs").document().set(
                mapOf(
                    "actorUid" to actorUid,
                    "actorEmail" to actorEmail,
                    "action" to action.take(64),
                    "targetId" to targetId.take(128),
                    "detail" to detail.take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun setDeveloperModeActive(active: Boolean): Result<Unit> {
        var path = "users"
        return try {
            val (uid, _) = requireOwner()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "developerModeActive" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("public_directory").document(uid).update(
                mapOf(
                    "developerModeActive" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("DEV_MODE_TOGGLE", uid, "Mode Developer Publik: ${if (active) "ON" else "OFF"}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyUser(
        targetUid: String,
        verified: Boolean,
        badgeType: VerifiedBadgeType
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireOwner()
            val resolvedType = if (verified) badgeType.name else VerifiedBadgeType.NONE.name
            db.collection("users").document(targetUid).update(
                mapOf(
                    "verified" to verified,
                    "verifiedBadgeType" to resolvedType,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("public_directory").document(targetUid).update(
                mapOf(
                    "verified" to verified,
                    "verifiedBadgeType" to resolvedType,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("VERIFY_USER", targetUid, "verified=$verified badge=$resolvedType")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun massVerifyUsers(targetUids: List<String>, badgeType: VerifiedBadgeType): Result<Unit> {
        return try {
            requireOwner()
            val resolved = if (badgeType == VerifiedBadgeType.NONE) VerifiedBadgeType.BLUE else badgeType
            targetUids.distinct().forEach { targetUid ->
                runCatching {
                    db.collection("users").document(targetUid).update(
                        mapOf(
                            "verified" to true,
                            "verifiedBadgeType" to resolved.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    db.collection("public_directory").document(targetUid).update(
                        mapOf(
                            "verified" to true,
                            "verifiedBadgeType" to resolved.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            writeAuditLog("MASS_VERIFY_USERS", "batch", "Verified ${targetUids.size} users (${resolved.name})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users")
            Result.failure(e)
        }
    }

    suspend fun verifyChatRoom(
        chatId: String,
        verified: Boolean,
        badgeType: VerifiedBadgeType
    ): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireOwner()
            val resolvedType = if (verified) badgeType.name else VerifiedBadgeType.NONE.name
            db.collection("chats").document(chatId).update(
                mapOf(
                    "verified" to verified,
                    "verifiedBadgeType" to resolvedType,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("VERIFY_CHAT", chatId, "verified=$verified badge=$resolvedType")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun banUser(targetUid: String, banned: Boolean, reason: String): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val (ownerUid, _) = requireOwner()
            require(targetUid != ownerUid) { "Akun Permanent Owner tidak dapat di-ban." }
            db.collection("users").document(targetUid).update(
                mapOf(
                    "banned" to banned,
                    "banReason" to if (banned) reason.trim().take(240) else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("BAN_USER", targetUid, "banned=$banned reason=$reason")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun suspendUser(targetUid: String, durationHours: Long): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val (ownerUid, _) = requireOwner()
            require(targetUid != ownerUid) { "Akun Permanent Owner tidak dapat di-suspend." }
            val untilMs = if (durationHours > 0L) {
                System.currentTimeMillis() + durationHours * 3600_000L
            } else {
                0L
            }
            db.collection("users").document(targetUid).update(
                mapOf(
                    "suspendedUntilEpochMs" to untilMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("SUSPEND_USER", targetUid, "hours=$durationHours")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleShadowBan(targetUid: String, shadowBanned: Boolean): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val (ownerUid, _) = requireOwner()
            require(targetUid != ownerUid) { "Akun Permanent Owner kebal terhadap shadow-ban." }
            db.collection("users").document(targetUid).update(
                mapOf(
                    "shadowBanned" to shadowBanned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("SHADOW_BAN", targetUid, "shadowBanned=$shadowBanned")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun forceLogoutUser(targetUid: String): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireOwner()
            db.collection("users").document(targetUid).update(
                mapOf(
                    "forceLogoutAtEpochMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("FORCE_LOGOUT", targetUid, "Remote logout signal pushed")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChatForce(chatId: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireOwner()
            db.collection("chats").document(chatId).delete().await()
            writeAuditLog("DELETE_CHAT_FORCE", chatId, "Chat/Channel dihapus paksa oleh Owner")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStoryForce(storyId: String): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            requireOwner()
            db.collection("stories").document(storyId).delete().await()
            writeAuditLog("DELETE_STORY_FORCE", storyId, "Story dihapus oleh Owner")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun publishAnnouncement(
        title: String,
        body: String,
        actionLabel: String,
        actionDeepLink: String,
        imageBase64: String
    ): Result<Unit> {
        var path = "global_announcements"
        return try {
            val (ownerUid, _) = requireOwner()
            val ref = db.collection("global_announcements").document()
            path = ref.path
            ref.set(
                mapOf(
                    "authorUid" to ownerUid,
                    "title" to title.trim().ifBlank { "Pengumuman Resmi iXZT" }.take(80),
                    "body" to body.trim().take(2000),
                    "actionLabel" to actionLabel.trim().take(40),
                    "actionDeepLink" to actionDeepLink.trim().take(200),
                    "imageBase64" to imageBase64.take(250000),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("PUBLISH_ANNOUNCEMENT", ref.id, title.take(80))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit> {
        val path = "global_announcements/$announcementId"
        return try {
            requireOwner()
            db.collection("global_announcements").document(announcementId).delete().await()
            writeAuditLog("DELETE_ANNOUNCEMENT", announcementId, "Announcement deleted")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendIslandBroadcast(title: String, body: String): Result<Unit> {
        return updateAppConfig(
            updates = mapOf(
                "globalIslandTitle" to title.trim().ifBlank { "Info Resmi Developer" }.take(60),
                "globalIslandBody" to body.trim().take(200),
                "globalIslandNonce" to System.currentTimeMillis()
            ),
            auditDetail = "Dynamic Island Global Broadcast: $body"
        )
    }

    suspend fun forcePinChannel(chatId: String, pin: Boolean): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireOwner()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "forcePinned" to pin,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            updateAppConfig(
                updates = mapOf("officialPinnedChannelId" to if (pin) chatId else ""),
                auditDetail = "Force Pin Channel=$chatId ($pin)"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppConfig(updates: Map<String, Any>, auditDetail: String): Result<Unit> {
        val path = "app_config/global"
        return try {
            requireOwner()
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("app_config").document("global")
                .set(payload, SetOptions.merge())
                .await()
            writeAuditLog("UPDATE_APP_CONFIG", "global", auditDetail)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun grantVip(targetUid: String, granted: Boolean): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireOwner()
            val badgeUpdate = if (granted) VerifiedBadgeType.GOLD.name else VerifiedBadgeType.NONE.name
            db.collection("users").document(targetUid).update(
                mapOf(
                    "vipGranted" to granted,
                    "verified" to granted,
                    "verifiedBadgeType" to badgeUpdate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("public_directory").document(targetUid).update(
                mapOf(
                    "vipGranted" to granted,
                    "verified" to granted,
                    "verifiedBadgeType" to badgeUpdate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("GRANT_VIP", targetUid, "vipGranted=$granted")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun boostChannel(chatId: String, newScore: Long): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireOwner()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "boostScore" to newScore.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("BOOST_CHANNEL", chatId, "boostScore=$newScore")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun forceRenameUser(
        targetUid: String,
        newUsername: String,
        newDisplayName: String?
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireOwner()
            val cleanUser = newUsername.trim().lowercase().removePrefix("@")
                .replace(Regex("[^a-z0-9._]"), "")
                .take(24)
            require(cleanUser.matches(Regex("^[a-z0-9._]{3,24}$"))) {
                "Username harus 3–24 karakter (huruf kecil, angka, titik, underscore)."
            }
            val existingDir = db.collection("public_directory")
                .whereEqualTo("username", cleanUser)
                .get()
                .await()
            val conflict = existingDir.documents.any { it.id != targetUid }
            require(!conflict) { "Username @$cleanUser sudah digunakan oleh akun lain." }

            db.runTransaction { tx ->
                val userRef = db.collection("users").document(targetUid)
                val userSnap = tx.get(userRef)
                val oldUser = userSnap.getString("username").orEmpty().trim().lowercase().removePrefix("@")

                val newLockRef = db.collection("usernames").document(cleanUser)
                val newLockSnap = tx.get(newLockRef)
                if (newLockSnap.exists() && newLockSnap.getString("uid") != targetUid) {
                    throw IllegalStateException("Username @$cleanUser sudah diklaim oleh akun lain.")
                }

                if (oldUser.isNotBlank() && oldUser != cleanUser && oldUser.matches(Regex("^[a-z0-9._]{3,24}$"))) {
                    val oldLockRef = db.collection("usernames").document(oldUser)
                    val oldLockSnap = tx.get(oldLockRef)
                    if (oldLockSnap.exists() && oldLockSnap.getString("uid") == targetUid) {
                        tx.delete(oldLockRef)
                    }
                }

                if (!newLockSnap.exists()) {
                    tx.set(newLockRef, mapOf("uid" to targetUid, "createdAt" to FieldValue.serverTimestamp()))
                }

                val updates = mutableMapOf<String, Any>(
                    "username" to cleanUser,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!newDisplayName.isNullOrBlank()) {
                    updates["displayName"] = newDisplayName.trim().take(60)
                }
                tx.update(userRef, updates)
                tx.update(db.collection("public_directory").document(targetUid), updates)
            }.await()

            writeAuditLog("FORCE_RENAME", targetUid, "@$cleanUser / ${newDisplayName ?: "-"}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purgeExpiredStories(): Result<Int> {
        return try {
            requireOwner()
            val now = System.currentTimeMillis()
            val snap = db.collection("stories").get().await()
            var removed = 0
            for (doc in snap.documents) {
                val exp = doc.getLong("expiresAtEpochMs") ?: 0L
                val active = doc.getBoolean("active") ?: true
                if (!active || (exp in 1 until now)) {
                    doc.reference.delete().await()
                    removed++
                }
            }
            writeAuditLog("PURGE_EXPIRED_STORIES", "stories", "Purged $removed expired/inactive stories")
            Result.success(removed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "stories")
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String, status: String): Result<Unit> {
        val path = "developer_reports/$reportId"
        return try {
            requireOwner()
            db.collection("developer_reports").document(reportId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("RESOLVE_REPORT", reportId, "status=$status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserCustomFlair(targetUid: String, flair: String): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireOwner()
            val clean = flair.trim().take(40)
            db.collection("users").document(targetUid).update(
                mapOf(
                    "customFlair" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                db.collection("public_directory").document(targetUid).update(
                    mapOf(
                        "customFlair" to clean,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog("SET_CUSTOM_FLAIR", targetUid, "flair='$clean'")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun forceAddMemberToChat(chatId: String, targetUid: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireOwner()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("FORCE_ADD_MEMBER", "$chatId:$targetUid", "User $targetUid added to $chatId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun forceKickMemberFromChat(chatId: String, targetUid: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireOwner()
            val snap = db.collection("chats").document(chatId).get().await()
            val ownerId = snap.getString("ownerId").orEmpty()
            require(targetUid != ownerId) { "Pemilik room tidak dapat dikeluarkan paksa." }
            db.collection("chats").document(chatId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(targetUid),
                    "adminUids" to FieldValue.arrayRemove(targetUid),
                    "moderatorUids" to FieldValue.arrayRemove(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("FORCE_KICK_MEMBER", "$chatId:$targetUid", "User $targetUid removed from $chatId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendUserWarning(targetUid: String, message: String): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireOwner()
            val clean = message.trim().take(400)
            require(clean.isNotBlank()) { "Pesan peringatan tidak boleh kosong." }
            db.collection("users").document(targetUid).update(
                mapOf(
                    "devWarningMessage" to clean,
                    "devWarningNonce" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("SEND_USER_WARNING", targetUid, clean.take(160))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun buildFullBackupJson(
        appConfig: AppConfig,
        users: List<UserPrivate>,
        chats: List<ChatRoom>,
        stories: List<StoryPost>,
        reports: List<DeveloperReport>
    ): Result<String> {
        return try {
            requireOwner()
            val root = JSONObject().apply {
                put("exportedAtEpochMs", System.currentTimeMillis())
                put("owner", IxztOwnerPrivilege.OWNER_EMAIL)
                put("version", "0.0.1.2")
                put("appConfig", JSONObject().apply {
                    put("maintenanceMode", appConfig.maintenanceMode)
                    put("minAppVersionCode", appConfig.minAppVersionCode)
                    put("forceUpdateEnabled", appConfig.forceUpdateEnabled)
                    put("videoCallEnabled", appConfig.videoCallEnabled)
                    put("voiceCallEnabled", appConfig.voiceCallEnabled)
                    put("viewOnceEnabled", appConfig.viewOnceEnabled)
                    put("channelCreateEnabled", appConfig.channelCreateEnabled)
                    put("maxUploadMbUser", appConfig.maxUploadMbUser)
                    put("vipAllThemesFree", appConfig.vipAllThemesFree)
                    put("vipAllIconsFree", appConfig.vipAllIconsFree)
                    put("globalTickerText", appConfig.globalTickerText)
                    put("globalSlowModeSeconds", appConfig.globalSlowModeSeconds)
                    put("storyCreateEnabled", appConfig.storyCreateEnabled)
                    put("aiAssistantEnabled", appConfig.aiAssistantEnabled)
                    put("mediaUploadEnabled", appConfig.mediaUploadEnabled)
                    put("globalScreenshotBlocked", appConfig.globalScreenshotBlocked)
                    put("registrationLocked", appConfig.registrationLocked)
                    put("forcedAccentTheme", appConfig.forcedAccentTheme)
                    put("onlyVerifiedCanPostCommunity", appConfig.onlyVerifiedCanPostCommunity)
                    put("autoJoinChatIds", JSONArray(appConfig.autoJoinChatIds))
                    put("blockedKeywords", JSONArray(appConfig.blockedKeywords))
                })
                put("users", JSONArray().apply {
                    users.forEach { u ->
                        put(JSONObject().apply {
                            put("userId", u.userId)
                            put("xztId", u.xztId)
                            put("username", u.username)
                            put("displayName", u.displayName)
                            put("role", u.role)
                            put("developer", u.developer)
                            put("verified", u.verified)
                            put("verifiedBadgeType", u.verifiedBadgeType)
                            put("customFlair", u.customFlair)
                            put("banned", u.banned)
                            put("vipGranted", u.vipGranted)
                        })
                    }
                })
                put("chats", JSONArray().apply {
                    chats.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("title", c.title)
                            put("chatType", c.chatType)
                            put("ownerId", c.ownerId)
                            put("memberCount", c.memberUids.size)
                            put("verified", c.verified)
                            put("verifiedBadgeType", c.verifiedBadgeType)
                            put("systemGroup", c.systemGroup)
                            put("boostScore", c.boostScore)
                        })
                    }
                })
                put("activeStoriesCount", stories.size)
                put("reports", JSONArray().apply {
                    reports.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id)
                            put("reporterName", r.reporterName)
                            put("targetType", r.targetType)
                            put("reason", r.reason)
                            put("status", r.status)
                        })
                    }
                })
            }
            writeAuditLog("EXPORT_BACKUP_JSON", "full_snapshot", "Exported ${users.size} users, ${chats.size} chats")
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
