package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ClientRateLimiter
import com.example.core.LiveLocationTracker
import com.example.core.VoiceNotePlayer
import com.example.core.VoiceNoteRecorder
import com.example.core.encodeImageUriForChat
import com.example.core.fetchCurrentLocationSnapshot
import com.example.core.readDocumentMetadataAndSnippet
import com.example.core.readVideoThumbnailAndMetadata
import com.example.data.IxztAiService
import com.example.data.IxztChatRepository
import com.example.data.IxztDeveloperRepository
import com.example.data.IxztProfileSocialRepository
import com.example.model.AppConfig
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.ChatType
import com.example.model.DynamicIslandEvent
import com.example.model.GameType
import com.example.model.IxztOwnerPrivilege
import com.example.model.MessageType
import com.example.model.ScheduledMessage
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.model.VerifiedBadgeType
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatRoomViewModel(
    private val chatRepo: IxztChatRepository,
    private val socialRepo: IxztProfileSocialRepository,
    private val devRepo: IxztDeveloperRepository,
    private val aiService: IxztAiService,
    private val coordinator: IxztSessionCoordinator,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "ChatRoomVM"
    }

    private val userPrivateState: StateFlow<UiState<UserPrivate?>> =
        socialRepo.observeUserPrivate(currentUserId).toUiStateFlow(viewModelScope, TAG)

    private val chatsState: StateFlow<UiState<List<ChatRoom>>> =
        chatRepo.observeChats(currentUserId).toUiStateFlow(viewModelScope, TAG)

    val scheduledState: StateFlow<UiState<List<ScheduledMessage>>> =
        chatRepo.observeScheduledMessages(currentUserId).toUiStateFlow(viewModelScope, TAG)

    private val appConfigState: StateFlow<AppConfig> =
        devRepo.observeAppConfig(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(IXZT_STOP_TIMEOUT_MS), AppConfig())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        coordinator.selectedChatId.flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) flowOf(emptyList())
            else chatRepo.observeMessages(chatId, currentUserId)
        }.toUiStateFlow(viewModelScope, TAG, UiState.Success(emptyList()))

    private val _aiStreamingReply = MutableStateFlow<String?>(null)
    val aiStreamingReply: StateFlow<String?> = _aiStreamingReply.asStateFlow()

    private val _translatedMessages = MutableStateFlow<Map<String, String>>(emptyMap())
    val translatedMessages: StateFlow<Map<String, String>> = _translatedMessages.asStateFlow()

    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _isRecordingVn = MutableStateFlow(false)
    val isRecordingVn: StateFlow<Boolean> = _isRecordingVn.asStateFlow()

    private val _isRecordingPaused = MutableStateFlow(false)
    val isRecordingPaused: StateFlow<Boolean> = _isRecordingPaused.asStateFlow()

    private val _isRecordingLocked = MutableStateFlow(false)
    val isRecordingLocked: StateFlow<Boolean> = _isRecordingLocked.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    private val _recordingWaveform = MutableStateFlow<List<Long>>(emptyList())
    val recordingWaveform: StateFlow<List<Long>> = _recordingWaveform.asStateFlow()

    private val _activeLiveLocationMessageId = MutableStateFlow<String?>(null)
    val activeLiveLocationMessageId: StateFlow<String?> = _activeLiveLocationMessageId.asStateFlow()

    private val _viewOnceMediaData = MutableStateFlow<Map<String, String>>(emptyMap())
    val viewOnceMediaData: StateFlow<Map<String, String>> = _viewOnceMediaData.asStateFlow()

    private var vnRecorder: VoiceNoteRecorder? = null
    private var vnPlayer: VoiceNotePlayer? = null
    private var recordingTickerJob: Job? = null
    private var typingIdleJob: Job? = null
    private var liveLocationTracker: LiveLocationTracker? = null
    private var liveLocationExpiryJob: Job? = null
    private var lastSentTypingChatId: String? = null
    private var lastSentTypingState: Boolean = false
    private var knownCachedMessages: Map<String, ChatMessage> = emptyMap()
    private val translatingMessageIds = mutableSetOf<String>()
    private val rateLimiter = ClientRateLimiter()

    private val isPermanentDeveloper: Boolean
        get() = IxztOwnerPrivilege.isOwnerEmail(Firebase.auth.currentUser?.email)

    init {
        startScheduledDispatcherLoop()
        viewModelScope.launch {
            coordinator.selectedChatId.collect {
                knownCachedMessages = emptyMap()
            }
        }
    }

    private fun startScheduledDispatcherLoop() {
        viewModelScope.launch {
            while (true) {
                delay(5_000L)
                val schedList = (scheduledState.value as? UiState.Success)?.data ?: continue
                val chats = (chatsState.value as? UiState.Success)?.data ?: continue
                val user = (userPrivateState.value as? UiState.Success)?.data
                val now = System.currentTimeMillis()
                schedList.filter { it.status == "PENDING" && it.scheduledForEpochMs <= now }
                    .forEach { sched ->
                        val room = chats.firstOrNull { it.id == sched.chatId }
                        if (room != null) {
                            chatRepo.sendMessage(
                                chatId = room.id,
                                memberUids = room.memberUids,
                                senderName = user?.displayName ?: "Saya",
                                messageType = MessageType.TEXT,
                                text = sched.text,
                                disappearTimerSeconds = room.disappearTimerSeconds
                            )
                            socialRepo.markScheduledSentOrCancelled(sched.id, "SENT")
                            coordinator.showIslandBanner("Pesan Terjadwal", "Terkirim otomatis ke ${room.title}", room.id)
                        }
                    }
            }
        }
    }

    fun onMessagesSnapshotObserved(chat: ChatRoom, messages: List<ChatMessage>, user: UserPrivate?) {
        val antiDelete = user?.antiDeleteEnabled == true
        val ghostMode = user?.ghostMode == true

        if (antiDelete) {
            messages.filter { it.deletedForAll && it.authorUid != currentUserId }
                .forEach { deletedMsg ->
                    val prev = knownCachedMessages[deletedMsg.id]
                    if (prev != null && !prev.deletedForAll && prev.text.isNotBlank()) {
                        viewModelScope.launch {
                            chatRepo.recordAntiDeleteSnapshot(chat.id, chat.title, prev)
                        }
                    }
                }
        }
        knownCachedMessages = messages.associateBy { it.id }

        if (!ghostMode) {
            messages.filter {
                it.authorUid != currentUserId && !it.readByUids.contains(currentUserId)
            }.takeLast(10).forEach { msg ->
                viewModelScope.launch {
                    chatRepo.markMessageRead(chat.id, msg.id, ghostMode = false)
                }
            }
        }

        val peerTyping = chat.typingUids.any { it != currentUserId }
        val peerRec = chat.recordingUids.any { it != currentUserId }
        if (peerRec) {
            coordinator.setIslandEvent(DynamicIslandEvent.LiveStatus("${chat.title} merekam suara...", recording = true))
        } else if (peerTyping) {
            coordinator.setIslandEvent(DynamicIslandEvent.LiveStatus("${chat.title} mengetik...", recording = false))
        } else if (coordinator.dynamicIsland.value is DynamicIslandEvent.LiveStatus) {
            coordinator.setIslandEvent(DynamicIslandEvent.Idle)
        }
    }

    fun updateTypingState(chatId: String, typing: Boolean) {
        if (lastSentTypingChatId == chatId && lastSentTypingState == typing) {
            if (typing) {
                typingIdleJob?.cancel()
                typingIdleJob = viewModelScope.launch {
                    delay(3000L)
                    lastSentTypingState = false
                    chatRepo.setTypingOrRecording(chatId, typing = false, recording = _isRecordingVn.value)
                }
            }
            return
        }
        lastSentTypingChatId = chatId
        lastSentTypingState = typing
        typingIdleJob?.cancel()
        viewModelScope.launch {
            chatRepo.setTypingOrRecording(chatId, typing = typing, recording = _isRecordingVn.value)
        }
        if (typing) {
            typingIdleJob = viewModelScope.launch {
                delay(3000L)
                lastSentTypingState = false
                chatRepo.setTypingOrRecording(chatId, typing = false, recording = _isRecordingVn.value)
            }
        }
    }

    private fun checkCommunityAndSlowMode(chat: ChatRoom): Boolean {
        val user = (userPrivateState.value as? UiState.Success)?.data
        val isDev = isPermanentDeveloper || (user?.developer == true)
        if (isDev) return true

        val cfg = appConfigState.value
        val isOfficialCommunity = chat.systemGroup && chat.id == IxztOwnerPrivilege.OFFICIAL_COMMUNITY_ID
        if (isOfficialCommunity && cfg.onlyVerifiedCanPostCommunity && user?.verified != true) {
            coordinator.showError("Grup iXZT komunitas saat ini hanya mengizinkan pesan dari akun terverifikasi (centang biru).")
            return false
        }

        val slowSec = cfg.globalSlowModeSeconds
        val effectiveMinIntervalMs = maxOf(slowSec * 1000L, 450L)
        val maxBurst = if (slowSec > 0L) Int.MAX_VALUE else 8
        val waitMs = rateLimiter.checkAndRecord(
            key = "chat:${chat.id}",
            minIntervalMs = effectiveMinIntervalMs,
            maxInWindow = maxBurst,
            windowMs = 10_000L
        )
        if (waitMs > 0L) {
            val remainSec = ((waitMs + 999L) / 1000L).coerceAtLeast(1L)
            val errMsg = if (slowSec > 0L) {
                "Slow Mode Global aktif (${slowSec}d): tunggu $remainSec detik lagi."
            } else {
                "Terlalu cepat mengirim pesan: tunggu $remainSec detik lagi."
            }
            coordinator.showError(errMsg)
            return false
        }
        return true
    }

    fun sendTextOrAiMessage(
        chat: ChatRoom,
        rawText: String,
        replyTo: ChatMessage? = null
    ) {
        val text = rawText.trim()
        if (text.isBlank()) return
        val user = (userPrivateState.value as? UiState.Success)?.data
        val isDev = isPermanentDeveloper || (user?.developer == true)
        if (!isDev && user?.shadowBanned == true) {
            coordinator.showToast("Pesan terkirim")
            return
        }
        if (!checkCommunityAndSlowMode(chat)) return
        val blockedMatch = if (!isDev) {
            appConfigState.value.blockedKeywords.firstOrNull { kw ->
                kw.isNotBlank() && text.contains(kw, ignoreCase = true)
            }
        } else null
        if (blockedMatch != null) {
            coordinator.showError("Pesan diblokir oleh filter kata terlarang Developer ($blockedMatch).")
            return
        }
        val senderName = user?.displayName ?: "Saya"
        val currentMessages = (messagesState.value as? UiState.Success)?.data ?: emptyList()

        viewModelScope.launch {
            val res = chatRepo.sendMessage(
                chatId = chat.id,
                memberUids = chat.memberUids,
                senderName = senderName,
                messageType = MessageType.TEXT,
                text = text,
                replyToMessageId = replyTo?.id ?: "",
                replyToPreview = replyTo?.text ?: replyTo?.mediaTitle ?: "",
                replyToSender = replyTo?.senderName ?: "",
                disappearTimerSeconds = chat.disappearTimerSeconds
            )
            res.onFailure { coordinator.showError(it.localizedMessage ?: "Gagal mengirim pesan") }

            val isAiRoom = chat.chatType == ChatType.AI_SPACE.name
            val triggersAi = isAiRoom || text.contains("@ai", ignoreCase = true)
            if (triggersAi) {
                if (!isDev && !appConfigState.value.aiAssistantEnabled) {
                    coordinator.showToast("Asisten @ai sedang dinonaktifkan sementara oleh Developer.")
                    return@launch
                }
                if (!isDev) {
                    val aiWaitMs = rateLimiter.checkAndRecord("ai_prompt", minIntervalMs = 2_000L, maxInWindow = 5, windowMs = 30_000L)
                    if (aiWaitMs > 0L) {
                        val remainSec = ((aiWaitMs + 999L) / 1000L).coerceAtLeast(1L)
                        coordinator.showToast("Batas pemanggilan @ai: tunggu $remainSec detik lagi.")
                        return@launch
                    }
                }
                val prompt = text.replace(Regex("@ai", RegexOption.IGNORE_CASE), "").trim()
                    .ifBlank { "Rangkum percakapan ini dan beri saran singkat." }
                coordinator.setIslandEvent(DynamicIslandEvent.LiveStatus("@ai sedang berpikir...", recording = false))
                _aiStreamingReply.value = ""
                try {
                    var finalReply = ""
                    aiService.streamAssistantReply(prompt, currentMessages).collect { partial ->
                        finalReply = partial
                        _aiStreamingReply.value = partial
                    }
                    _aiStreamingReply.value = null
                    coordinator.setIslandEvent(DynamicIslandEvent.Idle)
                    if (finalReply.isNotBlank()) {
                        chatRepo.sendMessage(
                            chatId = chat.id,
                            memberUids = chat.memberUids,
                            senderName = "@ai iXZT",
                            senderType = "AI",
                            messageType = MessageType.TEXT,
                            text = finalReply,
                            replyToPreview = text.take(80),
                            replyToSender = senderName
                        )
                    }
                } catch (e: CancellationException) {
                    _aiStreamingReply.value = null
                    throw e
                } catch (e: Exception) {
                    _aiStreamingReply.value = null
                    coordinator.setIslandEvent(DynamicIslandEvent.Idle)
                    coordinator.showError("@ai Error: ${e.localizedMessage ?: "Gagal menghubungi Gemini"}")
                }
            }
        }
    }

    fun sendSticker(chat: ChatRoom, emoji: String, label: String) {
        if (!checkCommunityAndSlowMode(chat)) return
        val user = (userPrivateState.value as? UiState.Success)?.data
        viewModelScope.launch {
            chatRepo.sendMessage(
                chatId = chat.id,
                memberUids = chat.memberUids,
                senderName = user?.displayName ?: "Saya",
                messageType = MessageType.STICKER,
                text = emoji,
                mediaTitle = label,
                disappearTimerSeconds = chat.disappearTimerSeconds
            )
        }
    }

    fun sendPhotoMedia(
        context: Context,
        chat: ChatRoom,
        uri: Uri,
        hdOriginal: Boolean,
        viewOnce: Boolean,
        caption: String = ""
    ) {
        val user = (userPrivateState.value as? UiState.Success)?.data
        val isDev = isPermanentDeveloper || (user?.developer == true)
        if (!isDev && user?.shadowBanned == true) return
        val cfg = appConfigState.value
        if (!isDev && !cfg.mediaUploadEnabled) {
            coordinator.showError("Unggah foto, video & dokumen sedang dikunci sementara oleh Developer.")
            return
        }
        if (!checkCommunityAndSlowMode(chat)) return
        val effectiveViewOnce = viewOnce && (cfg.viewOnceEnabled || isDev)
        if (viewOnce && !effectiveViewOnce) {
            coordinator.showToast("Mode Sekali Lihat sedang dinonaktifkan oleh Developer; dikirim sebagai foto biasa.")
        }
        viewModelScope.launch {
            coordinator.showIslandBanner("Media Engine", if (hdOriginal) "Memproses foto HD..." else "Mengompresi foto...")
            val encoded = encodeImageUriForChat(context, uri, hdOriginal)
            if (encoded == null) {
                coordinator.showError("Gagal membaca gambar yang dipilih.")
                return@launch
            }
            val limitBytes = cfg.maxUploadMbUser.coerceAtLeast(1L) * 1024L * 1024L
            if (!isDev && encoded.sizeBytes > limitBytes) {
                coordinator.showError("Ukuran foto melebihi batas ${cfg.maxUploadMbUser} MB.")
                return@launch
            }
            val cleanCaption = caption.trim()
            chatRepo.sendMessage(
                chatId = chat.id,
                memberUids = chat.memberUids,
                senderName = user?.displayName ?: "Saya",
                messageType = MessageType.IMAGE,
                text = when {
                    cleanCaption.isNotBlank() -> cleanCaption
                    effectiveViewOnce -> "Photo"
                    else -> encoded.title
                },
                mediaTitle = cleanCaption.ifBlank { encoded.title },
                mediaMimeOrExt = encoded.extOrMime,
                mediaSizeBytes = encoded.sizeBytes,
                mediaDataBase64 = encoded.base64,
                hdOriginal = hdOriginal,
                viewOnce = effectiveViewOnce,
                disappearTimerSeconds = chat.disappearTimerSeconds
            ).onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun sendDocumentFile(context: Context, chat: ChatRoom, uri: Uri) {
        val user = (userPrivateState.value as? UiState.Success)?.data
        val isDev = isPermanentDeveloper || (user?.developer == true)
        if (!isDev && user?.shadowBanned == true) return
        val cfg = appConfigState.value
        if (!isDev && !cfg.mediaUploadEnabled) {
            coordinator.showError("Unggah foto, video & dokumen sedang dikunci sementara oleh Developer.")
            return
        }
        if (!checkCommunityAndSlowMode(chat)) return
        viewModelScope.launch {
            val fileData = readDocumentMetadataAndSnippet(context, uri)
            if (fileData == null) {
                coordinator.showError("Gagal membaca dokumen.")
                return@launch
            }
            val limitBytes = cfg.maxUploadMbUser.coerceAtLeast(1L) * 1024L * 1024L
            if (!isDev && fileData.sizeBytes > limitBytes) {
                coordinator.showError("Ukuran dokumen melebihi batas ${cfg.maxUploadMbUser} MB.")
                return@launch
            }
            chatRepo.sendMessage(
                chatId = chat.id,
                memberUids = chat.memberUids,
                senderName = user?.displayName ?: "Saya",
                messageType = MessageType.FILE,
                text = fileData.title,
                mediaTitle = fileData.title,
                mediaMimeOrExt = fileData.extOrMime,
                mediaSizeBytes = fileData.sizeBytes,
                mediaDataBase64 = fileData.base64,
                disappearTimerSeconds = chat.disappearTimerSeconds
            ).onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun sendVideoMedia(
        context: Context,
        chat: ChatRoom,
        uri: Uri,
        viewOnce: Boolean,
        hdOriginal: Boolean = true,
        caption: String = ""
    ) {
        val user = (userPrivateState.value as? UiState.Success)?.data
        val isDev = isPermanentDeveloper || (user?.developer == true)
        if (!isDev && user?.shadowBanned == true) return
        val cfg = appConfigState.value
        if (!isDev && !cfg.mediaUploadEnabled) {
            coordinator.showError("Unggah foto, video & dokumen sedang dikunci sementara oleh Developer.")
            return
        }
        if (!checkCommunityAndSlowMode(chat)) return
        val effectiveViewOnce = viewOnce && (cfg.viewOnceEnabled || isDev)
        viewModelScope.launch {
            coordinator.showIslandBanner("Media Engine", if (hdOriginal) "Memproses video HD..." else "Mengompresi video...")
            val snap = readVideoThumbnailAndMetadata(context, uri)
            if (snap == null) {
                coordinator.showError("Gagal membaca file video.")
                return@launch
            }
            val limitBytes = cfg.maxUploadMbUser.coerceAtLeast(1L) * 1024L * 1024L
            if (!isDev && snap.sizeBytes > limitBytes) {
                coordinator.showError("Ukuran video melebihi batas ${cfg.maxUploadMbUser} MB.")
                return@launch
            }
            val cleanCaption = caption.trim()
            chatRepo.sendMessage(
                chatId = chat.id,
                memberUids = chat.memberUids,
                senderName = user?.displayName ?: "Saya",
                messageType = MessageType.VIDEO,
                text = when {
                    cleanCaption.isNotBlank() -> cleanCaption
                    effectiveViewOnce -> "Video"
                    else -> snap.title
                },
                mediaTitle = cleanCaption.ifBlank { snap.title },
                mediaMimeOrExt = if (hdOriginal) "MP4_HD" else "MP4",
                mediaSizeBytes = snap.sizeBytes,
                mediaDataBase64 = snap.thumbnailBase64,
                hdOriginal = hdOriginal,
                viewOnce = effectiveViewOnce,
                voiceDurationSec = snap.durationSec,
                disappearTimerSeconds = chat.disappearTimerSeconds
            ).onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun sendLiveLocation(
        context: Context,
        chat: ChatRoom,
        customLabel: String = "",
        liveDurationMinutes: Int = 0,
        customLat: Double? = null,
        customLng: Double? = null
    ) {
        if (!checkCommunityAndSlowMode(chat)) return
        val user = (userPrivateState.value as? UiState.Success)?.data
        val appContext = context.applicationContext

        viewModelScope.launch {
            val snap = if (customLat == null || customLng == null) {
                fetchCurrentLocationSnapshot(appContext)
            } else null

            val lat = customLat ?: snap?.lat
            val lng = customLng ?: snap?.lng
            if (lat == null || lng == null) {
                coordinator.showError("GPS belum tersedia. Aktifkan izin lokasi akurat atau pilih koordinat manual.")
                return@launch
            }

            val addr = when {
                customLabel.isNotBlank() -> customLabel
                snap != null -> snap.address
                else -> String.format(java.util.Locale.US, "Lokasi Pin Peta • %.5f, %.5f", lat, lng)
            }
            val liveExp = if (liveDurationMinutes > 0) {
                System.currentTimeMillis() + liveDurationMinutes * 60_000L
            } else 0L

            chatRepo.sendMessage(
                chatId = chat.id,
                memberUids = chat.memberUids,
                senderName = user?.displayName ?: "Saya",
                messageType = MessageType.LOCATION,
                text = addr,
                locationLat = lat,
                locationLng = lng,
                locationAddress = addr,
                liveExpiresAtEpochMs = liveExp,
                disappearTimerSeconds = chat.disappearTimerSeconds
            ).onSuccess { msgId ->
                if (liveDurationMinutes > 0) {
                    startLiveLocationStream(appContext, chat.id, msgId, liveDurationMinutes)
                }
            }.onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    private fun startLiveLocationStream(
        appContext: Context,
        chatId: String,
        messageId: String,
        durationMinutes: Int
    ) {
        stopLiveLocationTracking()
        val tracker = LiveLocationTracker(appContext)
        val started = tracker.startTracking(intervalMs = 5_000L) { nextSnap ->
            viewModelScope.launch {
                chatRepo.updateLiveLocationCoordinates(
                    chatId = chatId,
                    messageId = messageId,
                    lat = nextSnap.lat,
                    lng = nextSnap.lng,
                    address = nextSnap.address
                )
            }
        }
        if (started) {
            liveLocationTracker = tracker
            _activeLiveLocationMessageId.value = messageId
            liveLocationExpiryJob = viewModelScope.launch {
                delay(durationMinutes.coerceIn(1, 480) * 60_000L)
                stopLiveLocationTracking()
            }
            coordinator.showToast("Live Location GPS aktif ($durationMinutes menit)")
        } else {
            tracker.stopTracking()
        }
    }

    fun stopLiveLocationTracking() {
        liveLocationExpiryJob?.cancel()
        liveLocationExpiryJob = null
        liveLocationTracker?.stopTracking()
        liveLocationTracker = null
        _activeLiveLocationMessageId.value = null
    }

    fun sendPoll(chat: ChatRoom, question: String, options: List<String>) {
        if (!checkCommunityAndSlowMode(chat)) return
        val cleanQ = question.trim()
        val cleanOpts = options.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(6)
        if (cleanQ.isBlank() || cleanOpts.size < 2) {
            coordinator.showError("Isi pertanyaan dan minimal 2 pilihan polling.")
            return
        }
        val user = (userPrivateState.value as? UiState.Success)?.data
        viewModelScope.launch {
            chatRepo.sendMessage(
                chatId = chat.id,
                memberUids = chat.memberUids,
                senderName = user?.displayName ?: "Saya",
                messageType = MessageType.POLL,
                text = cleanQ,
                pollOptions = cleanOpts,
                disappearTimerSeconds = chat.disappearTimerSeconds
            ).onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun votePoll(chatId: String, message: ChatMessage, optionIndex: Int) {
        viewModelScope.launch {
            chatRepo.togglePollVote(chatId, message, optionIndex)
        }
    }

    fun markChannelPostViewed(chatId: String, messageId: String) {
        viewModelScope.launch {
            chatRepo.markChannelPostViewed(chatId, messageId)
        }
    }

    fun startVoiceRecording(context: Context, chatId: String) {
        if (_isRecordingVn.value) return
        val recorder = VoiceNoteRecorder(context)
        if (!recorder.startRecording()) {
            coordinator.showError("Tidak dapat mengakses mikrofon.")
            return
        }
        vnRecorder = recorder
        _isRecordingVn.value = true
        _isRecordingPaused.value = false
        _isRecordingLocked.value = false
        _recordingSeconds.value = 0
        _recordingWaveform.value = emptyList()
        viewModelScope.launch { chatRepo.setTypingOrRecording(chatId, typing = false, recording = true) }
        coordinator.setIslandEvent(DynamicIslandEvent.LiveStatus("Merekam Voice Note...", recording = true))

        recordingTickerJob?.cancel()
        recordingTickerJob = viewModelScope.launch {
            var ticks = 0
            while (_isRecordingVn.value) {
                delay(200L)
                if (!_isRecordingPaused.value) {
                    ticks++
                    if (ticks % 5 == 0) _recordingSeconds.value += 1
                    val amp = recorder.pollAmplitudeNormalized().toLong()
                    _recordingWaveform.value = (_recordingWaveform.value + amp).takeLast(36)
                }
            }
        }
    }

    fun toggleVoiceRecordingPause() {
        val paused = vnRecorder?.togglePause() ?: return
        _isRecordingPaused.value = paused
    }

    fun lockVoiceRecording() {
        _isRecordingLocked.value = true
    }

    fun cancelVoiceRecording(chatId: String) {
        recordingTickerJob?.cancel()
        vnRecorder?.cancel()
        vnRecorder = null
        _isRecordingVn.value = false
        _isRecordingPaused.value = false
        _isRecordingLocked.value = false
        _recordingSeconds.value = 0
        _recordingWaveform.value = emptyList()
        coordinator.setIslandEvent(DynamicIslandEvent.Idle)
        viewModelScope.launch { chatRepo.setTypingOrRecording(chatId, typing = false, recording = false) }
    }

    fun stopAndSendVoiceNote(chat: ChatRoom) {
        recordingTickerJob?.cancel()
        val duration = _recordingSeconds.value.coerceAtLeast(1).toLong()
        val wave = _recordingWaveform.value.ifEmpty { listOf(22L, 48L, 75L, 42L, 68L, 35L, 54L, 28L) }
        val b64 = vnRecorder?.stopAndEncodeBase64().orEmpty()
        vnRecorder = null
        _isRecordingVn.value = false
        _isRecordingPaused.value = false
        _isRecordingLocked.value = false
        _recordingSeconds.value = 0
        _recordingWaveform.value = emptyList()
        coordinator.setIslandEvent(DynamicIslandEvent.Idle)

        val user = (userPrivateState.value as? UiState.Success)?.data
        val isDev = isPermanentDeveloper || (user?.developer == true)
        if (!isDev && user?.shadowBanned == true) {
            viewModelScope.launch { chatRepo.setTypingOrRecording(chat.id, typing = false, recording = false) }
            coordinator.showToast("Voice Note terkirim")
            return
        }
        if (!checkCommunityAndSlowMode(chat)) {
            viewModelScope.launch { chatRepo.setTypingOrRecording(chat.id, typing = false, recording = false) }
            return
        }
        viewModelScope.launch {
            chatRepo.setTypingOrRecording(chat.id, typing = false, recording = false)
            chatRepo.sendMessage(
                chatId = chat.id,
                memberUids = chat.memberUids,
                senderName = user?.displayName ?: "Saya",
                messageType = MessageType.VOICE_NOTE,
                text = "Voice Note ${duration}s",
                mediaTitle = "Voice Note (${duration}s)",
                mediaMimeOrExt = "M4A",
                mediaDataBase64 = b64,
                voiceDurationSec = duration,
                voiceWaveform = wave,
                disappearTimerSeconds = chat.disappearTimerSeconds
            )
        }
    }

    fun toggleVoiceNotePlayback(context: Context, msg: ChatMessage) {
        if (_playingMessageId.value == msg.id) {
            vnPlayer?.stop()
            _playingMessageId.value = null
            coordinator.setIslandEvent(DynamicIslandEvent.Idle)
            return
        }
        if (vnPlayer == null) vnPlayer = VoiceNotePlayer(context)
        _playingMessageId.value = msg.id
        val speed = _playbackSpeed.value
        coordinator.setIslandEvent(DynamicIslandEvent.PlayingVoiceNote(msg.senderName, speed))
        vnPlayer?.playBase64(msg.mediaDataBase64, speed) {
            _playingMessageId.value = null
            if (coordinator.dynamicIsland.value is DynamicIslandEvent.PlayingVoiceNote) {
                coordinator.setIslandEvent(DynamicIslandEvent.Idle)
            }
        }
    }

    fun cyclePlaybackSpeed() {
        val next = when (_playbackSpeed.value) {
            1.0f -> 1.5f
            1.5f -> 2.0f
            else -> 1.0f
        }
        _playbackSpeed.value = next
        vnPlayer?.setSpeed(next)
        val current = coordinator.dynamicIsland.value
        if (current is DynamicIslandEvent.PlayingVoiceNote) {
            coordinator.setIslandEvent(current.copy(speed = next))
        }
    }

    fun toggleVnPlayPause() {
        val current = coordinator.dynamicIsland.value
        if (current is DynamicIslandEvent.PlayingVoiceNote) {
            val paused = vnPlayer?.togglePauseResume() ?: !current.isPaused
            coordinator.setIslandEvent(current.copy(isPaused = paused))
        }
    }

    fun quickReplyFromDynamicIsland(chatId: String, replyText: String) {
        val clean = replyText.trim()
        if (clean.isBlank()) return
        val room = (chatsState.value as? UiState.Success)?.data?.firstOrNull { it.id == chatId } ?: return
        if (!checkCommunityAndSlowMode(room)) return
        val user = (userPrivateState.value as? UiState.Success)?.data
        viewModelScope.launch {
            chatRepo.sendMessage(
                chatId = room.id,
                memberUids = room.memberUids,
                senderName = user?.displayName ?: "Saya",
                messageType = MessageType.TEXT,
                text = clean,
                disappearTimerSeconds = room.disappearTimerSeconds
            ).onSuccess {
                coordinator.showCloudSyncTransient("Terkirim ke ${room.title}")
            }.onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun editMessage(chatId: String, messageId: String, newText: String) {
        viewModelScope.launch {
            chatRepo.editMessage(chatId, messageId, newText)
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun unsendMessage(chat: ChatRoom, msg: ChatMessage) {
        val antiDelete = (userPrivateState.value as? UiState.Success)?.data?.antiDeleteEnabled == true
        viewModelScope.launch {
            chatRepo.unsendMessage(chat.id, chat.title, msg, antiDelete)
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun toggleReaction(chatId: String, msg: ChatMessage, emoji: String) {
        viewModelScope.launch { chatRepo.toggleReaction(chatId, msg, emoji) }
    }

    fun togglePinMessage(chat: ChatRoom, msg: ChatMessage) {
        viewModelScope.launch { chatRepo.togglePinMessage(chat.id, chat, msg) }
    }

    fun markViewOnceOpened(chatId: String, messageId: String) {
        viewModelScope.launch {
            chatRepo.getViewOnceMedia(chatId, messageId)
                .onSuccess { mediaData ->
                    _viewOnceMediaData.value = _viewOnceMediaData.value + (messageId to mediaData)
                }
                .onFailure { e ->
                    coordinator.showToast(e.message ?: "Gagal membuka media sekali lihat.")
                }
        }
    }

    fun consumeViewOnceMedia(messageId: String): String? {
        return _viewOnceMediaData.value[messageId]?.let { mediaData ->
            _viewOnceMediaData.value = _viewOnceMediaData.value - messageId
            mediaData
        }
    }

    fun translateMessageWithAi(msg: ChatMessage) {
        if (msg.text.isBlank() || _translatedMessages.value.containsKey(msg.id)) return
        val user = (userPrivateState.value as? UiState.Success)?.data
        val isDev = isPermanentDeveloper || (user?.developer == true)
        if (!isDev && !appConfigState.value.aiAssistantEnabled) {
            coordinator.showError("Terjemahan AI sedang dinonaktifkan sementara oleh Developer.")
            return
        }
        if (!isDev) {
            val waitMs = rateLimiter.checkAndRecord("ai_translate", minIntervalMs = 1_500L, maxInWindow = 8, windowMs = 30_000L)
            if (waitMs > 0L) {
                val remainSec = ((waitMs + 999L) / 1000L).coerceAtLeast(1L)
                coordinator.showToast("Terjemahan AI terlalu cepat: tunggu $remainSec detik lagi.")
                return
            }
        }
        if (!translatingMessageIds.add(msg.id)) return
        viewModelScope.launch {
            coordinator.setIslandEvent(DynamicIslandEvent.LiveStatus("@ai menerjemahkan...", recording = false))
            try {
                aiService.translateMessage(msg.text).onSuccess { translated ->
                    _translatedMessages.value = _translatedMessages.value + (msg.id to translated)
                }.onFailure { err ->
                    coordinator.showError(err.localizedMessage ?: "Gagal menerjemahkan pesan")
                }
            } finally {
                translatingMessageIds.remove(msg.id)
                if (translatingMessageIds.isEmpty()) {
                    val island = coordinator.dynamicIsland.value
                    if (island is DynamicIslandEvent.LiveStatus && island.label.startsWith("@ai")) {
                        coordinator.setIslandEvent(DynamicIslandEvent.Idle)
                    }
                }
            }
        }
    }

    fun scheduleMessage(chatId: String, text: String, delayMinutes: Int) {
        if (text.isBlank()) return
        val targetMs = System.currentTimeMillis() + delayMinutes * 60_000L
        viewModelScope.launch {
            socialRepo.scheduleMessage(chatId, text, targetMs)
                .onSuccess { coordinator.showToast("Pesan dijadwalkan untuk $delayMinutes menit lagi") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun cancelScheduledMessage(scheduledId: String) {
        viewModelScope.launch { socialRepo.markScheduledSentOrCancelled(scheduledId, "CANCELLED") }
    }

    fun updateDisappearTimer(chatId: String, seconds: Long) {
        viewModelScope.launch {
            chatRepo.updateChatSettings(chatId, disappearTimerSeconds = seconds)
                .onSuccess {
                    val label = when (seconds) {
                        5L -> "5 detik"
                        60L -> "1 menit"
                        3600L -> "1 jam"
                        86400L -> "24 jam"
                        else -> "Nonaktif"
                    }
                    coordinator.showToast("Timer pesan hilang: $label")
                }
        }
    }

    fun toggleChatLock(chat: ChatRoom) {
        viewModelScope.launch {
            chatRepo.updateChatSettings(chat.id, locked = !chat.locked)
                .onSuccess {
                    coordinator.showToast(if (!chat.locked) "Chat dipindahkan ke Folder Terkunci" else "Kunci chat dibuka")
                }
        }
    }

    fun leaveChannel(chatId: String) {
        viewModelScope.launch {
            chatRepo.leavePublicChannel(chatId)
                .onSuccess {
                    if (coordinator.selectedChatId.value == chatId) coordinator.selectChat(null)
                    coordinator.showToast("Berhenti mengikuti channel")
                }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun updateRoomManagement(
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
    ) {
        viewModelScope.launch {
            chatRepo.updateGroupOrChannelManagement(
                chatId = chatId,
                title = title,
                description = description,
                onlyAdminsCanPost = onlyAdminsCanPost,
                moderatorUids = moderatorUids,
                memberUids = memberUids,
                adminUids = adminUids,
                channelHandle = channelHandle,
                publicChannel = publicChannel,
                verified = verified,
                verifiedBadgeType = verifiedBadgeType,
                avatarEmoji = avatarEmoji
            ).onSuccess { coordinator.showToast("Pengaturan diperbarui") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun transferChannelOwnership(chat: ChatRoom, newOwnerUid: String) {
        if (chat.ownerId != currentUserId) {
            coordinator.showError("Hanya pemilik channel yang dapat mentransfer kepemilikan.")
            return
        }
        if (newOwnerUid == currentUserId) {
            coordinator.showError("Tidak dapat mentransfer kepemilikan ke diri sendiri.")
            return
        }
        if (newOwnerUid.isBlank()) {
            coordinator.showError("UID owner baru tidak boleh kosong.")
            return
        }
        viewModelScope.launch {
            chatRepo.transferChannelOwnership(chat.id, newOwnerUid, chat.adminUids)
                .onSuccess { coordinator.showToast("Kepemilikan channel berhasil dipindahkan") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun deleteChannel(chatId: String) {
        viewModelScope.launch {
            chatRepo.deleteChannel(chatId)
                .onSuccess {
                    if (coordinator.selectedChatId.value == chatId) coordinator.selectChat(null)
                    coordinator.showToast("Channel dihapus permanen")
                }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun updateWatchParty(chatId: String, url: String, title: String, playing: Boolean, positionMs: Long) {
        viewModelScope.launch {
            socialRepo.updateWatchParty(chatId, url, title, playing, positionMs)
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun updateMiniGame(chatId: String, type: GameType, state: String, nextTurnUid: String, scoreSummary: String) {
        viewModelScope.launch {
            socialRepo.updateMiniGame(chatId, type, state, nextTurnUid, scoreSummary)
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        recordingTickerJob?.cancel()
        typingIdleJob?.cancel()
        stopLiveLocationTracking()
        vnRecorder?.cancel()
        vnPlayer?.stop()
    }
}
