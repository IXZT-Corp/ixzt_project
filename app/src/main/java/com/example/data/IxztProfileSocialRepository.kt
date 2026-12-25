package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.CallSession
import com.example.model.ChatRoom
import com.example.model.ChatType
import com.example.model.ContactRequest
import com.example.model.GameType
import com.example.model.IxztOwnerPrivilege
import com.example.model.PublicProfile
import com.example.model.StoryPost
import com.example.model.UserPrivate
import com.example.model.UsernameCheckResult
import com.example.model.VerifiedBadgeType
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class IxztProfileSocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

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

    fun observeUserPrivate(uid: String): Flow<UserPrivate?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserPrivate::class.java, ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observePublicDirectory(uid: String): Flow<List<PublicProfile>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("public_directory")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "public_directory")
        )
    }

    fun observeStories(uid: String): Flow<List<StoryPost>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("stories")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    val now = System.currentTimeMillis()
                    snap.toObjects(StoryPost::class.java, ServerTimestampBehavior.ESTIMATE)
                        .filter { it.expiresAtEpochMs > now }
                        .sortedWith(
                            compareByDescending<StoryPost> { it.globalDevStatus }
                                .thenByDescending { it.boosted }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .logFirestoreErrors(uid, OperationType.LIST, "stories")
        )
    }

    suspend fun ensureUserProvisioned(
        user: FirebaseUser,
        chatRepository: IxztChatRepository
    ): Result<Unit> {
        val uid = user.uid
        return try {
            val userRef = db.collection("users").document(uid)
            val publicRef = db.collection("public_directory").document(uid)
            val snap = userRef.get().await()
            val rawName = user.displayName?.takeIf { it.isNotBlank() } ?: "iXZT User"
            val handleSeed = rawName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "user" }
            val shortHash = (uid.hashCode().toUInt().toLong() % 10000L).toString().padStart(4, '0')
            val xztId = "XZT-$shortHash"
            val username = "${handleSeed.take(12)}_$shortHash"

            val isPermanentOwner = IxztOwnerPrivilege.isOwnerEmail(user.email)
            val configSnap = runCatching { db.collection("app_config").document("global").get().await() }.getOrNull()
            val regLocked = configSnap?.getBoolean("registrationLocked") == true
            val regLockMessage = configSnap?.getString("registrationLockedMessage").orEmpty()
            val pinnedOfficialId = configSnap?.getString("officialPinnedChannelId").orEmpty()
            val autoJoinIds = (configSnap?.get("autoJoinChatIds") as? List<*>)
                ?.filterIsInstance<String>()
                .orEmpty()

            if (!snap.exists() && regLocked && !isPermanentOwner) {
                return Result.failure(
                    IllegalStateException(
                        "REGISTRATION_LOCKED:${regLockMessage.ifBlank { "Pendaftaran pengguna baru sedang dikunci sementara oleh Developer." }}"
                    )
                )
            }

            val ownerSnapshot = runCatching {
                db.collection("public_directory")
                    .whereEqualTo("discoverable", true)
                    .whereEqualTo("developer", true)
                    .get()
                    .await()
                    .documents
                    .firstOrNull()
            }.getOrNull()
            val ownerUid = ownerSnapshot?.id
            val initialContacts = if (!isPermanentOwner && ownerUid != null && ownerUid != uid) {
                listOf(ownerUid)
            } else {
                emptyList()
            }

            if (!snap.exists()) {
                val userPayload = mapOf(
                    "userId" to uid,
                    "xztId" to xztId,
                    "username" to username,
                    "displayName" to rawName.take(60),
                    "email" to (user.email ?: "").take(160),
                    "bio" to if (isPermanentOwner) "Permanent Owner & Developer • iXZT" else "Terhubung lewat iXZT • iOS 17 Experience",
                    "avatarEmoji" to if (isPermanentOwner) "👑" else "⚡",
                    "avatarPhotoBase64" to "",
                    "bannerPhotoBase64" to "",
                    "ghostMode" to false,
                    "antiDeleteEnabled" to true,
                    "readReceiptsEnabled" to true,
                    "lastSeenVisibility" to "EVERYONE",
                    "avatarVisibility" to "EVERYONE",
                    "bioVisibility" to "EVERYONE",
                    "groupAddPermission" to "EVERYONE",
                    "chatLockPin" to "",
                    "accentTheme" to "IOS_BLUE",
                    "bubbleStyle" to "SOLID",
                    "bubbleCornerRadius" to 18L,
                    "wallpaperId" to "OLED_PURE",
                    "darkModeEnabled" to true,
                    "blockedUserIds" to emptyList<String>(),
                    "pinnedChatIds" to emptyList<String>(),
                    "contactUids" to initialContacts,
                    "directChatPermission" to "EVERYONE",
                    "appLanguage" to "id",
                    "customLists" to listOf("Teman|FRIENDS|👥", "Kerja|WORK|💼"),
                    "settingsBlobJson" to "",
                    "role" to if (isPermanentOwner) IxztOwnerPrivilege.ROLE_PERMANENT_DEVELOPER else "USER",
                    "developer" to isPermanentOwner,
                    "developerModeActive" to true,
                    "verified" to isPermanentOwner,
                    "verifiedBadgeType" to if (isPermanentOwner) VerifiedBadgeType.BLUE.name else VerifiedBadgeType.NONE.name,
                    "banned" to false,
                    "banReason" to "",
                    "suspendedUntilEpochMs" to 0L,
                    "shadowBanned" to false,
                    "forceLogoutAtEpochMs" to 0L,
                    "vipGranted" to isPermanentOwner,
                    "customFlair" to "",
                    "devWarningMessage" to "",
                    "devWarningNonce" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(userPayload).await()

                // Atomically reserve unique @username in /usernames/{handle}
                runCatching {
                    val lockRef = db.collection("usernames").document(username)
                    db.runTransaction { tx ->
                        val existing = tx.get(lockRef)
                        if (!existing.exists()) {
                            tx.set(lockRef, mapOf("uid" to uid, "createdAt" to FieldValue.serverTimestamp()))
                        }
                    }.await()
                }

                val publicPayload = mapOf(
                    "userId" to uid,
                    "xztId" to xztId,
                    "username" to username,
                    "displayName" to rawName.take(60),
                    "bio" to if (isPermanentOwner) "Permanent Developer • iXZT" else "Terhubung lewat iXZT",
                    "avatarEmoji" to if (isPermanentOwner) "👑" else "⚡",
                    "avatarPhotoBase64" to "",
                    "bannerPhotoBase64" to "",
                    "onlineStatus" to "ONLINE",
                    "discoverable" to true,
                    "directChatPermission" to "EVERYONE",
                    "developer" to isPermanentOwner,
                    "developerModeActive" to true,
                    "verified" to isPermanentOwner,
                    "verifiedBadgeType" to if (isPermanentOwner) VerifiedBadgeType.BLUE.name else VerifiedBadgeType.NONE.name,
                    "vipGranted" to isPermanentOwner,
                    "customFlair" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                runCatching { publicRef.set(publicPayload).await() }

                // Provision the user's personal @ai Space and Saved Cloud Vault safely
                runCatching {
                    val existingChats = db.collection("chats").whereArrayContains("memberUids", uid).get().await()
                    if (existingChats.isEmpty) {
                        chatRepository.createChatRoom(
                            title = "iXZT @ai Assistant",
                            chatType = ChatType.AI_SPACE,
                            memberUids = listOf(uid),
                            avatarEmoji = "✨",
                            welcomeText = "Halo $rawName! Ketik @ai kapan saja untuk merangkum chat, menerjemahkan bahasa, atau mencari ide instan."
                        )
                        chatRepository.createChatRoom(
                            title = "Saved Cloud Vault",
                            chatType = ChatType.SAVED,
                            memberUids = listOf(uid),
                            avatarEmoji = "🔐",
                            welcomeText = "Ruang catatan pribadi tersinkronisasi ke Cloud. Gunakan Watch Party, Voice Note, atau kirim file di sini."
                        )
                    }
                }
            } else if (isPermanentOwner) {
                val existingRole = snap.getString("role")
                val existingDev = snap.getBoolean("developer") ?: false
                val existingVer = snap.getBoolean("verified") ?: false
                if (existingRole != IxztOwnerPrivilege.ROLE_PERMANENT_DEVELOPER || !existingDev || !existingVer) {
                    userRef.update(
                        mapOf(
                            "role" to IxztOwnerPrivilege.ROLE_PERMANENT_DEVELOPER,
                            "developer" to true,
                            "verified" to true,
                            "verifiedBadgeType" to VerifiedBadgeType.BLUE.name,
                            "vipGranted" to true,
                            "banned" to false,
                            "shadowBanned" to false,
                            "suspendedUntilEpochMs" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val pubSnap = runCatching { publicRef.get().await() }.getOrNull()
                if (pubSnap == null || !pubSnap.exists()) {
                    runCatching {
                        publicRef.set(
                            mapOf(
                                "userId" to uid,
                                "xztId" to (snap.getString("xztId") ?: xztId),
                                "username" to (snap.getString("username") ?: username),
                                "displayName" to (snap.getString("displayName") ?: rawName.take(60)),
                                "bio" to (snap.getString("bio") ?: "Permanent Developer • iXZT"),
                                "avatarEmoji" to (snap.getString("avatarEmoji") ?: "👑"),
                                "avatarPhotoBase64" to (snap.getString("avatarPhotoBase64") ?: ""),
                                "bannerPhotoBase64" to (snap.getString("bannerPhotoBase64") ?: ""),
                                "onlineStatus" to "ONLINE",
                                "discoverable" to true,
                                "directChatPermission" to "EVERYONE",
                                "developer" to true,
                                "developerModeActive" to (snap.getBoolean("developerModeActive") ?: true),
                                "verified" to true,
                                "verifiedBadgeType" to VerifiedBadgeType.BLUE.name,
                                "vipGranted" to true,
                                "customFlair" to (snap.getString("customFlair") ?: ""),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                } else {
                    runCatching {
                        publicRef.update(
                            mapOf(
                                "developer" to true,
                                "verified" to true,
                                "verifiedBadgeType" to VerifiedBadgeType.BLUE.name,
                                "vipGranted" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            } else {
                // Ensure existing regular users have public_directory doc and owner contact
                val pubSnap = runCatching { publicRef.get().await() }.getOrNull()
                if (pubSnap == null || !pubSnap.exists()) {
                    runCatching {
                        publicRef.set(
                            mapOf(
                                "userId" to uid,
                                "xztId" to (snap.getString("xztId") ?: xztId),
                                "username" to (snap.getString("username") ?: username),
                                "displayName" to (snap.getString("displayName") ?: rawName.take(60)),
                                "bio" to (snap.getString("bio") ?: "Terhubung lewat iXZT"),
                                "avatarEmoji" to (snap.getString("avatarEmoji") ?: "⚡"),
                                "avatarPhotoBase64" to (snap.getString("avatarPhotoBase64") ?: ""),
                                "bannerPhotoBase64" to (snap.getString("bannerPhotoBase64") ?: ""),
                                "onlineStatus" to "ONLINE",
                                "discoverable" to true,
                                "directChatPermission" to (snap.getString("directChatPermission") ?: "EVERYONE"),
                                "developer" to false,
                                "developerModeActive" to false,
                                "verified" to false,
                                "verifiedBadgeType" to VerifiedBadgeType.NONE.name,
                                "vipGranted" to false,
                                "customFlair" to "",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                if (ownerUid != null && ownerUid != uid) {
                    val currentContacts = (snap.get("contactUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                    if (!currentContacts.contains(ownerUid)) {
                        runCatching {
                            userRef.update(
                                mapOf(
                                    "contactUids" to FieldValue.arrayUnion(ownerUid),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            }

            // Guarantee automatic membership in Official Group ("iXZT komunitas"), Official Channel ("iXZT - OFFICIAL"), and autoJoinChatIds
            chatRepository.ensureJoinedOfficialChannelAndAutoJoin(
                uid = uid,
                isOwner = isPermanentOwner,
                officialPinnedChannelId = pinnedOfficialId,
                autoJoinChatIds = autoJoinIds
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateUserSettings(fields: Map<String, Any>): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(payload).await()

            val publicKeys = setOf(
                "displayName", "username", "bio", "avatarEmoji",
                "avatarPhotoBase64", "bannerPhotoBase64", "xztId", "directChatPermission",
                "developerModeActive"
            )
            val publicUpdates = fields.filterKeys { it in publicKeys }.toMutableMap()
            if (fields.containsKey("ghostMode")) {
                val ghost = fields["ghostMode"] as? Boolean ?: false
                publicUpdates["onlineStatus"] = if (ghost) "HIDDEN" else "ONLINE"
            }
            if (publicUpdates.isNotEmpty()) {
                publicUpdates["updatedAt"] = FieldValue.serverTimestamp()
                db.collection("public_directory").document(uid).update(publicUpdates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimUsernameAndUpdateProfile(
        previousUsername: String,
        newUsername: String,
        otherFields: Map<String, Any>
    ): Result<Unit> {
        var path = "usernames"
        return try {
            val uid = requireUserId()
            val cleanNew = newUsername.trim().lowercase().removePrefix("@")
            val cleanOld = previousUsername.trim().lowercase().removePrefix("@")
            if (!cleanNew.matches(Regex("^[a-z0-9._]{3,24}$"))) {
                return Result.failure(IllegalArgumentException("Username harus 3–24 karakter (huruf kecil, angka, titik, underscore)."))
            }
            path = "usernames/$cleanNew"

            db.runTransaction { tx ->
                val newLockRef = db.collection("usernames").document(cleanNew)
                val newLockSnap = tx.get(newLockRef)
                val ownerUid = newLockSnap.getString("uid")
                if (newLockSnap.exists() && ownerUid != null && ownerUid != uid) {
                    throw IllegalStateException("Username @$cleanNew sudah dipakai oleh pengguna lain.")
                }

                if (cleanOld.isNotBlank() && cleanOld != cleanNew && cleanOld.matches(Regex("^[a-z0-9._]{3,24}$"))) {
                    val oldLockRef = db.collection("usernames").document(cleanOld)
                    val oldSnap = tx.get(oldLockRef)
                    if (oldSnap.exists() && oldSnap.getString("uid") == uid) {
                        tx.delete(oldLockRef)
                    }
                }

                if (!newLockSnap.exists()) {
                    tx.set(
                        newLockRef,
                        mapOf(
                            "uid" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val now = FieldValue.serverTimestamp()
                val userUpdates = otherFields.toMutableMap().apply {
                    put("username", cleanNew)
                    put("updatedAt", now)
                }
                tx.update(db.collection("users").document(uid), userUpdates)

                val publicKeys = setOf(
                    "displayName", "username", "bio", "avatarEmoji",
                    "avatarPhotoBase64", "bannerPhotoBase64", "xztId", "directChatPermission",
                    "developerModeActive"
                )
                val publicUpdates = userUpdates.filterKeys { it in publicKeys }.toMutableMap()
                if (publicUpdates.isNotEmpty()) {
                    publicUpdates["updatedAt"] = now
                    tx.update(db.collection("public_directory").document(uid), publicUpdates)
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun scheduleMessage(chatId: String, text: String, scheduledForEpochMs: Long): Result<Unit> {
        var path = "users/scheduled_messages"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("scheduled_messages").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "chatId" to chatId,
                    "text" to text.trim().take(4000),
                    "scheduledForEpochMs" to scheduledForEpochMs,
                    "status" to "PENDING",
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

    suspend fun markScheduledSentOrCancelled(scheduledId: String, status: String): Result<Unit> {
        var path = "users/scheduled_messages/$scheduledId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/scheduled_messages/$scheduledId"
            db.collection("users").document(uid).collection("scheduled_messages").document(scheduledId)
                .update(
                    mapOf(
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWatchParty(
        chatId: String,
        url: String,
        title: String,
        playing: Boolean,
        positionMs: Long
    ): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "watchPartyUrl" to url.take(500),
                    "watchPartyTitle" to title.take(120),
                    "watchPartyPlaying" to playing,
                    "watchPartyPositionMs" to positionMs.coerceAtLeast(0L),
                    "watchPartyUpdatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMiniGame(
        chatId: String,
        gameType: GameType,
        gameState: String,
        turnUid: String,
        scoreSummary: String
    ): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "activeGameType" to gameType.name,
                    "activeGameState" to gameState.take(1000),
                    "activeGameTurnUid" to turnUid.take(128),
                    "activeGameScoreSummary" to scoreSummary.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createStory(
        authorName: String,
        authorAvatarEmoji: String,
        caption: String,
        musicTitle: String,
        musicArtist: String,
        backgroundPreset: String,
        fontStyle: String = "DISPLAY",
        imageBase64: String = "",
        globalDevStatus: Boolean = false,
        authorVerified: Boolean = false,
        authorVerifiedBadgeType: String = "NONE",
        authorDevVisible: Boolean = false
    ): Result<Unit> {
        var path = "stories"
        return try {
            val uid = requireUserId()
            val ref = db.collection("stories").document()
            path = ref.path
            val expiresAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
            ref.set(
                mapOf(
                    "authorUid" to uid,
                    "authorName" to authorName.ifBlank { "iXZT User" }.take(60),
                    "authorAvatarEmoji" to authorAvatarEmoji.take(16),
                    "caption" to caption.take(280),
                    "musicTitle" to musicTitle.take(100),
                    "musicArtist" to musicArtist.take(80),
                    "backgroundPreset" to backgroundPreset.take(32),
                    "fontStyle" to fontStyle.take(32),
                    "imageBase64" to imageBase64.take(395000),
                    "viewerUids" to emptyList<String>(),
                    "boosted" to false,
                    "active" to true,
                    "globalDevStatus" to globalDevStatus,
                    "authorVerified" to authorVerified,
                    "authorVerifiedBadgeType" to authorVerifiedBadgeType,
                    "authorDevVisible" to authorDevVisible,
                    "expiresAtEpochMs" to expiresAt,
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

    suspend fun boostStory(storyId: String, boosted: Boolean): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            requireUserId()
            db.collection("stories").document(storyId).update(
                mapOf(
                    "boosted" to boosted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStory(storyId: String): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            requireUserId()
            db.collection("stories").document(storyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markStoryViewed(storyId: String, ghostMode: Boolean): Result<Unit> {
        if (ghostMode) return Result.success(Unit)
        val path = "stories/$storyId"
        return try {
            val uid = requireUserId()
            db.collection("stories").document(storyId).update(
                mapOf(
                    "viewerUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startCallSession(
        chat: ChatRoom,
        callerName: String,
        callType: String
    ): Result<String> {
        var path = "calls"
        return try {
            val uid = requireUserId()
            val ref = db.collection("calls").document()
            path = ref.path
            val callee = chat.memberUids.firstOrNull { it != uid } ?: uid
            val participants = chat.memberUids.ifEmpty { listOf(uid) }.take(10)
            ref.set(
                mapOf(
                    "chatId" to chat.id,
                    "callerUid" to uid,
                    "callerName" to callerName.ifBlank { "iXZT Caller" }.take(60),
                    "calleeUid" to callee,
                    "participantUids" to participants,
                    "callType" to callType,
                    "status" to "ACTIVE",
                    "offerSdp" to "v=0\no=- ${System.currentTimeMillis()} 2 IN IP4 127.0.0.1\ns=iXZT-WebRTC",
                    "answerSdp" to "",
                    "muted" to false,
                    "videoEnabled" to (callType == "VIDEO"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCallSession(
        callId: String,
        status: String? = null,
        muted: Boolean? = null,
        videoEnabled: Boolean? = null
    ): Result<Unit> {
        val path = "calls/$callId"
        return try {
            requireUserId()
            val map = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            status?.let { map["status"] = it }
            muted?.let { map["muted"] = it }
            videoEnabled?.let { map["videoEnabled"] = it }
            db.collection("calls").document(callId).update(map).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun checkUsernameAvailability(rawUsername: String): UsernameCheckResult {
        val clean = rawUsername.trim().lowercase().removePrefix("@")
        if (!clean.matches(Regex("^[a-z0-9._]{3,24}$"))) {
            return UsernameCheckResult.Invalid
        }
        // Belum login bukan berarti username dipakai; tetap bukan Available (claim tetap tertutup).
        val uid = auth.currentUser?.uid
            ?: return UsernameCheckResult.NotLoggedIn
        return try {
            val lockSnap = db.collection("usernames").document(clean).get().await()
            if (lockSnap.exists()) {
                val ownerUid = lockSnap.getString("uid")
                return if (ownerUid == uid) UsernameCheckResult.Available else UsernameCheckResult.Taken
            }
            // Fallback verification against legacy directory entries without lock doc
            val dirSnap = db.collection("public_directory")
                .whereEqualTo("discoverable", true)
                .whereEqualTo("username", clean)
                .get()
                .await()
            if (dirSnap.documents.all { it.id == uid }) {
                UsernameCheckResult.Available
            } else {
                UsernameCheckResult.Taken
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // FAIL-CLOSED: Jika query gagal, jangan anggap username tersedia.
            // Kembalikan Taken sehingga UI tidak akanizinkan claim.
            handleFirestoreError(e, OperationType.GET, "usernames/$clean")
            UsernameCheckResult.Taken
        }
    }

    /**
     * Atomic username reservation (IXZT-SEC-005).
     * Memeriksa ketersediaan dan menyimpan username dalam satu Firestore transaction.
     * Hanya satu pengguna yang dapat claim username yang sama — race condition dicegah.
     * Fail-closed: jika transaksi gagal, username dianggap tidak tersedia.
     */
    suspend fun reserveUsernameAtomically(
        newUsername: String,
        previousUsername: String? = null,
        otherFields: Map<String, Any> = emptyMap()
    ): Result<Unit> {
        var path = "usernames"
        return try {
            val uid = requireUserId()
            val cleanNew = newUsername.trim().lowercase().removePrefix("@")
            val cleanOld = previousUsername?.trim().lowercase().removePrefix("@") ?: ""
            if (!cleanNew.matches(Regex("^[a-z0-9._]{3,24}$"))) {
                return Result.failure(IllegalArgumentException("Username harus 3–24 karakter (huruf kecil, angka, titik, underscore)."))
            }
            path = "usernames/$cleanNew"

            db.runTransaction { tx ->
                // Cek apakah username baru sudah digunakan oleh pengguna lain
                val newLockRef = db.collection("usernames").document(cleanNew)
                val newLockSnap = tx.get(newLockRef)
                val existingUid = newLockSnap.getString("uid")
                if (newLockSnap.exists() && existingUid != null && existingUid != uid) {
                    throw IllegalStateException("Username @$cleanNew sudah dipakai oleh pengguna lain.")
                }

                // Hapus lock lama jika mengganti username
                if (cleanOld.isNotBlank() && cleanOld != cleanNew && cleanOld.matches(Regex("^[a-z0-9._]{3,24}$"))) {
                    val oldLockRef = db.collection("usernames").document(cleanOld)
                    val oldSnap = tx.get(oldLockRef)
                    if (oldSnap.exists() && oldSnap.getString("uid") == uid) {
                        tx.delete(oldLockRef)
                    }
                }

                // Buat lock baru jika belum ada
                if (!newLockSnap.exists()) {
                    tx.set(
                        newLockRef,
                        mapOf(
                            "uid" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // Update user private profile
                val now = FieldValue.serverTimestamp()
                val userUpdates = otherFields.toMutableMap().apply {
                    put("username", cleanNew)
                    put("updatedAt", now)
                }
                tx.update(db.collection("users").document(uid), userUpdates)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun findPublicProfileByUsername(rawUsername: String): PublicProfile? {
        val clean = rawUsername.trim().lowercase().removePrefix("@")
        if (clean.isBlank()) return null
        return try {
            requireUserId()
            val snap = db.collection("public_directory")
                .whereEqualTo("discoverable", true)
                .whereEqualTo("username", clean)
                .get()
                .await()
            snap.documents.firstOrNull()?.toObject(PublicProfile::class.java, ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    fun observeContactRequests(uid: String): Flow<List<ContactRequest>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val incoming = db.collection("contact_requests")
            .whereEqualTo("toUid", uid)
            .snapshots()
            .map { it.toObjects(ContactRequest::class.java, ServerTimestampBehavior.ESTIMATE) }
        val outgoing = db.collection("contact_requests")
            .whereEqualTo("fromUid", uid)
            .snapshots()
            .map { it.toObjects(ContactRequest::class.java, ServerTimestampBehavior.ESTIMATE) }

        emitAll(
            combine(incoming, outgoing) { inc, out ->
                (inc + out).distinctBy { it.id }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }.logFirestoreErrors(uid, OperationType.LIST, "contact_requests")
        )
    }

    suspend fun sendContactRequest(fromUser: UserPrivate, toPeer: PublicProfile): Result<Unit> {
        var path = "contact_requests"
        return try {
            val uid = requireUserId()
            val reqId = "${uid}_${toPeer.userId}".take(128)
            val ref = db.collection("contact_requests").document(reqId)
            path = ref.path
            ref.set(
                mapOf(
                    "fromUid" to uid,
                    "fromName" to fromUser.displayName.ifBlank { "iXZT User" }.take(60),
                    "fromUsername" to fromUser.username.take(40),
                    "fromAvatarEmoji" to fromUser.avatarEmoji.take(16),
                    "toUid" to toPeer.userId,
                    "toName" to toPeer.displayName.take(60),
                    "toUsername" to toPeer.username.take(40),
                    "status" to "PENDING",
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

    suspend fun respondContactRequest(request: ContactRequest, accept: Boolean): Result<Unit> {
        val path = "contact_requests/${request.id}"
        return try {
            val uid = requireUserId()
            val status = if (accept) "ACCEPTED" else "DECLINED"
            db.collection("contact_requests").document(request.id)
                .update(
                    mapOf(
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            if (accept) {
                val peerUid = if (request.fromUid == uid) request.toUid else request.fromUid
                db.collection("users").document(uid)
                    .update(
                        mapOf(
                            "contactUids" to FieldValue.arrayUnion(peerUid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(context: Context, currentUsername: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"

            suspend fun deleteDocRefs(refs: List<com.google.firebase.firestore.DocumentReference>) {
                refs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it) }
                    batch.commit().await()
                }
            }

            // 1. Delete user subcollections
            val scheduledSnap = runCatching {
                db.collection("users").document(uid).collection("scheduled_messages").get().await()
            }.getOrNull()
            scheduledSnap?.documents?.map { it.reference }?.let { if (it.isNotEmpty()) deleteDocRefs(it) }

            val vaultSnap = runCatching {
                db.collection("users").document(uid).collection("anti_delete_vault").get().await()
            }.getOrNull()
            vaultSnap?.documents?.map { it.reference }?.let { if (it.isNotEmpty()) deleteDocRefs(it) }

            // 2. Release atomic @username reservation
            val cleanUser = currentUsername.trim().lowercase().removePrefix("@")
            if (cleanUser.matches(Regex("^[a-z0-9._]{3,24}$"))) {
                runCatching {
                    val lockSnap = db.collection("usernames").document(cleanUser).get().await()
                    if (lockSnap.exists() && lockSnap.getString("uid") == uid) {
                        db.collection("usernames").document(cleanUser).delete().await()
                    }
                }
            }

            // 3. Delete user stories, contact requests, and calls
            val storyDocs = runCatching {
                db.collection("stories").whereEqualTo("authorUid", uid).get().await().documents
            }.getOrNull().orEmpty()
            if (storyDocs.isNotEmpty()) deleteDocRefs(storyDocs.map { it.reference })

            val reqFromDocs = runCatching {
                db.collection("contact_requests").whereEqualTo("fromUid", uid).get().await().documents
            }.getOrNull().orEmpty()
            val reqToDocs = runCatching {
                db.collection("contact_requests").whereEqualTo("toUid", uid).get().await().documents
            }.getOrNull().orEmpty()
            val allReqRefs = (reqFromDocs + reqToDocs).distinctBy { it.id }.map { it.reference }
            if (allReqRefs.isNotEmpty()) deleteDocRefs(allReqRefs)

            val callDocs = runCatching {
                db.collection("calls").whereArrayContains("participantUids", uid).get().await().documents
            }.getOrNull().orEmpty()
            if (callDocs.isNotEmpty()) deleteDocRefs(callDocs.map { it.reference })

            // 4. Clean personal SAVED vaults & leave public/community rooms
            val chatDocs = runCatching {
                db.collection("chats").whereArrayContains("memberUids", uid).get().await().documents
            }.getOrNull().orEmpty()
            chatDocs.forEach { doc ->
                runCatching {
                    val chatType = doc.getString("chatType").orEmpty()
                    val ownerId = doc.getString("ownerId").orEmpty()
                    if ((chatType == "SAVED" || chatType == "AI_SPACE") && ownerId == uid) {
                        val msgs = runCatching {
                            doc.reference.collection("messages").get().await().documents
                        }.getOrNull().orEmpty()
                        if (msgs.isNotEmpty()) deleteDocRefs(msgs.map { it.reference })
                        doc.reference.delete().await()
                    } else if (doc.getBoolean("publicChannel") == true) {
                        doc.reference.update(
                            mapOf(
                                "memberUids" to FieldValue.arrayRemove(uid),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }

            // 5. Delete public directory, private profile, and local encrypted secrets
            db.collection("public_directory").document(uid).delete().await()
            db.collection("users").document(uid).delete().await()
            com.example.core.SecureStorage.clearUserSecrets(context, uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
