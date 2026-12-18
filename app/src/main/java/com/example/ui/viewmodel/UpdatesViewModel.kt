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
import com.example.model.IxztOwnerPrivilege
import com.example.model.MessageType
import com.example.model.PublicProfile
import com.example.model.StoryPost
import com.example.model.UiState
import com.example.model.UserPrivate
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UpdatesViewModel(
    private val socialRepo: IxztProfileSocialRepository,
    private val chatRepo: IxztChatRepository,
    private val devRepo: IxztDeveloperRepository,
    private val coordinator: IxztSessionCoordinator,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "UpdatesVM"
    }

    val storiesState: StateFlow<UiState<List<StoryPost>>> =
        socialRepo.observeStories(currentUserId).toUiStateFlow(viewModelScope, TAG)

    private val userPrivateState: StateFlow<UiState<UserPrivate?>> =
        socialRepo.observeUserPrivate(currentUserId).toUiStateFlow(viewModelScope, TAG)

    private val chatsState: StateFlow<UiState<List<ChatRoom>>> =
        chatRepo.observeChats(currentUserId).toUiStateFlow(viewModelScope, TAG)

    private val publicDirectoryState: StateFlow<UiState<List<PublicProfile>>> =
        socialRepo.observePublicDirectory(currentUserId).toUiStateFlow(viewModelScope, TAG)

    private val appConfigState: StateFlow<AppConfig> =
        devRepo.observeAppConfig(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(IXZT_STOP_TIMEOUT_MS), AppConfig())

    private val isPermanentDeveloper: Boolean
        get() = IxztOwnerPrivilege.isOwnerEmail(Firebase.auth.currentUser?.email)

    private val rateLimiter = ClientRateLimiter()

    fun createStory(
        caption: String,
        musicTitle: String,
        musicArtist: String,
        preset: String,
        imageBase64: String = "",
        fontStyle: String = "DISPLAY"
    ) {
        val user = (userPrivateState.value as? UiState.Success)?.data
        val isDev = isPermanentDeveloper || (user?.developer == true)
        if (!isDev && !appConfigState.value.storyCreateEnabled) {
            coordinator.showError("Pembuatan Status/Story baru sedang dinonaktifkan sementara oleh Developer.")
            return
        }
        if (!isDev && user?.shadowBanned == true) {
            coordinator.showToast("Status iOS 17 dipublikasikan (24 jam)")
            return
        }
        if (!isDev) {
            val waitMs = rateLimiter.checkAndRecord("create_story", minIntervalMs = 3_000L, maxInWindow = 5, windowMs = 60_000L)
            if (waitMs > 0L) {
                val remainSec = ((waitMs + 999L) / 1000L).coerceAtLeast(1L)
                coordinator.showError("Terlalu sering membuat Status: tunggu $remainSec detik lagi.")
                return
            }
        }
        val devVisible = isDev && (user?.developerModeActive != false)
        viewModelScope.launch {
            socialRepo.createStory(
                authorName = user?.displayName ?: "iXZT User",
                authorAvatarEmoji = user?.avatarEmoji ?: "✨",
                caption = caption,
                musicTitle = musicTitle,
                musicArtist = musicArtist,
                backgroundPreset = preset,
                fontStyle = fontStyle,
                imageBase64 = imageBase64,
                globalDevStatus = devVisible,
                authorVerified = user?.verified == true || isDev,
                authorVerifiedBadgeType = user?.verifiedBadgeType ?: if (isDev) "BLUE" else "NONE",
                authorDevVisible = devVisible
            ).onSuccess {
                coordinator.showToast(
                    if (devVisible) "Status Global Developer dipublikasikan!" else "Status iOS 17 dipublikasikan (24 jam)"
                )
            }.onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun boostStory(story: StoryPost) {
        viewModelScope.launch {
            val next = !story.boosted
            socialRepo.boostStory(story.id, next)
                .onSuccess {
                    coordinator.showToast(if (next) "Status disorot & di-Boost! ⚡" else "Boost status dimatikan")
                }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun replyToStory(story: StoryPost, replyText: String) {
        val clean = replyText.trim()
        if (clean.isBlank()) return
        val user = (userPrivateState.value as? UiState.Success)?.data
        val isDev = isPermanentDeveloper || (user?.developer == true)
        if (!isDev) {
            val waitMs = rateLimiter.checkAndRecord("reply_story", minIntervalMs = 1_500L, maxInWindow = 8, windowMs = 30_000L)
            if (waitMs > 0L) {
                val remainSec = ((waitMs + 999L) / 1000L).coerceAtLeast(1L)
                coordinator.showError("Balasan status terlalu cepat: tunggu $remainSec detik lagi.")
                return
            }
        }
        val directory = (publicDirectoryState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            if (story.authorUid == currentUserId) {
                coordinator.showToast("Balasan status Anda dicatat: $clean")
                return@launch
            }
            val existing = (chatsState.value as? UiState.Success)?.data
                ?.firstOrNull { it.chatType == ChatType.DIRECT.name && it.memberUids.contains(story.authorUid) }
            val roomId = if (existing != null) {
                existing.id
            } else {
                val peer = directory.firstOrNull { it.userId == story.authorUid }
                chatRepo.createChatRoom(
                    title = peer?.displayName ?: story.authorName,
                    chatType = ChatType.DIRECT,
                    memberUids = listOf(story.authorUid),
                    avatarEmoji = story.authorAvatarEmoji.ifBlank { "✨" },
                    welcomeText = ""
                ).getOrNull()
            }
            if (roomId != null) {
                val roomMembers = existing?.memberUids ?: listOf(currentUserId, story.authorUid)
                chatRepo.sendMessage(
                    chatId = roomId,
                    memberUids = roomMembers,
                    senderName = user?.displayName ?: "Saya",
                    messageType = MessageType.TEXT,
                    text = "💬 Balas Status (\"${story.caption.take(40)}\"): $clean"
                ).onSuccess {
                    coordinator.showToast("Balasan dikirim ke ${story.authorName}")
                }.onFailure {
                    coordinator.showError(it.localizedMessage)
                }
            }
        }
    }

    fun deleteStory(storyId: String) {
        viewModelScope.launch {
            socialRepo.deleteStory(storyId)
                .onSuccess { coordinator.showToast("Status dihapus") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun markStoryViewed(storyId: String) {
        val ghost = (userPrivateState.value as? UiState.Success)?.data?.ghostMode == true
        viewModelScope.launch { socialRepo.markStoryViewed(storyId, ghost) }
    }
}
