package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.SecureStorage
import com.example.data.IxztChatRepository
import com.example.data.IxztProfileSocialRepository
import com.example.model.AccentTheme
import com.example.model.BubbleStyle
import com.example.model.DeletedVaultItem
import com.example.model.IxztExtendedSettings
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.data.SavedAccountStore
import com.example.model.UsernameCheckResult
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SettingsViewModel(
    private val socialRepo: IxztProfileSocialRepository,
    private val chatRepo: IxztChatRepository,
    private val coordinator: IxztSessionCoordinator,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "SettingsVM"
    }

    val userPrivateState: StateFlow<UiState<UserPrivate?>> =
        socialRepo.observeUserPrivate(currentUserId).toUiStateFlow(viewModelScope, TAG)

    val antiDeleteVaultState: StateFlow<UiState<List<DeletedVaultItem>>> =
        chatRepo.observeAntiDeleteVault(currentUserId).toUiStateFlow(viewModelScope, TAG)

    private val _usernameCheckState = MutableStateFlow<UsernameCheckResult>(UsernameCheckResult.Idle)
    val usernameCheckState: StateFlow<UsernameCheckResult> = _usernameCheckState.asStateFlow()

    private var usernameCheckJob: Job? = null

    fun resetUsernameCheck() {
        usernameCheckJob?.cancel()
        _usernameCheckState.value = UsernameCheckResult.Idle
    }

    fun checkUsernameAvailability(rawUsername: String, currentUsername: String = "") {
        val clean = rawUsername.trim().lowercase().removePrefix("@")
        if (clean.isBlank() || clean == currentUsername.trim().lowercase().removePrefix("@")) {
            usernameCheckJob?.cancel()
            _usernameCheckState.value = UsernameCheckResult.Idle
            return
        }
        if (!clean.matches(Regex("^[a-z0-9._]{3,24}$"))) {
            usernameCheckJob?.cancel()
            _usernameCheckState.value = UsernameCheckResult.Invalid
            return
        }
        usernameCheckJob?.cancel()
        _usernameCheckState.value = UsernameCheckResult.Checking
        usernameCheckJob = viewModelScope.launch {
            delay(320L)
            _usernameCheckState.value = socialRepo.checkUsernameAvailability(clean)
        }
    }

    fun updateIdentityProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarEmoji: String,
        avatarPhotoBase64: String? = null,
        bannerPhotoBase64: String? = null
    ) {
        val cleanName = displayName.trim().take(60)
        val cleanUser = username.trim().lowercase().removePrefix("@")
            .replace(Regex("[^a-z0-9._]"), "")
            .take(24)
        if (cleanName.isBlank() || !cleanUser.matches(Regex("^[a-z0-9._]{3,24}$"))) {
            coordinator.showError("Nama & @username minimal 3 karakter (huruf kecil, angka, titik, underscore).")
            return
        }
        val previousUsername = (userPrivateState.value as? UiState.Success)?.data?.username.orEmpty()
        viewModelScope.launch {
            // FAIL-CLOSED: verifikasi ketersediaan terlebih dahulu.
            // Jika query gagal, checkUsernameAvailability mengembalikan Taken (bukan Available).
            val availability = if (cleanUser.equals(previousUsername.trim().lowercase(), ignoreCase = true)) {
                UsernameCheckResult.Available
            } else {
                socialRepo.checkUsernameAvailability(cleanUser)
            }
            when (availability) {
                UsernameCheckResult.Available -> {
                    // Atomic reservation: check + claim dalam satu Firestore transaction.
                    // Mencegah race condition ketika dua pengguna memilih username yang sama.
                    val payload = mutableMapOf<String, Any>(
                        "displayName" to cleanName,
                        "bio" to bio.trim().take(240),
                        "avatarEmoji" to avatarEmoji.ifBlank { "⚡" }.take(16)
                    )
                    avatarPhotoBase64?.let { payload["avatarPhotoBase64"] = it.take(98_000) }
                    bannerPhotoBase64?.let { payload["bannerPhotoBase64"] = it.take(175_000) }

                    socialRepo.reserveUsernameAtomically(
                        newUsername = cleanUser,
                        previousUsername = previousUsername,
                        otherFields = payload
                    ).onSuccess {
                        _usernameCheckState.value = UsernameCheckResult.Idle
                        coordinator.showToast("Profil @$cleanUser diperbarui")
                    }.onFailure { err ->
                        coordinator.showError(err.localizedMessage ?: "Gagal memperbarui profil")
                    }
                }
                UsernameCheckResult.Taken -> {
                    _usernameCheckState.value = UsernameCheckResult.Taken
                    coordinator.showError("@$cleanUser sudah digunakan pengguna lain.")
                }
                UsernameCheckResult.Invalid -> {
                    _usernameCheckState.value = UsernameCheckResult.Invalid
                    coordinator.showError("Format @username tidak valid (3-24 karakter: a-z, 0-9, ., _).")
                }
                UsernameCheckResult.NotLoggedIn -> {
                    _usernameCheckState.value = UsernameCheckResult.NotLoggedIn
                    coordinator.showError("Masuk akun dulu untuk mengubah username.")
                }
                is UsernameCheckResult.NetworkError -> {
                    // Tidak terjangkau karena checkUsernameAvailability sekarang fail-closed (Taken saat error),
                    // tapi dipertahankan untuk keabsahan when pada sealed interface.
                    _usernameCheckState.value = availability
                    coordinator.showError(availability.message ?: "Gagal memverifikasi ketersediaan username.")
                }
                UsernameCheckResult.Idle,
                UsernameCheckResult.Checking -> {
                    coordinator.showError("Sedang memeriksa ketersediaan username...")
                }
            }
        }
    }

    fun updateSettings(fields: Map<String, Any>) {
        viewModelScope.launch {
            socialRepo.updateUserSettings(fields)
                .onFailure { coordinator.showError(it.localizedMessage) }
        }
    }

    fun updateExtendedSettings(
        extraTopFields: Map<String, Any> = emptyMap(),
        transform: (IxztExtendedSettings) -> IxztExtendedSettings
    ) {
        val user = (userPrivateState.value as? UiState.Success)?.data
        val current = IxztExtendedSettings.fromJson(user?.settingsBlobJson)
        val updated = transform(current)
        val payload = extraTopFields.toMutableMap().apply {
            put("settingsBlobJson", updated.toJson().take(7900))
        }
        updateSettings(payload)
    }

    fun configureEncryptedPin(context: Context, rawPin: String) {
        viewModelScope.launch {
            val ok = SecureStorage.savePin(context, currentUserId, rawPin)
            if (ok) {
                updateSettings(mapOf("chatLockPin" to "CONFIGURED"))
                coordinator.showToast("PIN Keamanan terenkripsi (PBKDF2) berhasil disimpan")
            } else {
                coordinator.showError("PIN harus terdiri dari 4–8 angka.")
            }
        }
    }

    fun setAppLanguage(code: String) {
        updateSettings(mapOf("appLanguage" to code.take(12)))
        coordinator.showToast("Bahasa aplikasi diubah")
    }

    fun updateCustomLists(lists: List<String>) {
        updateSettings(mapOf("customLists" to lists.take(20)))
    }

    fun toggleBlockUser(targetUid: String) {
        val current = (userPrivateState.value as? UiState.Success)?.data?.blockedUserIds ?: emptyList()
        val updated = if (current.contains(targetUid)) current - targetUid else (current + targetUid).take(50)
        updateSettings(mapOf("blockedUserIds" to updated))
    }

    fun toggleMuteChat(chatId: String) {
        val current = (userPrivateState.value as? UiState.Success)?.data
        val ext = IxztExtendedSettings.fromJson(current?.settingsBlobJson)
        val muted = ext.mutedChatIds.contains(chatId)
        updateExtendedSettings { prev ->
            val next = if (prev.mutedChatIds.contains(chatId)) prev.mutedChatIds - chatId else (prev.mutedChatIds + chatId).distinct()
            prev.copy(mutedChatIds = next)
        }
        coordinator.showToast(if (muted) "Notifikasi channel diaktifkan" else "Notifikasi channel dibisukan")
    }

    fun toggleAutoTranslateChat(chatId: String) {
        val current = (userPrivateState.value as? UiState.Success)?.data
        val ext = IxztExtendedSettings.fromJson(current?.settingsBlobJson)
        val enabled = ext.autoTranslateChatIds.contains(chatId)
        updateExtendedSettings { prev ->
            val next = if (prev.autoTranslateChatIds.contains(chatId)) prev.autoTranslateChatIds - chatId else (prev.autoTranslateChatIds + chatId).distinct()
            prev.copy(autoTranslateChatIds = next)
        }
        coordinator.showToast(if (enabled) "Terjemahan otomatis dimatikan" else "Terjemahan otomatis pesan aktif")
    }

    fun deleteAccountData(context: Context, onDone: () -> Unit) {
        val currentUsername = (userPrivateState.value as? UiState.Success)?.data?.username.orEmpty()
        viewModelScope.launch {
            SavedAccountStore.removeAccount(context, currentUserId)
            socialRepo.deleteAccountData(context, currentUsername)
                .onSuccess {
                    // Triggers Cloud Function cascadeDeleteUserData when credential is recent
                    runCatching { Firebase.auth.currentUser?.delete()?.await() }
                    coordinator.showToast("Data akun dihapus permanen")
                    onDone()
                }
                .onFailure { coordinator.showError(it.localizedMessage ?: "Gagal menghapus akun") }
        }
    }

    fun getAccentTheme(): AccentTheme =
        AccentTheme.fromRaw((userPrivateState.value as? UiState.Success)?.data?.accentTheme)

    fun getBubbleStyle(): BubbleStyle =
        BubbleStyle.fromRaw((userPrivateState.value as? UiState.Success)?.data?.bubbleStyle)
}
