package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.IxztChatRepository
import com.example.data.IxztDeveloperRepository
import com.example.data.IxztProfileSocialRepository
import com.example.model.AppConfig
import com.example.model.CallSession
import com.example.model.ChatRoom
import com.example.model.ChatType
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

class CallViewModel(
    private val socialRepo: IxztProfileSocialRepository,
    private val chatRepo: IxztChatRepository,
    private val devRepo: IxztDeveloperRepository,
    private val coordinator: IxztSessionCoordinator,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "CallVM"
    }

    val activeCallsState: StateFlow<UiState<List<CallSession>>> =
        chatRepo.observeActiveCalls(currentUserId).toUiStateFlow(viewModelScope, TAG)

    val callHistoryState: StateFlow<UiState<List<CallSession>>> =
        chatRepo.observeCallHistory(currentUserId)
            .toUiStateFlow(viewModelScope, TAG, UiState.Success(emptyList()))

    private val userPrivateState: StateFlow<UiState<UserPrivate?>> =
        socialRepo.observeUserPrivate(currentUserId).toUiStateFlow(viewModelScope, TAG)

    private val chatsState: StateFlow<UiState<List<ChatRoom>>> =
        chatRepo.observeChats(currentUserId).toUiStateFlow(viewModelScope, TAG)

    private val appConfigState: StateFlow<AppConfig> =
        devRepo.observeAppConfig(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(IXZT_STOP_TIMEOUT_MS), AppConfig())

    private val _pipCallMinimized = MutableStateFlow(false)
    val pipCallMinimized: StateFlow<Boolean> = _pipCallMinimized.asStateFlow()

    private val isPermanentDeveloper: Boolean
        get() = IxztOwnerPrivilege.isOwnerEmail(Firebase.auth.currentUser?.email)

    fun setPipMinimized(minimized: Boolean) {
        _pipCallMinimized.value = minimized
    }

    fun startCall(chat: ChatRoom, callType: String) {
        if (chat.chatType == ChatType.CHANNEL.name) {
            coordinator.showError("Panggilan suara & video hanya tersedia di Chat Pribadi dan Grup.")
            return
        }
        val user = (userPrivateState.value as? UiState.Success)?.data
        val isDev = isPermanentDeveloper || (user?.developer == true)
        val cfg = appConfigState.value
        if (!isDev) {
            if (callType == "VOICE" && !cfg.voiceCallEnabled) {
                coordinator.showError("Fitur Voice Call sedang dinonaktifkan oleh Developer.")
                return
            }
            if (callType == "VIDEO" && !cfg.videoCallEnabled) {
                coordinator.showError("Fitur Video Call sedang dinonaktifkan oleh Developer.")
                return
            }
        }
        _pipCallMinimized.value = false
        viewModelScope.launch {
            socialRepo.startCallSession(chat, user?.displayName ?: "Saya", callType)
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun startCallWithPeer(peer: PublicProfile, callType: String) {
        val user = (userPrivateState.value as? UiState.Success)?.data
        val isDev = isPermanentDeveloper || (user?.developer == true)
        val cfg = appConfigState.value
        if (!isDev) {
            if (callType == "VOICE" && !cfg.voiceCallEnabled) {
                coordinator.showError("Fitur Voice Call sedang dinonaktifkan oleh Developer.")
                return
            }
            if (callType == "VIDEO" && !cfg.videoCallEnabled) {
                coordinator.showError("Fitur Video Call sedang dinonaktifkan oleh Developer.")
                return
            }
        }
        _pipCallMinimized.value = false
        viewModelScope.launch {
            val existing = (chatsState.value as? UiState.Success)?.data
                ?.firstOrNull { it.chatType == ChatType.DIRECT.name && it.memberUids.contains(peer.userId) }
            if (existing != null) {
                socialRepo.startCallSession(existing, user?.displayName ?: "Saya", callType)
                    .onFailure { coordinator.showError(it.localizedMessage) }
                return@launch
            }
            chatRepo.createChatRoom(
                title = peer.displayName,
                chatType = ChatType.DIRECT,
                memberUids = listOf(peer.userId),
                avatarEmoji = peer.avatarEmoji,
                welcomeText = "Terhubung dengan @${peer.username} (${peer.xztId})"
            ).onSuccess { newId ->
                val tempRoom = ChatRoom(
                    id = newId,
                    title = peer.displayName,
                    chatType = ChatType.DIRECT.name,
                    memberUids = listOf(currentUserId, peer.userId)
                )
                socialRepo.startCallSession(tempRoom, user?.displayName ?: "Saya", callType)
                    .onFailure { coordinator.showError(it.localizedMessage) }
            }.onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun updateCallState(callId: String, status: String? = null, muted: Boolean? = null, videoEnabled: Boolean? = null) {
        viewModelScope.launch {
            socialRepo.updateCallSession(callId, status, muted, videoEnabled)
        }
    }
}
