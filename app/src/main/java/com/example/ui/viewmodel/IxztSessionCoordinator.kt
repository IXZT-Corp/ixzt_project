package com.example.ui.viewmodel

import android.util.Log
import com.example.model.DynamicIslandEvent
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal const val IXZT_STOP_TIMEOUT_MS = 5000L

internal fun <T> Flow<T>.toUiStateFlow(
    scope: CoroutineScope,
    tag: String,
    initial: UiState<T> = UiState.Loading
): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            val safeDetails = com.example.core.PiiMasker.sanitize(root.message)
            Log.w(tag, "Stream error (${root.javaClass.simpleName}): $safeDetails")
            emit(UiState.Error(safeDetails.ifBlank { "Gagal memuat data" }))
        }
        .stateIn(scope, SharingStarted.WhileSubscribed(IXZT_STOP_TIMEOUT_MS), initial)

class IxztSessionCoordinator {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    private val _dynamicIsland = MutableStateFlow<DynamicIslandEvent>(DynamicIslandEvent.Idle)
    val dynamicIsland: StateFlow<DynamicIslandEvent> = _dynamicIsland.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _actionToast = MutableStateFlow<String?>(null)
    val actionToast: StateFlow<String?> = _actionToast.asStateFlow()

    private var islandResetJob: Job? = null
    private var islandBannerPinned = false

    fun selectChat(chatId: String?) {
        _selectedChatId.value = chatId
    }

    fun showToast(message: String) {
        _actionToast.value = message
    }

    fun showError(message: String?) {
        if (!message.isNullOrBlank()) {
            _actionError.value = message
        }
    }

    fun clearFeedback() {
        _actionError.value = null
        _actionToast.value = null
    }

    fun showIslandBanner(sender: String, preview: String, chatId: String = "") {
        islandResetJob?.cancel()
        islandBannerPinned = false
        _dynamicIsland.value = DynamicIslandEvent.IncomingBanner(sender, preview, chatId)
        islandResetJob = scope.launch {
            delay(4000L)
            if (!islandBannerPinned && _dynamicIsland.value is DynamicIslandEvent.IncomingBanner) {
                _dynamicIsland.value = DynamicIslandEvent.Idle
            }
        }
    }

    fun setIslandBannerPinned(pinned: Boolean) {
        islandBannerPinned = pinned
        islandResetJob?.cancel()
        if (!pinned && _dynamicIsland.value is DynamicIslandEvent.IncomingBanner) {
            islandResetJob = scope.launch {
                delay(2500L)
                if (!islandBannerPinned && _dynamicIsland.value is DynamicIslandEvent.IncomingBanner) {
                    _dynamicIsland.value = DynamicIslandEvent.Idle
                }
            }
        }
    }

    fun setIslandEvent(event: DynamicIslandEvent) {
        if (event !is DynamicIslandEvent.IncomingBanner) {
            islandResetJob?.cancel()
        }
        _dynamicIsland.value = event
    }

    fun showCloudSyncTransient(message: String) {
        islandResetJob?.cancel()
        _dynamicIsland.value = DynamicIslandEvent.CloudSync(message)
        islandResetJob = scope.launch {
            delay(1800L)
            if (_dynamicIsland.value is DynamicIslandEvent.CloudSync) {
                _dynamicIsland.value = DynamicIslandEvent.Idle
            }
        }
    }

    fun dispose() {
        scope.cancel()
    }
}
