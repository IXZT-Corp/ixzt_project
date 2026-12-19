package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ClientRateLimiter
import com.example.data.IxztChatRepository
import com.example.data.IxztDeveloperRepository
import com.example.data.IxztProfileSocialRepository
import com.example.model.AppConfig
import com.example.model.ChatRoom
import com.example.model.ChatType
import com.example.model.ContactRequest
import com.example.model.IxztOwnerPrivilege
import com.example.model.PublicProfile
import com.example.model.UiState
import com.example.model.UserPrivate
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ParsedDeepLink {
    data class Channel(val handle: String) : ParsedDeepLink
    data class Profile(val handle: String) : ParsedDeepLink
    data class Invalid(val reason: String) : ParsedDeepLink
}

object DeepLinkParser {
    private val HANDLE_REGEX = Regex("^[a-z0-9._-]{1,40}$")
    private val ALLOWED_HTTPS_HOSTS = setOf("ixzt.app", "www.ixzt.app")

    fun parse(rawUri: String): ParsedDeepLink {
        val trimmed = rawUri.trim()
        if (trimmed.isBlank()) {
            return ParsedDeepLink.Invalid("Tautan kosong.")
        }

        // Direct @handle shortcut (from in-app search/QR input without scheme)
        if (!trimmed.contains("://") && !trimmed.contains("/")) {
            val clean = trimmed.removePrefix("@").lowercase()
            return if (clean.matches(HANDLE_REGEX)) {
                ParsedDeepLink.Profile(clean)
            } else {
                ParsedDeepLink.Invalid("Format username iXZT tidak valid.")
            }
        }

        val normalized = if (!trimmed.contains("://") &&
            (trimmed.startsWith("ixzt.app/", ignoreCase = true) ||
                trimmed.startsWith("www.ixzt.app/", ignoreCase = true))
        ) {
            "https://$trimmed"
        } else {
            trimmed
        }

        val uri = runCatching { java.net.URI(normalized) }.getOrNull()
            ?: return ParsedDeepLink.Invalid("Tautan tidak dapat dibaca.")
        val scheme = uri.scheme.orEmpty().lowercase()
        val host = uri.host.orEmpty().lowercase()
        val segments = uri.path.orEmpty().split("/").filter { it.isNotBlank() }

        when (scheme) {
            "https" -> {
                if (host !in ALLOWED_HTTPS_HOSTS) {
                    return ParsedDeepLink.Invalid("Tautan ditolak: domain '$host' bukan domain resmi ixzt.app.")
                }
                val kind = segments.firstOrNull()?.lowercase().orEmpty()
                val rawTarget = segments.getOrNull(1).orEmpty().removePrefix("@").lowercase()
                if (!rawTarget.matches(HANDLE_REGEX)) {
                    return ParsedDeepLink.Invalid("Tautan profil atau channel iXZT tidak lengkap.")
                }
                return when (kind) {
                    "c" -> ParsedDeepLink.Channel(rawTarget)
                    "u" -> ParsedDeepLink.Profile(rawTarget)
                    else -> ParsedDeepLink.Invalid("Jalur tautan iXZT tidak dikenal.")
                }
            }
            "ixzt" -> {
                val rawTarget = segments.firstOrNull().orEmpty().removePrefix("@").lowercase()
                if (!rawTarget.matches(HANDLE_REGEX)) {
                    return ParsedDeepLink.Invalid("Format deep link ixzt:// tidak valid.")
                }
                return when (host) {
                    "c" -> ParsedDeepLink.Channel(rawTarget)
                    "u" -> ParsedDeepLink.Profile(rawTarget)
                    else -> ParsedDeepLink.Invalid("Host deep link ixzt://$host tidak dikenali.")
                }
            }
            else -> {
                return ParsedDeepLink.Invalid("Skema tautan '$scheme' tidak didukung demi keamanan.")
            }
        }
    }
}

class ChatListViewModel(
    private val chatRepo: IxztChatRepository,
    private val socialRepo: IxztProfileSocialRepository,
    private val devRepo: IxztDeveloperRepository,
    private val coordinator: IxztSessionCoordinator,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "ChatListVM"
    }

    val chatsState: StateFlow<UiState<List<ChatRoom>>> =
        chatRepo.observeChats(currentUserId).toUiStateFlow(viewModelScope, TAG)

    val publicChannelsState: StateFlow<UiState<List<ChatRoom>>> =
        chatRepo.observePublicChannels(currentUserId).toUiStateFlow(viewModelScope, TAG)

    val publicDirectoryState: StateFlow<UiState<List<PublicProfile>>> =
        socialRepo.observePublicDirectory(currentUserId).toUiStateFlow(viewModelScope, TAG)

    val contactRequestsState: StateFlow<UiState<List<ContactRequest>>> =
        socialRepo.observeContactRequests(currentUserId)
            .toUiStateFlow(viewModelScope, TAG, UiState.Success(emptyList()))

    private val userPrivateState: StateFlow<UiState<UserPrivate?>> =
        socialRepo.observeUserPrivate(currentUserId).toUiStateFlow(viewModelScope, TAG)

    private val appConfigState: StateFlow<AppConfig> =
        devRepo.observeAppConfig(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(IXZT_STOP_TIMEOUT_MS), AppConfig())

    private val _lockedUnlocked = MutableStateFlow(false)
    val lockedUnlocked: StateFlow<Boolean> = _lockedUnlocked.asStateFlow()

    private val _pendingContactPrompt = MutableStateFlow<PublicProfile?>(null)
    val pendingContactPrompt: StateFlow<PublicProfile?> = _pendingContactPrompt.asStateFlow()

    private val isPermanentDeveloper: Boolean
        get() = IxztOwnerPrivilege.isOwnerEmail(Firebase.auth.currentUser?.email)

    private val rateLimiter = ClientRateLimiter()

    fun selectChat(chatId: String?) {
        coordinator.selectChat(chatId)
    }

    fun unlockLockedFolder(unlocked: Boolean) {
        _lockedUnlocked.value = unlocked
    }

    fun createChatWithPeer(peer: PublicProfile) {
        viewModelScope.launch {
            val existing = (chatsState.value as? UiState.Success)?.data
                ?.firstOrNull { it.chatType == ChatType.DIRECT.name && it.memberUids.contains(peer.userId) }
            if (existing != null) {
                coordinator.selectChat(existing.id)
                return@launch
            }
            chatRepo.createChatRoom(
                title = peer.displayName,
                chatType = ChatType.DIRECT,
                memberUids = listOf(peer.userId),
                avatarEmoji = peer.avatarEmoji,
                welcomeText = "Terhubung dengan @${peer.username} (${peer.xztId})"
            ).onSuccess { newId -> coordinator.selectChat(newId) }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun createGroupOrChannel(
        title: String,
        isChannel: Boolean,
        memberUids: List<String>,
        description: String = "",
        channelHandle: String = "",
        publicChannel: Boolean = isChannel,
        onlyAdminsCanPost: Boolean = isChannel,
        verified: Boolean = false,
        avatarEmoji: String = if (isChannel) "📢" else "👥"
    ) {
        val user = (userPrivateState.value as? UiState.Success)?.data
        val isDev = isPermanentDeveloper || (user?.developer == true)
        if (isChannel && !appConfigState.value.channelCreateEnabled && !isDev) {
            coordinator.showError("Pembuatan channel baru sedang dinonaktifkan sementara oleh Developer.")
            return
        }
        if (!isDev) {
            val waitMs = rateLimiter.checkAndRecord("create_room", minIntervalMs = 2_000L, maxInWindow = 4, windowMs = 60_000L)
            if (waitMs > 0L) {
                val remainSec = ((waitMs + 999L) / 1000L).coerceAtLeast(1L)
                coordinator.showError("Terlalu sering membuat grup/channel: tunggu $remainSec detik lagi.")
                return
            }
        }
        viewModelScope.launch {
            chatRepo.createChatRoom(
                title = title,
                chatType = if (isChannel) ChatType.CHANNEL else ChatType.GROUP,
                memberUids = memberUids,
                publicChannel = publicChannel,
                avatarEmoji = avatarEmoji,
                description = description,
                channelHandle = channelHandle,
                verified = verified && isDev,
                onlyAdminsCanPost = onlyAdminsCanPost,
                welcomeText = if (isChannel) "Saluran siaran $title dibuat." else "Grup $title siap digunakan!"
            ).onSuccess { newId -> coordinator.selectChat(newId) }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun joinChannel(chatId: String) {
        viewModelScope.launch {
            chatRepo.joinPublicChannel(chatId)
                .onSuccess { coordinator.selectChat(chatId) }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun togglePinChat(chatId: String) {
        val current = (userPrivateState.value as? UiState.Success)?.data?.pinnedChatIds ?: emptyList()
        val updated = if (current.contains(chatId)) current - chatId else (current + chatId).take(20)
        viewModelScope.launch {
            socialRepo.updateUserSettings(mapOf("pinnedChatIds" to updated))
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun toggleContact(targetUid: String) {
        val current = (userPrivateState.value as? UiState.Success)?.data?.contactUids ?: emptyList()
        val adding = !current.contains(targetUid)
        val updated = if (adding) (current + targetUid).take(100) else current - targetUid
        viewModelScope.launch {
            socialRepo.updateUserSettings(mapOf("contactUids" to updated))
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
        coordinator.showToast(if (adding) "Ditambahkan ke Kontak" else "Dihapus dari Kontak")
    }

    fun sendContactRequest(peer: PublicProfile) {
        val user = (userPrivateState.value as? UiState.Success)?.data ?: return
        val isDev = isPermanentDeveloper || user.developer
        if (!isDev) {
            val waitMs = rateLimiter.checkAndRecord("contact_req", minIntervalMs = 1_500L, maxInWindow = 5, windowMs = 30_000L)
            if (waitMs > 0L) {
                val remainSec = ((waitMs + 999L) / 1000L).coerceAtLeast(1L)
                coordinator.showError("Batas permintaan kontak: tunggu $remainSec detik lagi.")
                return
            }
        }
        viewModelScope.launch {
            socialRepo.sendContactRequest(user, peer)
                .onSuccess { coordinator.showToast("Permintaan chat dikirim ke @${peer.username}") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun respondContactRequest(req: ContactRequest, accept: Boolean) {
        viewModelScope.launch {
            socialRepo.respondContactRequest(req, accept)
                .onSuccess {
                    coordinator.showToast(
                        if (accept) "${req.fromName} ditambahkan ke Kontak" else "Permintaan ditolak"
                    )
                }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun resolveDeepLink(rawUri: String) {
        val parsed = DeepLinkParser.parse(rawUri)
        when (parsed) {
            is ParsedDeepLink.Invalid -> {
                coordinator.showError(parsed.reason)
                return
            }
            is ParsedDeepLink.Channel -> {
                val rawHandle = parsed.handle
                viewModelScope.launch {
                    // Notification deep links carry the raw chatId: open it when it is a known chat
                    val byId = ((chatsState.value as? UiState.Success)?.data.orEmpty())
                        .firstOrNull { it.id.equals(rawHandle, ignoreCase = true) }
                    if (byId != null) {
                        coordinator.selectChat(byId.id)
                        return@launch
                    }

                    val localChan = ((chatsState.value as? UiState.Success)?.data.orEmpty() +
                        (publicChannelsState.value as? UiState.Success)?.data.orEmpty())
                        .firstOrNull {
                            it.chatType == ChatType.CHANNEL.name &&
                                it.channelHandle.equals(rawHandle, ignoreCase = true)
                        } ?: chatRepo.findPublicChannelByHandle(rawHandle)

                    if (localChan != null) {
                        if (!localChan.memberUids.contains(currentUserId)) {
                            chatRepo.joinPublicChannel(localChan.id)
                        }
                        coordinator.selectChat(localChan.id)
                        coordinator.showToast("Membuka channel ${localChan.title}")
                    } else {
                        // Cold start from a notification: the chat list may still be loading,
                        // so fetch the chat directly (rules allow the get for members).
                        val direct = chatRepo.findChatById(rawHandle)
                        if (direct != null) {
                            coordinator.selectChat(direct.id)
                        } else {
                            coordinator.showError("Channel @$rawHandle tidak ditemukan.")
                        }
                    }
                }
            }
            is ParsedDeepLink.Profile -> {
                val rawHandle = parsed.handle
                viewModelScope.launch {
                    val directory = (publicDirectoryState.value as? UiState.Success)?.data ?: emptyList()
                    val peer = directory.firstOrNull {
                        it.username.equals(rawHandle, ignoreCase = true) ||
                            it.xztId.equals(rawHandle, ignoreCase = true) ||
                            it.userId == rawHandle
                    } ?: socialRepo.findPublicProfileByUsername(rawHandle)

                    if (peer == null) {
                        coordinator.showError("Profil @$rawHandle tidak ditemukan di direktori iXZT.")
                    } else if (peer.userId == currentUserId) {
                        coordinator.showToast("Ini adalah tautan profil iXZT Anda sendiri (@${peer.username}).")
                    } else {
                        _pendingContactPrompt.value = peer
                    }
                }
            }
        }
    }

    fun dismissContactPrompt() {
        _pendingContactPrompt.value = null
    }

    fun confirmAddContactFromPrompt(peer: PublicProfile, startChatAfter: Boolean) {
        _pendingContactPrompt.value = null
        val user = (userPrivateState.value as? UiState.Success)?.data
        val current = user?.contactUids ?: emptyList()
        if (!current.contains(peer.userId)) {
            viewModelScope.launch {
                socialRepo.updateUserSettings(
                    mapOf("contactUids" to (current + peer.userId).distinct().take(100))
                )
            }
        }
        if (peer.directChatPermission == "APPROVAL" && !current.contains(peer.userId) && user != null) {
            viewModelScope.launch {
                socialRepo.sendContactRequest(user, peer)
            }
            coordinator.showToast("${peer.displayName} ditambahkan ke kontak & permintaan chat dikirim")
        } else {
            coordinator.showToast("${peer.displayName} (@${peer.username}) ditambahkan ke Kontak!")
            if (startChatAfter) {
                createChatWithPeer(peer)
            }
        }
    }

    fun submitReport(targetType: String, targetId: String, targetName: String, reason: String) {
        val user = (userPrivateState.value as? UiState.Success)?.data
        val isDev = isPermanentDeveloper || (user?.developer == true)
        if (!isDev) {
            val waitMs = rateLimiter.checkAndRecord("submit_report", minIntervalMs = 3_000L, maxInWindow = 3, windowMs = 60_000L)
            if (waitMs > 0L) {
                val remainSec = ((waitMs + 999L) / 1000L).coerceAtLeast(1L)
                coordinator.showError("Laporan dikirim terlalu cepat: tunggu $remainSec detik lagi.")
                return
            }
        }
        viewModelScope.launch {
            devRepo.submitReport(
                reporterName = user?.displayName ?: "Pengguna iXZT",
                targetType = targetType,
                targetId = targetId,
                targetName = targetName,
                reason = reason
            ).onSuccess { coordinator.showToast("Laporan / masukan terkirim ke Developer iXZT") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }
}
