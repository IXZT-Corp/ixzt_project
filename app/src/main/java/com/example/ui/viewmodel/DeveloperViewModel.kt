package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.IxztChatRepository
import com.example.data.IxztDeveloperRepository
import com.example.model.AppConfig
import com.example.model.ChatRoom
import com.example.model.DeveloperAuditLog
import com.example.model.DeveloperReport
import com.example.model.GlobalAnnouncement
import com.example.model.MessageType
import com.example.model.StoryPost
import com.example.model.UserPrivate
import com.example.model.VerifiedBadgeType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DeveloperViewModel(
    private val devRepo: IxztDeveloperRepository,
    private val chatRepo: IxztChatRepository,
    private val coordinator: IxztSessionCoordinator,
    private val currentUserId: String
) : ViewModel() {

    val appConfigState: StateFlow<AppConfig> =
        devRepo.observeAppConfig(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(IXZT_STOP_TIMEOUT_MS), AppConfig())

    val announcementsState: StateFlow<List<GlobalAnnouncement>> =
        devRepo.observeAnnouncements(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(IXZT_STOP_TIMEOUT_MS), emptyList())

    val allUsersAdminState: StateFlow<List<UserPrivate>> =
        devRepo.observeAllUsersAdmin(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(IXZT_STOP_TIMEOUT_MS), emptyList())

    val allChatsAdminState: StateFlow<List<ChatRoom>> =
        devRepo.observeAllChatsAdmin(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(IXZT_STOP_TIMEOUT_MS), emptyList())

    val allStoriesAdminState: StateFlow<List<StoryPost>> =
        devRepo.observeAllStoriesAdmin(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(IXZT_STOP_TIMEOUT_MS), emptyList())

    val reportsAdminState: StateFlow<List<DeveloperReport>> =
        devRepo.observeReportsAdmin(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(IXZT_STOP_TIMEOUT_MS), emptyList())

    val auditLogsAdminState: StateFlow<List<DeveloperAuditLog>> =
        devRepo.observeAuditLogsAdmin(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(IXZT_STOP_TIMEOUT_MS), emptyList())

    fun devToggleModeActive(active: Boolean) {
        viewModelScope.launch {
            devRepo.setDeveloperModeActive(active)
                .onSuccess {
                    coordinator.showToast(if (active) "Mode Developer Publik AKTIF" else "Mode Developer Publik DISEMBUNYIKAN")
                }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devVerifyUser(targetUid: String, verified: Boolean, badgeType: VerifiedBadgeType) {
        viewModelScope.launch {
            devRepo.verifyUser(targetUid, verified, badgeType)
                .onSuccess {
                    coordinator.showToast(if (verified) "Lencana ${badgeType.label} diberikan" else "Verifikasi dicabut")
                }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devMassVerify(uids: List<String>, badgeType: VerifiedBadgeType) {
        viewModelScope.launch {
            devRepo.massVerifyUsers(uids, badgeType)
                .onSuccess { coordinator.showToast("Mass verify ${uids.size} pengguna selesai") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devVerifyChat(chatId: String, verified: Boolean, badgeType: VerifiedBadgeType) {
        viewModelScope.launch {
            devRepo.verifyChatRoom(chatId, verified, badgeType)
                .onSuccess {
                    coordinator.showToast(if (verified) "Channel/Grup diverifikasi" else "Verifikasi Channel/Grup dicabut")
                }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devBanUser(targetUid: String, banned: Boolean, reason: String) {
        viewModelScope.launch {
            devRepo.banUser(targetUid, banned, reason)
                .onSuccess { coordinator.showToast(if (banned) "Akun diblokir permanen" else "Blokir akun dibuka") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devSuspendUser(targetUid: String, hours: Long) {
        viewModelScope.launch {
            devRepo.suspendUser(targetUid, hours)
                .onSuccess { coordinator.showToast(if (hours > 0L) "Akun disuspend $hours jam" else "Suspend dicabut") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devToggleShadowBan(targetUid: String, shadowBanned: Boolean) {
        viewModelScope.launch {
            devRepo.toggleShadowBan(targetUid, shadowBanned)
                .onSuccess { coordinator.showToast(if (shadowBanned) "Shadow-ban diaktifkan" else "Shadow-ban dimatikan") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devForceLogoutUser(targetUid: String) {
        viewModelScope.launch {
            devRepo.forceLogoutUser(targetUid)
                .onSuccess { coordinator.showToast("Sinyal Force Logout dikirim ke target") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devDeleteChat(chatId: String) {
        viewModelScope.launch {
            devRepo.deleteChatForce(chatId)
                .onSuccess {
                    if (coordinator.selectedChatId.value == chatId) coordinator.selectChat(null)
                    coordinator.showToast("Grup/Channel dihapus oleh Developer")
                }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devDeleteStory(storyId: String) {
        viewModelScope.launch {
            devRepo.deleteStoryForce(storyId)
                .onSuccess { coordinator.showToast("Status dihapus oleh Developer") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devPublishAnnouncement(title: String, body: String, actionLabel: String, actionLink: String, imageBase64: String) {
        viewModelScope.launch {
            devRepo.publishAnnouncement(title, body, actionLabel, actionLink, imageBase64)
                .onSuccess { coordinator.showToast("Pengumuman Pop-Up Global diterbitkan!") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devDeleteAnnouncement(announcementId: String) {
        viewModelScope.launch {
            devRepo.deleteAnnouncement(announcementId)
                .onSuccess { coordinator.showToast("Pengumuman dihapus") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devSendIslandBroadcast(title: String, body: String) {
        viewModelScope.launch {
            devRepo.sendIslandBroadcast(title, body)
                .onSuccess { coordinator.showToast("Siaran Dynamic Island dikirim ke seluruh user!") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devSendOfficialMessage(room: ChatRoom, text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            chatRepo.sendMessage(
                chatId = room.id,
                memberUids = room.memberUids,
                senderName = "iXZT Official",
                senderType = "SYSTEM",
                messageType = MessageType.TEXT,
                text = "📣 $clean"
            ).onSuccess { coordinator.showToast("Pesan resmi terkirim ke ${room.title}") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devForcePinChannel(chatId: String, pin: Boolean) {
        viewModelScope.launch {
            devRepo.forcePinChannel(chatId, pin)
                .onSuccess { coordinator.showToast(if (pin) "Channel di-pin teratas secara global" else "Pin global dilepas") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devUpdateAppConfig(updates: Map<String, Any>, auditDetail: String) {
        viewModelScope.launch {
            devRepo.updateAppConfig(updates, auditDetail)
                .onSuccess { coordinator.showToast(auditDetail) }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devGrantVip(targetUid: String, granted: Boolean) {
        viewModelScope.launch {
            devRepo.grantVip(targetUid, granted)
                .onSuccess {
                    coordinator.showToast(if (granted) "Status VIP & Lencana Emas diberikan" else "Status VIP dicabut")
                }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devBoostChannel(chatId: String, score: Long) {
        viewModelScope.launch {
            devRepo.boostChannel(chatId, score)
                .onSuccess { coordinator.showToast("Boost ranking channel diperbarui ($score)") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devForceRenameUser(targetUid: String, newUsername: String, newDisplayName: String?) {
        viewModelScope.launch {
            devRepo.forceRenameUser(targetUid, newUsername, newDisplayName)
                .onSuccess { coordinator.showToast("Identitas pengguna berhasil diubah paksa") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devPurgeExpiredMedia() {
        viewModelScope.launch {
            devRepo.purgeExpiredStories()
                .onSuccess { removed -> coordinator.showToast("Membersihkan $removed status kadaluwarsa") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devResolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            devRepo.resolveReport(reportId, status)
                .onSuccess { coordinator.showToast("Status laporan: $status") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devSetCustomFlair(targetUid: String, flair: String) {
        viewModelScope.launch {
            devRepo.setUserCustomFlair(targetUid, flair)
                .onSuccess {
                    coordinator.showToast(if (flair.isBlank()) "Flair pengguna dihapus" else "Flair '$flair' dipasang!")
                }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devForceAddMember(chatId: String, targetUid: String) {
        viewModelScope.launch {
            devRepo.forceAddMemberToChat(chatId, targetUid)
                .onSuccess { coordinator.showToast("Pengguna berhasil dimasukkan paksa ke room") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devForceKickMember(chatId: String, targetUid: String) {
        viewModelScope.launch {
            devRepo.forceKickMemberFromChat(chatId, targetUid)
                .onSuccess { coordinator.showToast("Anggota dikeluarkan paksa dari room") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devSendWarning(targetUid: String, message: String) {
        viewModelScope.launch {
            devRepo.sendUserWarning(targetUid, message)
                .onSuccess { coordinator.showToast("Peringatan pop-up resmi dikirim ke pengguna!") }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun devToggleAutoJoinChat(chatId: String) {
        val current = appConfigState.value.autoJoinChatIds
        val adding = !current.contains(chatId)
        val updated = if (adding) (current + chatId).distinct().take(30) else current - chatId
        devUpdateAppConfig(
            updates = mapOf("autoJoinChatIds" to updated),
            auditDetail = if (adding) "Aktifkan Auto-Join global: $chatId" else "Nonaktifkan Auto-Join global: $chatId"
        )
    }

    fun devExportBackupJson(onResult: (String) -> Unit) {
        viewModelScope.launch {
            devRepo.buildFullBackupJson(
                appConfig = appConfigState.value,
                users = allUsersAdminState.value,
                chats = allChatsAdminState.value,
                stories = allStoriesAdminState.value,
                reports = reportsAdminState.value
            ).onSuccess { json -> onResult(json) }
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }
}
