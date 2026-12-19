package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.core.OperationType
import com.example.core.PiiMasker
import com.example.core.handleFirestoreError
import com.example.model.CallSession
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.ChatType
import com.example.model.DeletedVaultItem
import com.example.model.IxztOwnerPrivilege
import com.example.model.MessageType
import com.example.model.ScheduledMessage
import com.example.model.VerifiedBadgeType
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class IxztChatRepository(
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

    fun observeChats(uid: String): Flow<List<ChatRoom>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("chats")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatRoom::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastMessageAt ?: it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "chats")
        )
    }

    fun observePublicChannels(uid: String): Flow<List<ChatRoom>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("chats")
                .whereEqualTo("publicChannel", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatRoom::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "chats")
        )
    }

    fun observeMessages(chatId: String, uid: String): Flow<List<ChatMessage>> = flow {
        if (chatId.isBlank() || uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeScheduledMessages(uid: String): Flow<List<ScheduledMessage>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/scheduled_messages"
        emitAll(
            db.collection("users").document(uid).collection("scheduled_messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ScheduledMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.scheduledForEpochMs }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAntiDeleteVault(uid: String): Flow<List<DeletedVaultItem>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/anti_delete_vault"
        emitAll(
            db.collection("users").document(uid).collection("anti_delete_vault")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DeletedVaultItem::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeActiveCalls(uid: String): Flow<List<CallSession>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("calls")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallSession::class.java, ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "RINGING" || it.status == "ACTIVE" }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "calls")
        )
    }

    fun observeCallHistory(uid: String): Flow<List<CallSession>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("calls")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallSession::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "calls")
        )
    }

    suspend fun createChatRoom(
        title: String,
        chatType: ChatType,
        memberUids: List<String>,
        publicChannel: Boolean = false,
        avatarEmoji: String = "💬",
        welcomeText: String = "",
        description: String = "",
        channelHandle: String = "",
        verified: Boolean = false,
        onlyAdminsCanPost: Boolean = false
    ): Result<String> {
        var path = "chats"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().ifBlank { "Obrolan Baru" }.take(80)
            val members = (listOf(uid) + memberUids).distinct().take(500)
            val docRef = db.collection("chats").document()
            path = docRef.path
            val inviteCode = if (chatType == ChatType.GROUP || chatType == ChatType.CHANNEL) {
                "XZT-${docRef.id.take(6).uppercase()}"
            } else ""
            val cleanHandle = if (chatType == ChatType.CHANNEL) {
                channelHandle.trim().lowercase().removePrefix("@").replace(Regex("[^a-z0-9._]"), "")
                    .ifBlank { cleanTitle.lowercase().replace(Regex("[^a-z0-9]"), "_").take(20) }
                    .take(40)
            } else ""
            val isOwner = IxztOwnerPrivilege.isOwnerEmail(auth.currentUser?.email)
            val resolvedVerified = verified && isOwner
            val payload = mapOf(
                "title" to cleanTitle,
                "chatType" to chatType.name,
                "ownerId" to uid,
                "memberUids" to members,
                "adminUids" to listOf(uid),
                "moderatorUids" to emptyList<String>(),
                "publicChannel" to publicChannel,
                "inviteCode" to inviteCode,
                "description" to description.trim().take(280),
                "channelHandle" to cleanHandle,
                "verified" to resolvedVerified,
                "verifiedBadgeType" to if (resolvedVerified) VerifiedBadgeType.BLUE.name else VerifiedBadgeType.NONE.name,
                "systemGroup" to false,
                "forcePinned" to false,
                "boostScore" to 0L,
                "onlyAdminsCanPost" to onlyAdminsCanPost,
                "avatarEmoji" to avatarEmoji.take(16),
                "lastMessageText" to welcomeText.take(500),
                "lastMessageSenderId" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "pinnedMessageIds" to emptyList<String>(),
                "disappearTimerSeconds" to 0L,
                "locked" to false,
                "typingUids" to emptyList<String>(),
                "recordingUids" to emptyList<String>(),
                "watchPartyUrl" to "",
                "watchPartyTitle" to "",
                "watchPartyPlaying" to false,
                "watchPartyPositionMs" to 0L,
                "watchPartyUpdatedBy" to "",
                "activeGameType" to "NONE",
                "activeGameState" to "",
                "activeGameTurnUid" to "",
                "activeGameScoreSummary" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            if (welcomeText.isNotBlank()) {
                sendMessage(
                    chatId = docRef.id,
                    memberUids = members,
                    senderName = if (chatType == ChatType.AI_SPACE) "@ai Assistant" else "iXZT",
                    senderType = if (chatType == ChatType.AI_SPACE) "AI" else "SYSTEM",
                    messageType = MessageType.TEXT,
                    text = welcomeText
                )
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureJoinedOfficialCommunity(
        uid: String,
        isOwner: Boolean
    ): Result<Unit> {
        val groupId = IxztOwnerPrivilege.OFFICIAL_COMMUNITY_ID
        val path = "chats/$groupId"
        return try {
            val ref = db.collection("chats").document(groupId)
            val snap = ref.get().await()
            val welcome = "Selamat datang di iXZT komunitas! Grup resmi seluruh pengguna iXZT untuk diskusi, pengumuman developer, dan bantuan langsung."
            if (!snap.exists()) {
                val payload = mapOf(
                    "title" to IxztOwnerPrivilege.OFFICIAL_COMMUNITY_TITLE,
                    "chatType" to ChatType.GROUP.name,
                    "ownerId" to uid,
                    "memberUids" to listOf(uid),
                    "adminUids" to listOf(uid),
                    "moderatorUids" to emptyList<String>(),
                    "publicChannel" to true,
                    "inviteCode" to "XZT-KOMUNITAS",
                    "description" to "Komunitas Resmi Pengguna iXZT • Diikuti otomatis oleh seluruh anggota.",
                    "channelHandle" to "ixzt_komunitas",
                    "verified" to isOwner,
                    "verifiedBadgeType" to if (isOwner) VerifiedBadgeType.BLUE.name else VerifiedBadgeType.NONE.name,
                    "systemGroup" to true,
                    "forcePinned" to true,
                    "boostScore" to 9999L,
                    "onlyAdminsCanPost" to false,
                    "avatarEmoji" to "🌐",
                    "lastMessageText" to welcome,
                    "lastMessageSenderId" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "pinnedMessageIds" to emptyList<String>(),
                    "disappearTimerSeconds" to 0L,
                    "locked" to false,
                    "typingUids" to emptyList<String>(),
                    "recordingUids" to emptyList<String>(),
                    "watchPartyUrl" to "",
                    "watchPartyTitle" to "",
                    "watchPartyPlaying" to false,
                    "watchPartyPositionMs" to 0L,
                    "watchPartyUpdatedBy" to "",
                    "activeGameType" to "NONE",
                    "activeGameState" to "",
                    "activeGameTurnUid" to "",
                    "activeGameScoreSummary" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                sendMessage(
                    chatId = groupId,
                    memberUids = listOf(uid),
                    senderName = "iXZT Official",
                    senderType = "SYSTEM",
                    messageType = MessageType.TEXT,
                    text = welcome
                )
            } else {
                val updates = mutableMapOf<String, Any>(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isOwner) {
                    updates["ownerId"] = uid
                    updates["adminUids"] = FieldValue.arrayUnion(uid)
                    updates["verified"] = true
                    updates["verifiedBadgeType"] = VerifiedBadgeType.BLUE.name
                    updates["forcePinned"] = true
                }
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("IxztChatRepo", "Official community join note (${e.javaClass.simpleName}): ${PiiMasker.sanitize(e.message)}")
            Result.failure(e)
        }
    }

    suspend fun ensureJoinedOfficialChannelAndAutoJoin(
        uid: String,
        isOwner: Boolean,
        officialPinnedChannelId: String = "",
        autoJoinChatIds: List<String> = emptyList()
    ): Result<Unit> {
        return try {
            ensureJoinedOfficialCommunity(uid, isOwner)

            val channelRef = db.collection("chats").document(IxztOwnerPrivilege.OFFICIAL_CHANNEL_ID)
            val channelSnap = runCatching { channelRef.get().await() }.getOrNull()
            var joinedOfficialChannel = false

            if (channelSnap != null && channelSnap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isOwner) {
                    updates["ownerId"] = uid
                    updates["adminUids"] = FieldValue.arrayUnion(uid)
                    updates["verified"] = true
                    updates["verifiedBadgeType"] = VerifiedBadgeType.BLUE.name
                    updates["forcePinned"] = true
                    updates["systemGroup"] = true
                }
                runCatching { channelRef.update(updates).await() }
                joinedOfficialChannel = true
            } else {
                // Check if an existing public official channel already exists under another document ID (e.g. created from UI)
                val publicDocs = runCatching {
                    db.collection("chats")
                        .whereEqualTo("publicChannel", true)
                        .get()
                        .await()
                        .documents
                }.getOrNull().orEmpty()

                val matchedOfficialDocs = publicDocs.filter { doc ->
                    val title = doc.getString("title").orEmpty()
                    val handle = doc.getString("channelHandle").orEmpty()
                    doc.id != IxztOwnerPrivilege.OFFICIAL_COMMUNITY_ID && (
                        title.equals(IxztOwnerPrivilege.OFFICIAL_CHANNEL_TITLE, ignoreCase = true) ||
                            handle.equals(IxztOwnerPrivilege.OFFICIAL_CHANNEL_HANDLE, ignoreCase = true) ||
                            (officialPinnedChannelId.isNotBlank() && doc.id == officialPinnedChannelId)
                        )
                }

                if (matchedOfficialDocs.isNotEmpty()) {
                    matchedOfficialDocs.forEach { doc ->
                        val updates = mutableMapOf<String, Any>(
                            "memberUids" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (isOwner) {
                            updates["adminUids"] = FieldValue.arrayUnion(uid)
                            updates["verified"] = true
                            updates["verifiedBadgeType"] = VerifiedBadgeType.BLUE.name
                            updates["forcePinned"] = true
                        }
                        runCatching { doc.reference.update(updates).await() }
                    }
                    joinedOfficialChannel = true
                }
            }

            if (!joinedOfficialChannel && isOwner) {
                val welcome = "Channel Resmi iXZT - OFFICIAL. Dapatkan pembaruan fitur, rilis versi, dan pengumuman langsung dari Developer."
                val payload = mapOf(
                    "title" to IxztOwnerPrivilege.OFFICIAL_CHANNEL_TITLE,
                    "chatType" to ChatType.CHANNEL.name,
                    "ownerId" to uid,
                    "memberUids" to listOf(uid),
                    "adminUids" to listOf(uid),
                    "moderatorUids" to emptyList<String>(),
                    "publicChannel" to true,
                    "inviteCode" to "XZT-OFFICIAL",
                    "description" to "Saluran Informasi Resmi iXZT • Diikuti otomatis oleh seluruh pengguna.",
                    "channelHandle" to IxztOwnerPrivilege.OFFICIAL_CHANNEL_HANDLE,
                    "verified" to true,
                    "verifiedBadgeType" to VerifiedBadgeType.BLUE.name,
                    "systemGroup" to true,
                    "forcePinned" to true,
                    "boostScore" to 9999L,
                    "onlyAdminsCanPost" to true,
                    "avatarEmoji" to "📢",
                    "lastMessageText" to welcome,
                    "lastMessageSenderId" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "pinnedMessageIds" to emptyList<String>(),
                    "disappearTimerSeconds" to 0L,
                    "locked" to false,
                    "typingUids" to emptyList<String>(),
                    "recordingUids" to emptyList<String>(),
                    "watchPartyUrl" to "",
                    "watchPartyTitle" to "",
                    "watchPartyPlaying" to false,
                    "watchPartyPositionMs" to 0L,
                    "watchPartyUpdatedBy" to "",
                    "activeGameType" to "NONE",
                    "activeGameState" to "",
                    "activeGameTurnUid" to "",
                    "activeGameScoreSummary" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                runCatching {
                    channelRef.set(payload).await()
                    sendMessage(
                        chatId = IxztOwnerPrivilege.OFFICIAL_CHANNEL_ID,
                        memberUids = listOf(uid),
                        senderName = IxztOwnerPrivilege.OFFICIAL_CHANNEL_TITLE,
                        senderType = "SYSTEM",
                        messageType = MessageType.TEXT,
                        text = welcome
                    )
                }
            }

            // Feature 41: Auto-join any developer-configured rooms or pinned official channel
            val extraAutoJoinIds = (autoJoinChatIds + officialPinnedChannelId)
                .map { it.trim() }
                .filter { it.isNotBlank() && it != IxztOwnerPrivilege.OFFICIAL_COMMUNITY_ID && it != IxztOwnerPrivilege.OFFICIAL_CHANNEL_ID }
                .distinct()
            extraAutoJoinIds.forEach { targetId ->
                runCatching {
                    val ref = db.collection("chats").document(targetId)
                    val snap = ref.get().await()
                    if (snap.exists()) {
                        val currentMembers = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                        if (!currentMembers.contains(uid)) {
                            ref.update(
                                mapOf(
                                    "memberUids" to FieldValue.arrayUnion(uid),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("IxztChatRepo", "Auto-join official channel note (${e.javaClass.simpleName}): ${PiiMasker.sanitize(e.message)}")
            Result.failure(e)
        }
    }

    suspend fun joinPublicChannel(chatId: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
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

    suspend fun sendMessage(
        chatId: String,
        memberUids: List<String>,
        senderName: String,
        senderType: String = "USER",
        messageType: MessageType = MessageType.TEXT,
        text: String,
        mediaTitle: String = "",
        mediaMimeOrExt: String = "",
        mediaSizeBytes: Long = 0L,
        mediaDataBase64: String = "",
        mediaUrl: String = "",
        hdOriginal: Boolean = false,
        viewOnce: Boolean = false,
        voiceDurationSec: Long = 0L,
        voiceWaveform: List<Long> = emptyList(),
        replyToMessageId: String = "",
        replyToPreview: String = "",
        replyToSender: String = "",
        pollOptions: List<String> = emptyList(),
        locationLat: Double = 0.0,
        locationLng: Double = 0.0,
        locationAddress: String = "",
        liveExpiresAtEpochMs: Long = 0L,
        disappearTimerSeconds: Long = 0L
    ): Result<String> {
        var path = "chats/$chatId/messages"
        return try {
            val uid = requireUserId()
            val members = (memberUids + uid).distinct().take(500)
            val msgRef = db.collection("chats").document(chatId).collection("messages").document()
            path = msgRef.path
            val expiresAt = if (disappearTimerSeconds > 0L) {
                System.currentTimeMillis() + disappearTimerSeconds * 1000L
            } else 0L

            val cleanText = text.take(4000)
            val payload = mapOf(
                "chatId" to chatId,
                "authorUid" to uid,
                "senderType" to senderType,
                "senderName" to senderName.ifBlank { "Pengguna" }.take(60),
                "memberUids" to members,
                "messageType" to messageType.name,
                "text" to cleanText,
                "mediaTitle" to mediaTitle.take(200),
                "mediaMimeOrExt" to mediaMimeOrExt.take(40),
                "mediaSizeBytes" to mediaSizeBytes.coerceAtLeast(0L),
                "mediaDataBase64" to mediaDataBase64.take(395000),
                "mediaUrl" to mediaUrl.take(1000),
                "hdOriginal" to hdOriginal,
                "viewOnce" to viewOnce,
                "viewOnceOpened" to false,
                "viewedByUids" to listOf(uid),
                "voiceDurationSec" to voiceDurationSec.coerceIn(0L, 3600L),
                "voiceWaveform" to voiceWaveform.take(64),
                "replyToMessageId" to replyToMessageId.take(128),
                "replyToPreview" to replyToPreview.take(200),
                "replyToSender" to replyToSender.take(60),
                "edited" to false,
                "pinned" to false,
                "deletedForAll" to false,
                "deliveryStatus" to "DELIVERED",
                "readByUids" to listOf(uid),
                "reactionEntries" to emptyList<String>(),
                "pollOptions" to pollOptions.take(6),
                "pollVotes" to emptyList<String>(),
                "locationLat" to locationLat,
                "locationLng" to locationLng,
                "locationAddress" to locationAddress.take(200),
                "liveExpiresAtEpochMs" to liveExpiresAtEpochMs.coerceAtLeast(0L),
                "expiresAtEpochMs" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(payload).await()

            val summary = when (messageType) {
                MessageType.VOICE_NOTE -> "🎤 Voice Note (${voiceDurationSec}s)"
                MessageType.IMAGE -> if (viewOnce) "🔥 Foto Sekali Lihat (1)" else "📷 Foto${if (hdOriginal) " HD" else ""}"
                MessageType.VIDEO -> if (viewOnce) "🔥 Video Sekali Lihat (1)" else "🎬 Video (${voiceDurationSec}s)"
                MessageType.FILE -> "📄 ${mediaTitle.ifBlank { "Dokumen" }}"
                MessageType.STICKER -> "✨ Stiker $cleanText"
                MessageType.LOCATION -> if (liveExpiresAtEpochMs > 0L) "🟢 Live Location: ${locationAddress.ifBlank { "Aktif" }}" else "📍 Lokasi: ${locationAddress.ifBlank { "Pin Peta" }}"
                MessageType.POLL -> "📊 Polling: $cleanText"
                else -> cleanText
            }.take(500)

            db.collection("chats").document(chatId).update(
                mapOf(
                    "lastMessageText" to summary,
                    "lastMessageSenderId" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLiveLocationCoordinates(
        chatId: String,
        messageId: String,
        lat: Double,
        lng: Double,
        address: String
    ): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "locationLat" to lat,
                        "locationLng" to lng,
                        "locationAddress" to address.take(200),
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

    suspend fun editMessage(chatId: String, messageId: String, newText: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            val clean = newText.trim().take(4000)
            require(clean.isNotEmpty()) { "Pesan tidak boleh kosong" }
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "text" to clean,
                        "edited" to true,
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

    suspend fun unsendMessage(
        chatId: String,
        chatTitle: String,
        message: ChatMessage,
        saveToAntiDeleteVault: Boolean
    ): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            if (saveToAntiDeleteVault && message.text.isNotBlank()) {
                val vaultRef = db.collection("users").document(uid).collection("anti_delete_vault").document()
                vaultRef.set(
                    mapOf(
                        "userId" to uid,
                        "chatId" to chatId,
                        "chatTitle" to chatTitle.ifBlank { "Chat" }.take(80),
                        "originalSender" to message.senderName.ifBlank { "Pengguna" }.take(60),
                        "originalText" to message.text.take(4000),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            db.collection("chats").document(chatId).collection("messages").document(message.id)
                .update(
                    mapOf(
                        "deletedForAll" to true,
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

    suspend fun recordAntiDeleteSnapshot(
        chatId: String,
        chatTitle: String,
        message: ChatMessage
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            if (message.text.isBlank()) return Result.success(Unit)
            val vaultRef = db.collection("users").document(uid).collection("anti_delete_vault").document(message.id)
            vaultRef.set(
                mapOf(
                    "userId" to uid,
                    "chatId" to chatId,
                    "chatTitle" to chatTitle.ifBlank { "Chat" }.take(80),
                    "originalSender" to message.senderName.ifBlank { "Pengguna" }.take(60),
                    "originalText" to message.text.take(4000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("IxztChatRepo", "Anti-delete snapshot skipped (${e.javaClass.simpleName}): ${PiiMasker.sanitize(e.message)}")
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(chatId: String, message: ChatMessage, emoji: String): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val entry = "$uid:$emoji"
            val updated = if (message.reactionEntries.contains(entry)) {
                message.reactionEntries - entry
            } else {
                (message.reactionEntries.filterNot { it.startsWith("$uid:") } + entry).take(60)
            }
            db.collection("chats").document(chatId).collection("messages").document(message.id)
                .update(
                    mapOf(
                        "reactionEntries" to updated,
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

    suspend fun togglePinMessage(chatId: String, chat: ChatRoom, message: ChatMessage): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            requireUserId()
            val newPinned = !message.pinned
            val newPins = if (newPinned) {
                (chat.pinnedMessageIds + message.id).distinct().take(5)
            } else {
                chat.pinnedMessageIds.filterNot { it == message.id }
            }
            db.collection("chats").document(chatId).collection("messages").document(message.id)
                .update(mapOf("pinned" to newPinned, "updatedAt" to FieldValue.serverTimestamp())).await()
            db.collection("chats").document(chatId)
                .update(mapOf("pinnedMessageIds" to newPins, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markViewOnceViewed(chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            val uid = requireUserId()
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "viewedByUids" to FieldValue.arrayUnion(uid),
                        "viewOnceOpened" to true,
                        "mediaDataBase64" to "",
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

    suspend fun markMessageRead(chatId: String, messageId: String, ghostMode: Boolean): Result<Unit> {
        if (ghostMode) return Result.success(Unit)
        val path = "chats/$chatId/messages/$messageId"
        return try {
            val uid = requireUserId()
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "readByUids" to FieldValue.arrayUnion(uid),
                        "deliveryStatus" to "READ",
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

    suspend fun setTypingOrRecording(chatId: String, typing: Boolean, recording: Boolean): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            val updates = mapOf(
                "typingUids" to if (typing) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
                "recordingUids" to if (recording) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("chats").document(chatId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun updateChatSettings(
        chatId: String,
        disappearTimerSeconds: Long? = null,
        locked: Boolean? = null
    ): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            val map = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            disappearTimerSeconds?.let { map["disappearTimerSeconds"] = it }
            locked?.let { map["locked"] = it }
            db.collection("chats").document(chatId).update(map).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePollVote(chatId: String, message: ChatMessage, optionIndex: Int): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val entry = "$uid:$optionIndex"
            val updated = (message.pollVotes.filterNot { it.startsWith("$uid:") } + entry).take(100)
            db.collection("chats").document(chatId).collection("messages").document(message.id)
                .update(
                    mapOf(
                        "pollVotes" to updated,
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

    suspend fun markChannelPostViewed(chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            val uid = requireUserId()
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "viewedByUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun updateGroupOrChannelManagement(
        chatId: String,
        title: String? = null,
        description: String? = null,
        onlyAdminsCanPost: Boolean? = null,
        moderatorUids: List<String>? = null,
        memberUids: List<String>? = null,
        adminUids: List<String>? = null,
        channelHandle: String? = null,
        publicChannel: Boolean? = null,
        verified: Boolean? = null,
        verifiedBadgeType: VerifiedBadgeType? = null,
        avatarEmoji: String? = null
    ): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            val map = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            title?.let { map["title"] = it.trim().ifBlank { "Channel" }.take(80) }
            description?.let { map["description"] = it.trim().take(280) }
            onlyAdminsCanPost?.let { map["onlyAdminsCanPost"] = it }
            moderatorUids?.let { map["moderatorUids"] = it.distinct().take(50) }
            memberUids?.let { map["memberUids"] = it.distinct().take(500) }
            adminUids?.let { map["adminUids"] = it.distinct().take(50) }
            channelHandle?.let {
                val clean = it.trim().lowercase().removePrefix("@").replace(Regex("[^a-z0-9._]"), "").take(40)
                if (clean.isNotBlank()) map["channelHandle"] = clean
            }
            publicChannel?.let { map["publicChannel"] = it }
            if (verified != null || verifiedBadgeType != null) {
                val isDev = auth.currentUser?.email?.let { IxztOwnerPrivilege.isOwnerEmail(it) } == true
                require(isDev) { "Hanya Permanent Developer yang dapat mengubah verified / badgeType obrolan." }
                val resolvedVerified = verified ?: (verifiedBadgeType != VerifiedBadgeType.NONE)
                val resolvedBadge = when {
                    !resolvedVerified -> VerifiedBadgeType.NONE
                    verifiedBadgeType != null && verifiedBadgeType != VerifiedBadgeType.NONE -> verifiedBadgeType
                    else -> VerifiedBadgeType.BLUE
                }
                map["verified"] = resolvedVerified
                map["verifiedBadgeType"] = resolvedBadge.name
            }
            avatarEmoji?.let { map["avatarEmoji"] = it.take(16) }
            db.collection("chats").document(chatId).update(map).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun transferChannelOwnership(
        chatId: String,
        newOwnerUid: String,
        existingAdmins: List<String>
    ): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            require(newOwnerUid.isNotBlank()) { "UID owner baru tidak boleh kosong." }
            require(newOwnerUid != uid) { "Tidak dapat mentransfer kepemilikan ke diri sendiri." }
            val chatRef = db.collection("chats").document(chatId)
            db.runTransaction { tx ->
                val snap = tx.get(chatRef)
                require(snap.exists) { "Chat tidak ditemukan." }
                val memberUids = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                val adminUids = (snap.get("adminUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                require(uid == snap.getString("ownerId").orEmpty()) {
                    "Hanya pemilik chat yang dapat mentransfer kepemilikan."
                }
                require(newOwnerUid in memberUids) {
                    "Owner baru harus sudah menjadi anggota chat."
                }
                require(newOwnerUid in adminUids) {
                    "Owner baru harus sudah menjadi admin chat."
                }
                val nextAdmins = (adminUids + newOwnerUid).distinct().take(50)
                tx.update(chatRef, mapOf(
                    "ownerId" to newOwnerUid,
                    "adminUids" to nextAdmins,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChannel(chatId: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            val chatRef = db.collection("chats").document(chatId)
            val snap = chatRef.get().await()
            require(snap.exists) { "Chat tidak ditemukan." }
            require(snap.getString("ownerId").orEmpty() == uid) {
                "Hanya pemilik chat yang dapat menghapus channel."
            }
            db.runTransaction { tx ->
                val current = tx.get(chatRef)
                require(current.getString("ownerId").orEmpty() == uid) {
                    "Hanya pemilik chat yang dapat menghapus channel."
                }
                tx.delete(chatRef)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun findPublicChannelByHandle(rawHandle: String): ChatRoom? {
        val clean = rawHandle.trim().lowercase().removePrefix("@")
        if (clean.isBlank()) return null
        return try {
            requireUserId()
            val snap = db.collection("chats")
                .whereEqualTo("publicChannel", true)
                .whereEqualTo("channelHandle", clean)
                .get()
                .await()
            snap.documents.firstOrNull()?.toObject(ChatRoom::class.java, ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun leavePublicChannel(chatId: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(uid),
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

    // ========================================================================
    // Scheduled Messages — Backend Scheduler Support (IXZT-FEAT-002)
    // ========================================================================

    /**
     * Creates a scheduled message with an idempotency key to prevent duplicate sends.
     * The idempotencyKey is derived from the caller and should be unique per (user, chat, text, scheduled time).
     */
    suspend fun createScheduledMessage(
        userId: String,
        chatId: String,
        text: String,
        scheduledForEpochMs: Long,
        idempotencyKey: String
    ): Result<String> {
        val path = "users/$userId/scheduled_messages"
        return try {
            val uid = requireUserId()
            require(uid == userId) { " Tidak dapat membuat pesan terjadwal untuk pengguna lain." }
            require(text.isNotBlank()) { "Teks pesan tidak boleh kosong." }
            require(scheduledForEpochMs > System.currentTimeMillis()) {
                "Waktu pengiriman harus di masa depan."
            }
            require(idempotencyKey.isNotBlank()) { "Idempotency key wajib diisi." }

            // Check for existing message with same idempotency key (prevent duplicates)
            val existing = db.collection(path)
                .whereEqualTo("idempotencyKey", idempotencyKey)
                .get()
                .await()
            require(existing.isEmpty()) {
                "Pesan dengan idempotency key yang sama sudah ada."
            }

            val now = System.currentTimeMillis()
            val msgRef = db.collection(path).document()
            val payload = mapOf(
                "userId" to userId,
                "chatId" to chatId,
                "text" to text.take(4000),
                "scheduledForEpochMs" to scheduledForEpochMs,
                "status" to "PENDING",
                "retryCount" to 0,
                "maxRetries" to 3,
                "lastError" to "",
                "sentAt" to null,
                "idempotencyKey" to idempotencyKey,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(payload).await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically transitions a scheduled message from PENDING to PROCESSING.
     * Returns false if the message is not in PENDING state (already processed or being processed).
     * This is the idempotency guard: only one worker can claim a message.
     */
    suspend fun claimScheduledMessage(userId: String, scheduledId: String): Result<Boolean> {
        val path = "users/$userId/scheduled_messages/$scheduledId"
        return try {
            val uid = requireUserId()
            require(uid == userId) { " Tidak dapat klaim pesan milik pengguna lain." }
            db.runTransaction { tx ->
                val snap = tx.get(db.collection(path.substring(0, path.lastIndexOf("/"))).document(scheduledId))
                require(snap.exists) { "Pesan terjadwal tidak ditemukan." }
                val currentStatus = snap.getString("status").orEmpty()
                require(currentStatus == "PENDING") {
                    "Pesan tidak dalam status PENDING (status saat ini: $currentStatus)."
                }
                tx.update(snap.ref, mapOf(
                    "status" to "PROCESSING",
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                true
            }.await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // If transaction fails due to precondition (not PENDING), return false not failure
            if (e.message?.contains("not dalam status PENDING") == true ||
                e.message?.contains("Pesan tidak dalam status PENDING") == true) {
                Result.success(false)
            } else {
                handleFirestoreError(e, OperationType.UPDATE, path)
                Result.failure(e)
            }
        }
    }

    /**
     * Marks a scheduled message as SENT with the sent timestamp.
     */
    suspend fun markScheduledMessageSent(userId: String, scheduledId: String): Result<Unit> {
        val path = "users/$userId/scheduled_messages/$scheduledId"
        return try {
            val uid = requireUserId()
            require(uid == userId) { " Tidak dapat tandai pesan milik pengguna lain." }
            val now = System.currentTimeMillis()
            db.collection(path.substring(0, path.lastIndexOf("/"))).document(scheduledId).update(
                mapOf(
                    "status" to "SENT",
                    "sentAt" to now,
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

    /**
     * Marks a scheduled message as FAILED with error message and incremented retry count.
     * If retryCount < maxRetries, the message can be retried by the backend scheduler.
     */
    suspend fun markScheduledMessageFailed(
        userId: String,
        scheduledId: String,
        errorMessage: String
    ): Result<Boolean> {
        val path = "users/$userId/scheduled_messages/$scheduledId"
        return try {
            val uid = requireUserId()
            require(uid == userId) { " Tidak dapat tandai pesan milik pengguna lain." }
            db.runTransaction { tx ->
                val snap = tx.get(db.collection(path.substring(0, path.lastIndexOf("/"))).document(scheduledId))
                require(snap.exists) { "Pesan terjadwal tidak ditemukan." }
                val currentRetry = snap.getLong("retryCount") ?: 0L
                val maxRetry = snap.getLong("maxRetries") ?: 3L
                val nextRetry = currentRetry + 1
                val canRetry = nextRetry <= maxRetry
                tx.update(snap.ref, mapOf(
                    "status" to if (canRetry) "PENDING" else "FAILED",
                    "retryCount" to nextRetry,
                    "lastError" to errorMessage.take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                canRetry
            }.await()
            Result.success(true) // canRetry info is in the transaction result; caller can re-query
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Cancels a scheduled message (sets status to CANCELLED).
     */
    suspend fun cancelScheduledMessage(userId: String, scheduledId: String): Result<Unit> {
        val path = "users/$userId/scheduled_messages/$scheduledId"
        return try {
            val uid = requireUserId()
            require(uid == userId) { " Tidak dapat membatalkan pesan milik pengguna lain." }
            db.collection(path.substring(0, path.lastIndexOf("/"))).document(scheduledId).update(
                mapOf(
                    "status" to "CANCELLED",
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
}
