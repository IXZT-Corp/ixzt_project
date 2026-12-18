package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.IxztChatRepository
import com.example.data.IxztDeveloperRepository
import com.example.data.IxztProfileSocialRepository
import com.example.model.AppConfig
import com.example.model.IxztOwnerPrivilege
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AuthViewModel(
    private val socialRepo: IxztProfileSocialRepository,
    private val chatRepo: IxztChatRepository,
    private val devRepo: IxztDeveloperRepository,
    private val currentUserId: String
) : ViewModel() {

    val isPermanentDeveloper: Boolean
        get() = IxztOwnerPrivilege.isOwnerEmail(Firebase.auth.currentUser?.email)

    private val appConfigState: StateFlow<AppConfig> =
        devRepo.observeAppConfig(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(IXZT_STOP_TIMEOUT_MS), AppConfig())

    private val _provisioningError = MutableStateFlow<String?>(null)
    val provisioningError: StateFlow<String?> = _provisioningError.asStateFlow()

    private val _registrationLockedMessage = MutableStateFlow<String?>(null)
    val registrationLockedMessage: StateFlow<String?> = _registrationLockedMessage.asStateFlow()

    init {
        bootstrapProfile(allowAutoRetry = true)
        observeAppConfigAutoJoin()
    }

    fun retryProvisioning() {
        bootstrapProfile(allowAutoRetry = false)
    }

    private fun bootstrapProfile(allowAutoRetry: Boolean) {
        val firebaseUser = Firebase.auth.currentUser ?: return
        viewModelScope.launch {
            _provisioningError.value = null
            _registrationLockedMessage.value = null
            val result = socialRepo.ensureUserProvisioned(firebaseUser, chatRepo)
            result.onFailure { err ->
                val msg = err.message.orEmpty()
                if (msg.startsWith("REGISTRATION_LOCKED:")) {
                    _registrationLockedMessage.value = msg.removePrefix("REGISTRATION_LOCKED:")
                } else {
                    _provisioningError.value = err.localizedMessage ?: "Gagal menyinkronkan profil"
                    if (allowAutoRetry) {
                        delay(1500L)
                        val retryRes = socialRepo.ensureUserProvisioned(firebaseUser, chatRepo)
                        retryRes.onSuccess { _provisioningError.value = null }
                            .onFailure { rErr ->
                                _provisioningError.value = rErr.localizedMessage ?: "Gagal menyinkronkan profil"
                            }
                    }
                }
            }
        }
    }

    private fun observeAppConfigAutoJoin() {
        viewModelScope.launch {
            appConfigState
                .map { it.officialPinnedChannelId to it.autoJoinChatIds }
                .distinctUntilChanged()
                .collect { (pinnedId, autoJoinIds) ->
                    if (currentUserId.isNotBlank() && (pinnedId.isNotBlank() || autoJoinIds.isNotEmpty())) {
                        chatRepo.ensureJoinedOfficialChannelAndAutoJoin(
                            uid = currentUserId,
                            isOwner = isPermanentDeveloper,
                            officialPinnedChannelId = pinnedId,
                            autoJoinChatIds = autoJoinIds
                        )
                    }
                }
        }
    }
}
