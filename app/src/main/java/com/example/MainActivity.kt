package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.FcmTokenSync
import com.example.core.SecureStorage
import com.example.core.configureAppCheck
import com.example.core.ensureNotificationChannel
import com.example.core.rememberCachedBase64Bitmap
import com.example.data.IxztAiService
import com.example.data.IxztChatRepository
import com.example.data.IxztDeveloperRepository
import com.example.data.IxztProfileSocialRepository
import com.example.data.SavedAccountStore
import com.example.data.attemptAutoSignIn
import com.example.data.signOutUser
import com.example.model.AccentTheme
import com.example.model.ChatRoom
import com.example.model.IxztExtendedSettings
import com.example.model.MessageType
import com.example.model.PublicProfile
import com.example.model.SavedAccountEntry
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.ui.components.AccountRestrictedFullScreen
import com.example.ui.components.ChatLockPinDialog
import com.example.ui.components.DeveloperWarningModal
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.FaceTimeCallOverlay
import com.example.ui.components.GlobalAnnouncementModal
import com.example.ui.components.IosBottomTabBar
import com.example.ui.components.IosNavigationRail
import com.example.ui.components.IosPermissionManagerModal
import com.example.ui.components.IxztAvatarView
import com.example.ui.components.IxztSplashOverlay
import com.example.ui.components.IxztTab
import com.example.ui.components.IxztVerifiedAndRoleBadges
import com.example.ui.components.RemoteAppUpdateDialog
import com.example.ui.components.iosGlassSurface
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsListScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UpdatesScreen
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IxztTheme
import com.example.ui.theme.LocalIxztPalette
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.CallViewModel
import com.example.ui.viewmodel.ChatListViewModel
import com.example.ui.viewmodel.ChatRoomViewModel
import com.example.ui.viewmodel.DeveloperViewModel
import com.example.ui.viewmodel.IxztSessionCoordinator
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.UpdatesViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : FragmentActivity() {
    private val pendingDeepLinkFlow = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: App Check MUST run before setContent, ViewModels, or Firebase ops
        configureAppCheck(this, intent)
        pendingDeepLinkFlow.value = intent?.dataString
        enableEdgeToEdge()
        setContent {
            val deepLink by pendingDeepLinkFlow.collectAsStateWithLifecycle()
            AppContent(
                pendingDeepLink = deepLink,
                onConsumeDeepLink = { pendingDeepLinkFlow.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
        intent.dataString?.let { pendingDeepLinkFlow.value = it }
    }
}

@Composable
fun AppContent(
    pendingDeepLink: String? = null,
    onConsumeDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    // FCM: create the notification channel once per launch and (re)sync this device's
    // push token on login/logout/account switch; before login it stays local only.
    LaunchedEffect(currentUser?.uid) {
        ensureNotificationChannel(context)
        FcmTokenSync.sync()
    }

    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(700L)
        showSplash = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val user = currentUser
        if (user == null) {
            IxztTheme(darkTheme = true, accentTheme = AccentTheme.IOS_BLUE) {
                AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
            }
        } else {
            key(user.uid) {
                val coordinator = remember(user.uid) { IxztSessionCoordinator() }
                DisposableEffect(user.uid) {
                    onDispose { coordinator.dispose() }
                }

                val appContext = context.applicationContext
                val db = remember(user.uid) {
                    val dbId = appContext.getString(R.string.firestore_database_id)
                    FirebaseFirestore.getInstance(dbId)
                }
                val chatRepo = remember(user.uid, db) { IxztChatRepository(db) }
                val socialRepo = remember(user.uid, db) { IxztProfileSocialRepository(db) }
                val devRepo = remember(user.uid, db) { IxztDeveloperRepository(db) }
                val aiService = remember(user.uid) { IxztAiService() }

                val authVm: AuthViewModel = viewModel(
                    key = "${user.uid}_auth",
                    factory = viewModelFactory {
                        initializer { AuthViewModel(socialRepo, chatRepo, devRepo, user.uid) }
                    }
                )
                val chatListVm: ChatListViewModel = viewModel(
                    key = "${user.uid}_list",
                    factory = viewModelFactory {
                        initializer { ChatListViewModel(chatRepo, socialRepo, devRepo, coordinator, user.uid) }
                    }
                )
                val chatRoomVm: ChatRoomViewModel = viewModel(
                    key = "${user.uid}_room",
                    factory = viewModelFactory {
                        initializer { ChatRoomViewModel(chatRepo, socialRepo, devRepo, aiService, coordinator, user.uid) }
                    }
                )
                val updatesVm: UpdatesViewModel = viewModel(
                    key = "${user.uid}_updates",
                    factory = viewModelFactory {
                        initializer { UpdatesViewModel(socialRepo, chatRepo, devRepo, coordinator, user.uid) }
                    }
                )
                val callVm: CallViewModel = viewModel(
                    key = "${user.uid}_calls",
                    factory = viewModelFactory {
                        initializer { CallViewModel(socialRepo, chatRepo, devRepo, coordinator, user.uid) }
                    }
                )
                val settingsVm: SettingsViewModel = viewModel(
                    key = "${user.uid}_settings",
                    factory = viewModelFactory {
                        initializer { SettingsViewModel(socialRepo, chatRepo, coordinator, user.uid) }
                    }
                )
                val devVm: DeveloperViewModel = viewModel(
                    key = "${user.uid}_dev",
                    factory = viewModelFactory {
                        initializer { DeveloperViewModel(devRepo, chatRepo, coordinator, user.uid) }
                    }
                )

                IxztMainShell(
                    currentUserId = user.uid,
                    coordinator = coordinator,
                    authVm = authVm,
                    chatListVm = chatListVm,
                    chatRoomVm = chatRoomVm,
                    updatesVm = updatesVm,
                    callVm = callVm,
                    settingsVm = settingsVm,
                    devVm = devVm,
                    pendingDeepLink = pendingDeepLink,
                    onConsumeDeepLink = onConsumeDeepLink
                )
            }
        }
        IxztSplashOverlay(visible = showSplash)
    }
}

@Composable
private fun IxztMainShell(
    currentUserId: String,
    coordinator: IxztSessionCoordinator,
    authVm: AuthViewModel,
    chatListVm: ChatListViewModel,
    chatRoomVm: ChatRoomViewModel,
    updatesVm: UpdatesViewModel,
    callVm: CallViewModel,
    settingsVm: SettingsViewModel,
    devVm: DeveloperViewModel,
    pendingDeepLink: String?,
    onConsumeDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val userPrivateState by settingsVm.userPrivateState.collectAsStateWithLifecycle()
    val userPrivate = (userPrivateState as? UiState.Success)?.data
    val darkMode = userPrivate?.darkModeEnabled ?: true
    val accentTheme = AccentTheme.fromRaw(userPrivate?.accentTheme)
    val isPermanentDeveloper = authVm.isPermanentDeveloper
    val isDevPrivileged = isPermanentDeveloper || (userPrivate?.developer == true)

    val chatsState by chatListVm.chatsState.collectAsStateWithLifecycle()
    val publicChannelsState by chatListVm.publicChannelsState.collectAsStateWithLifecycle()
    val directoryState by chatListVm.publicDirectoryState.collectAsStateWithLifecycle()
    val contactRequestsState by chatListVm.contactRequestsState.collectAsStateWithLifecycle()
    val lockedUnlocked by chatListVm.lockedUnlocked.collectAsStateWithLifecycle()
    val pendingContactPrompt by chatListVm.pendingContactPrompt.collectAsStateWithLifecycle()

    val storiesState by updatesVm.storiesState.collectAsStateWithLifecycle()

    val scheduledState by chatRoomVm.scheduledState.collectAsStateWithLifecycle()
    val messagesState by chatRoomVm.messagesState.collectAsStateWithLifecycle()
    val aiStreamingReply by chatRoomVm.aiStreamingReply.collectAsStateWithLifecycle()
    val translatedMessages by chatRoomVm.translatedMessages.collectAsStateWithLifecycle()
    val playingMessageId by chatRoomVm.playingMessageId.collectAsStateWithLifecycle()
    val playbackSpeed by chatRoomVm.playbackSpeed.collectAsStateWithLifecycle()
    val isRecordingVn by chatRoomVm.isRecordingVn.collectAsStateWithLifecycle()
    val isRecordingPaused by chatRoomVm.isRecordingPaused.collectAsStateWithLifecycle()
    val isRecordingLocked by chatRoomVm.isRecordingLocked.collectAsStateWithLifecycle()
    val recordingSeconds by chatRoomVm.recordingSeconds.collectAsStateWithLifecycle()
    val recordingWaveform by chatRoomVm.recordingWaveform.collectAsStateWithLifecycle()

    val activeCallsState by callVm.activeCallsState.collectAsStateWithLifecycle()
    val callHistoryState by callVm.callHistoryState.collectAsStateWithLifecycle()
    val pipCallMinimized by callVm.pipCallMinimized.collectAsStateWithLifecycle()

    val vaultState by settingsVm.antiDeleteVaultState.collectAsStateWithLifecycle()
    val usernameCheckState by settingsVm.usernameCheckState.collectAsStateWithLifecycle()

    val appConfig by devVm.appConfigState.collectAsStateWithLifecycle()
    val announcements by devVm.announcementsState.collectAsStateWithLifecycle()
    val allUsersAdmin by devVm.allUsersAdminState.collectAsStateWithLifecycle()
    val allChatsAdmin by devVm.allChatsAdminState.collectAsStateWithLifecycle()
    val allStoriesAdmin by devVm.allStoriesAdminState.collectAsStateWithLifecycle()
    val reportsAdmin by devVm.reportsAdminState.collectAsStateWithLifecycle()
    val auditLogsAdmin by devVm.auditLogsAdminState.collectAsStateWithLifecycle()

    val selectedChatId by coordinator.selectedChatId.collectAsStateWithLifecycle()
    val dynamicIsland by coordinator.dynamicIsland.collectAsStateWithLifecycle()
    val actionError by coordinator.actionError.collectAsStateWithLifecycle()
    val actionToast by coordinator.actionToast.collectAsStateWithLifecycle()
    val provisioningError by authVm.provisioningError.collectAsStateWithLifecycle()
    val registrationLockedMessage by authVm.registrationLockedMessage.collectAsStateWithLifecycle()

    val allChats = (chatsState as? UiState.Success)?.data ?: emptyList()
    val directoryList = (directoryState as? UiState.Success)?.data ?: emptyList()
    val allStories = (storiesState as? UiState.Success)?.data ?: emptyList()
    val allCalls = (callHistoryState as? UiState.Success)?.data ?: emptyList()
    val activeChat = allChats.firstOrNull { it.id == selectedChatId }
    val activeCall = (activeCallsState as? UiState.Success)?.data?.firstOrNull()

    val ext = remember(userPrivate?.settingsBlobJson) {
        IxztExtendedSettings.fromJson(userPrivate?.settingsBlobJson)
    }
    var appLockUnlocked by remember(currentUserId) { mutableStateOf(false) }
    var showAppLockPinDialog by remember { mutableStateOf(false) }
    var isViewingViewOnce by remember { mutableStateOf(false) }
    var sensitiveSurfaceDepth by remember { mutableIntStateOf(0) }
    val onSensitiveSurfaceChange: (Boolean) -> Unit = remember {
        { visible ->
            sensitiveSurfaceDepth = (sensitiveSurfaceDepth + if (visible) 1 else -1).coerceAtLeast(0)
        }
    }

    val blockScreenshot = (!isPermanentDeveloper && appConfig.globalScreenshotBlocked) ||
        activeChat?.locked == true ||
        (ext.appLockEnabled && !appLockUnlocked) ||
        lockedUnlocked ||
        showAppLockPinDialog ||
        isViewingViewOnce ||
        sensitiveSurfaceDepth > 0

    DisposableEffect(context, blockScreenshot) {
        val window = (context as? Activity)?.window
        if (blockScreenshot) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    val sessionStartedAtMs = remember(currentUserId) { System.currentTimeMillis() }
    LaunchedEffect(userPrivate?.forceLogoutAtEpochMs, isPermanentDeveloper) {
        val forcedAt = userPrivate?.forceLogoutAtEpochMs ?: 0L
        if (forcedAt > sessionStartedAtMs && !isPermanentDeveloper) {
            signOutUser(credentialManager, scope) {}
        }
    }

    var lastIslandNonce by remember(currentUserId) { mutableLongStateOf(0L) }
    LaunchedEffect(appConfig.globalIslandNonce) {
        val nonce = appConfig.globalIslandNonce
        if (nonce > 0L && nonce != lastIslandNonce) {
            val shouldAnnounce = lastIslandNonce != 0L || (System.currentTimeMillis() - nonce < 120_000L)
            lastIslandNonce = nonce
            if (shouldAnnounce && appConfig.globalIslandBody.isNotBlank()) {
                coordinator.showIslandBanner(
                    sender = appConfig.globalIslandTitle.ifBlank { "iXZT Official" },
                    preview = appConfig.globalIslandBody
                )
            }
        }
    }

    var dismissedAnnouncementIds by remember(currentUserId) {
        mutableStateOf(SecureStorage.getDismissedAnnouncementIds(context))
    }
    var seenWarnNonce by remember(currentUserId) {
        mutableLongStateOf(SecureStorage.getSeenWarningNonce(context))
    }
    var updateDismissed by remember(currentUserId, appConfig.minAppVersionCode) { mutableStateOf(false) }

    LaunchedEffect(pendingDeepLink, currentUserId) {
        if (!pendingDeepLink.isNullOrBlank()) {
            chatListVm.resolveDeepLink(pendingDeepLink)
            onConsumeDeepLink()
        }
    }

    var selectedTab by remember { mutableStateOf(IxztTab.CHATS) }
    var initialStoryIndex by remember { mutableStateOf<Int?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(userPrivate) {
        if (userPrivate != null) {
            SavedAccountStore.saveAccount(
                context,
                SavedAccountEntry(
                    uid = userPrivate.userId,
                    email = userPrivate.email,
                    displayName = userPrivate.displayName,
                    username = userPrivate.username,
                    xztId = userPrivate.xztId,
                    avatarEmoji = userPrivate.avatarEmoji
                )
            )
        }
    }

    LaunchedEffect(actionError, actionToast) {
        val msg = actionError ?: actionToast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            coordinator.clearFeedback()
        }
    }

    val unreadUpdatesCount = allStories.count { !it.viewerUids.contains(currentUserId) }
    val missedCallsCount = allCalls.count { it.status == "DECLINED" }
    val unreadChatsCount = allChats.count {
        it.lastMessageSenderId.isNotBlank() &&
            it.lastMessageSenderId != currentUserId &&
            it.id != selectedChatId
    }
    var showOnboardingPermissions by remember(currentUserId) { mutableStateOf(false) }
    var lastNotifiedChatSignature by remember(currentUserId) { mutableStateOf<Map<String, String>>(emptyMap()) }

    LaunchedEffect(userPrivate?.userId, ext.permissionsPrompted) {
        if (userPrivate != null && !ext.permissionsPrompted) {
            showOnboardingPermissions = true
        }
    }

    LaunchedEffect(allChats, selectedChatId) {
        val currentMap = allChats.associate { it.id to "${it.lastMessageSenderId}|${it.lastMessageText}" }
        if (lastNotifiedChatSignature.isNotEmpty()) {
            allChats.firstOrNull { room ->
                val prevSig = lastNotifiedChatSignature[room.id]
                val curSig = currentMap[room.id]
                room.id != selectedChatId &&
                    room.lastMessageSenderId.isNotBlank() &&
                    room.lastMessageSenderId != currentUserId &&
                    curSig != prevSig
            }?.let { incomingRoom ->
                coordinator.showIslandBanner(
                    sender = incomingRoom.title,
                    preview = incomingRoom.lastMessageText.ifBlank { "Pesan baru masuk" },
                    chatId = incomingRoom.id
                )
            }
        }
        lastNotifiedChatSignature = currentMap
    }

    val effectiveAccentTheme = if (!isPermanentDeveloper && appConfig.forcedAccentTheme != "NONE") {
        AccentTheme.fromRaw(appConfig.forcedAccentTheme)
    } else {
        accentTheme
    }

    IxztTheme(
        darkTheme = darkMode,
        accentTheme = effectiveAccentTheme,
        languageCode = userPrivate?.appLanguage ?: "id"
    ) {
        val palette = LocalIxztPalette.current
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
        ) {
            val useRail = maxWidth >= 600.dp
            val useTwoPane = maxWidth >= 840.dp

            Scaffold(
                // Horizontal display-cutout only (landscape punch-hole/camera): portrait top
                // cutouts are already handled by each component's statusBarsPadding, and a full
                // safeDrawing root would double every existing navigationBarsPadding().
                // shortcut: thresholds below stay hand-rolled (600/840dp = Material medium/
                // expanded) — add material3-window-size-class only if more size classes are needed.
                modifier = Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
                containerColor = palette.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && activeChat == null) {
                        IosBottomTabBar(
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it },
                            unreadChatsCount = unreadChatsCount,
                            missedCallsCount = missedCallsCount,
                            unreadUpdatesCount = unreadUpdatesCount,
                            ghostMode = userPrivate?.ghostMode == true
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.background)
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail && (activeChat == null || useTwoPane)) {
                            IosNavigationRail(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it },
                                unreadChatsCount = unreadChatsCount,
                                missedCallsCount = missedCallsCount,
                                unreadUpdatesCount = unreadUpdatesCount,
                                ghostMode = userPrivate?.ghostMode == true
                            )
                        }

                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            var callSpeakerOn by remember(activeCall?.id) {
                                mutableStateOf(activeCall?.callType == "VIDEO")
                            }
                            val audioManager = remember {
                                context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                            }
                            DisposableEffect(activeCall?.id, callSpeakerOn) {
                                if (activeCall != null) {
                                    runCatching {
                                        @Suppress("DEPRECATION")
                                        audioManager?.isSpeakerphoneOn = callSpeakerOn
                                    }
                                }
                                onDispose {
                                    if (activeCall == null) {
                                        runCatching {
                                            @Suppress("DEPRECATION")
                                            audioManager?.isSpeakerphoneOn = false
                                        }
                                    }
                                }
                            }

                            DynamicIslandPill(
                                event = dynamicIsland,
                                activeCall = activeCall,
                                ghostMode = userPrivate?.ghostMode == true,
                                speakerOn = callSpeakerOn,
                                onToggleSpeaker = { callSpeakerOn = !callSpeakerOn },
                                onEndCall = {
                                    activeCall?.let { callVm.updateCallState(it.id, status = "ENDED") }
                                },
                                onTapCall = { callVm.setPipMinimized(false) },
                                onTapCycleSpeed = { chatRoomVm.cyclePlaybackSpeed() },
                                onTapBannerChat = { chatId ->
                                    selectedTab = IxztTab.CHATS
                                    chatListVm.selectChat(chatId)
                                },
                                onQuickReply = { chatId, replyTxt ->
                                    chatRoomVm.quickReplyFromDynamicIsland(chatId, replyTxt)
                                },
                                onToggleVnPlayPause = { chatRoomVm.toggleVnPlayPause() },
                                onPinBanner = { coordinator.setIslandBannerPinned(it) }
                            )

                            @Composable
                            fun RenderChatRoom(room: ChatRoom) {
                                ChatRoomScreen(
                                    chat = room,
                                    allChats = allChats,
                                    directory = directoryList,
                                    currentUserId = currentUserId,
                                    userPrivate = userPrivate,
                                    appConfig = appConfig,
                                    isPermanentDeveloper = isPermanentDeveloper,
                                    messagesState = messagesState,
                                    scheduledMessages = (scheduledState as? UiState.Success)?.data ?: emptyList(),
                                    aiStreamingReply = aiStreamingReply,
                                    translatedMessages = translatedMessages,
                                    playingMessageId = playingMessageId,
                                    playbackSpeed = playbackSpeed,
                                    isRecordingVn = isRecordingVn,
                                    isRecordingPaused = isRecordingPaused,
                                    isRecordingLocked = isRecordingLocked,
                                    recordingSeconds = recordingSeconds,
                                    recordingWaveform = recordingWaveform,
                                    onBack = { chatListVm.selectChat(null) },
                                    onMessagesObserved = { chatRoomVm.onMessagesSnapshotObserved(room, it, userPrivate) },
                                    onTypingChange = { chatRoomVm.updateTypingState(room.id, it) },
                                    onSendText = { txt, reply -> chatRoomVm.sendTextOrAiMessage(room, txt, reply) },
                                    onEditMessage = { msgId, newTxt -> chatRoomVm.editMessage(room.id, msgId, newTxt) },
                                    onUnsendMessage = { msg -> chatRoomVm.unsendMessage(room, msg) },
                                    onToggleReaction = { msg, emoji -> chatRoomVm.toggleReaction(room.id, msg, emoji) },
                                    onTogglePinMessage = { msg -> chatRoomVm.togglePinMessage(room, msg) },
                                    onTranslateAi = { msg -> chatRoomVm.translateMessageWithAi(msg) },
                                    onForwardMessage = { targetRoom, msg ->
                                        if (msg.text.isNotBlank()) {
                                            chatRoomVm.sendTextOrAiMessage(targetRoom, "↪ Diteruskan: ${msg.text}", null)
                                        } else if (MessageType.fromRaw(msg.messageType) == MessageType.STICKER) {
                                            chatRoomVm.sendSticker(targetRoom, msg.text, msg.mediaTitle)
                                        }
                                        coordinator.showIslandBanner("Diteruskan", "Ke ${targetRoom.title}", targetRoom.id)
                                    },
                                    onSendSticker = { emoji, label -> chatRoomVm.sendSticker(room, emoji, label) },
                                    onSendPhoto = { uri, hd, viewOnce, caption ->
                                        chatRoomVm.sendPhotoMedia(context, room, uri, hd, viewOnce, caption)
                                    },
                                    onSendVideo = { uri, viewOnce, hd, caption ->
                                        chatRoomVm.sendVideoMedia(context, room, uri, viewOnce, hd, caption)
                                    },
                                    onSendDocument = { uri -> chatRoomVm.sendDocumentFile(context, room, uri) },
                                    onSendLocation = { lat, lng, label, liveMinutes ->
                                        chatRoomVm.sendLiveLocation(context, room, label, liveMinutes, lat, lng)
                                    },
                                    onSendPoll = { q, opts -> chatRoomVm.sendPoll(room, q, opts) },
                                    onVotePoll = { msg, idx -> chatRoomVm.votePoll(room.id, msg, idx) },
                                    onMarkChannelPostViewed = { msgId -> chatRoomVm.markChannelPostViewed(room.id, msgId) },
                                    onUpdateRoomManagement = { t, d, adminOnly, mods ->
                                        chatRoomVm.updateRoomManagement(room.id, t, d, adminOnly, mods)
                                    },
                                    onUpdateChannelDetails = { title, desc, handle, isPublic, adminOnly, verified, emoji, admins, mods, members, badgeType ->
                                        chatRoomVm.updateRoomManagement(
                                            chatId = room.id,
                                            title = title,
                                            description = desc,
                                            onlyAdminsCanPost = adminOnly,
                                            moderatorUids = mods,
                                            memberUids = members,
                                            adminUids = admins,
                                            channelHandle = handle,
                                            publicChannel = isPublic,
                                            verified = verified,
                                            verifiedBadgeType = badgeType,
                                            avatarEmoji = emoji
                                        )
                                    },
                                    onTransferOwnership = { newOwnerUid -> chatRoomVm.transferChannelOwnership(room, newOwnerUid) },
                                    onDeleteChannel = { chatRoomVm.deleteChannel(room.id) },
                                    onToggleMuteChat = { settingsVm.toggleMuteChat(room.id) },
                                    onToggleAutoTranslate = { settingsVm.toggleAutoTranslateChat(room.id) },
                                    onLeaveChannel = { chatRoomVm.leaveChannel(room.id) },
                                    onStartVoiceRecording = { chatRoomVm.startVoiceRecording(context, room.id) },
                                    onTogglePauseVn = { chatRoomVm.toggleVoiceRecordingPause() },
                                    onLockVn = { chatRoomVm.lockVoiceRecording() },
                                    onCancelVn = { chatRoomVm.cancelVoiceRecording(room.id) },
                                    onSendVn = { chatRoomVm.stopAndSendVoiceNote(room) },
                                    onPlayVn = { msg -> chatRoomVm.toggleVoiceNotePlayback(context, msg) },
                                    onCyclePlaybackSpeed = { chatRoomVm.cyclePlaybackSpeed() },
                                    onOpenViewOnce = { msg -> chatRoomVm.markViewOnceOpened(room.id, msg.id) },
                                    onScheduleMessage = { txt, mins -> chatRoomVm.scheduleMessage(room.id, txt, mins) },
                                    onCancelScheduled = { chatRoomVm.cancelScheduledMessage(it) },
                                    onUpdateDisappearTimer = { chatRoomVm.updateDisappearTimer(room.id, it) },
                                    onToggleChatLock = { chatRoomVm.toggleChatLock(room) },
                                    onUpdateWatchParty = { url, title, playing, pos ->
                                        chatRoomVm.updateWatchParty(room.id, url, title, playing, pos)
                                    },
                                    onUpdateMiniGame = { type, state, turn, score ->
                                        chatRoomVm.updateMiniGame(room.id, type, state, turn, score)
                                    },
                                    onStartCall = { type -> callVm.startCall(room, type) },
                                    onReportChannel = { reason ->
                                        chatListVm.submitReport("CHANNEL", room.id, room.title, reason)
                                    },
                                    onViewingViewOnceChange = { viewing -> isViewingViewOnce = viewing },
                                    onToastMessage = { coordinator.showIslandBanner("Info", it) }
                                )
                            }

                            @Composable
                            fun RenderChatsList() {
                                ChatsListScreen(
                                    currentUserId = currentUserId,
                                    userPrivate = userPrivate,
                                    chatsState = chatsState,
                                    publicChannelsState = publicChannelsState,
                                    directoryState = directoryState,
                                    contactRequestsState = contactRequestsState,
                                    storiesState = storiesState,
                                    appConfig = appConfig,
                                    isPermanentDeveloper = isPermanentDeveloper,
                                    provisioningError = provisioningError,
                                    onRetryProvisioning = { authVm.retryProvisioning() },
                                    lockedUnlocked = lockedUnlocked,
                                    onUnlockLockedFolder = { chatListVm.unlockLockedFolder(it) },
                                    onPinConfigured = {
                                        settingsVm.updateSettings(mapOf("chatLockPin" to "CONFIGURED"))
                                    },
                                    onSelectChat = { chatListVm.selectChat(it.id) },
                                    onStartChatWithPeer = { chatListVm.createChatWithPeer(it) },
                                    onToggleContact = { chatListVm.toggleContact(it) },
                                    onSendContactRequest = { chatListVm.sendContactRequest(it) },
                                    onRespondContactRequest = { req, ok -> chatListVm.respondContactRequest(req, ok) },
                                    onCreateGroupOrChannel = { title, isChan, members, desc, handle, isPublic, adminOnly, verified, emoji ->
                                        chatListVm.createGroupOrChannel(title, isChan, members, desc, handle, isPublic, adminOnly, verified, emoji)
                                    },
                                    onJoinChannel = { chatListVm.joinChannel(it) },
                                    onTogglePinChat = { chatListVm.togglePinChat(it) },
                                    onOpenStoriesTab = { selectedTab = IxztTab.UPDATES },
                                    onOpenStoryViewer = { story ->
                                        val idx = allStories.indexOfFirst { it.id == story.id }
                                        initialStoryIndex = if (idx >= 0) idx else 0
                                        selectedTab = IxztTab.UPDATES
                                    },
                                    onOpenProfileLink = { rawUrl -> chatListVm.resolveDeepLink(rawUrl) },
                                    onSensitiveSurfaceChange = onSensitiveSurfaceChange
                                )
                            }

                            @Composable
                            fun RenderActiveTab(tab: IxztTab) {
                                when (tab) {
                                    IxztTab.CHATS -> RenderChatsList()
                                    IxztTab.CALLS -> CallsScreen(
                                        currentUserId = currentUserId,
                                        callHistoryState = callHistoryState,
                                        chats = allChats,
                                        directory = directoryList,
                                        voiceCallEnabled = appConfig.voiceCallEnabled || isDevPrivileged,
                                        videoCallEnabled = appConfig.videoCallEnabled || isDevPrivileged,
                                        onStartCallWithRoom = { room, type -> callVm.startCall(room, type) },
                                        onStartCallWithPeer = { peer, type -> callVm.startCallWithPeer(peer, type) }
                                    )
                                    IxztTab.UPDATES -> UpdatesScreen(
                                        currentUserId = currentUserId,
                                        userPrivate = userPrivate,
                                        storiesState = storiesState,
                                        chatsState = chatsState,
                                        publicChannelsState = publicChannelsState,
                                        directory = directoryList,
                                        appConfig = appConfig,
                                        isPermanentDeveloper = isPermanentDeveloper,
                                        initialStoryIndex = initialStoryIndex,
                                        onSetInitialStoryIndex = { initialStoryIndex = it },
                                        onMarkStoryViewed = { updatesVm.markStoryViewed(it) },
                                        onCreateStory = { cap, mTitle, mArt, preset, b64, fontStyle ->
                                            updatesVm.createStory(cap, mTitle, mArt, preset, b64, fontStyle)
                                        },
                                        onBoostStory = { updatesVm.boostStory(it) },
                                        onDeleteStory = { updatesVm.deleteStory(it) },
                                        onReplyStory = { story, txt -> updatesVm.replyToStory(story, txt) },
                                        onOpenChannel = {
                                            selectedTab = IxztTab.CHATS
                                            chatListVm.selectChat(it.id)
                                        },
                                        onJoinChannel = { chatListVm.joinChannel(it) },
                                        onCreateChannel = { title, handle, desc, isPub, verified, emoji ->
                                            chatListVm.createGroupOrChannel(title, true, emptyList(), desc, handle, isPub, true, verified, emoji)
                                        }
                                    )
                                    IxztTab.SETTINGS -> SettingsScreen(
                                        userPrivate = userPrivate,
                                        vaultState = vaultState,
                                        chats = allChats,
                                        usernameCheckResult = usernameCheckState,
                                        isPermanentDeveloper = isPermanentDeveloper,
                                        appConfig = appConfig,
                                        allUsersAdmin = allUsersAdmin,
                                        allChatsAdmin = allChatsAdmin,
                                        allStoriesAdmin = allStoriesAdmin,
                                        reportsAdmin = reportsAdmin,
                                        auditLogsAdmin = auditLogsAdmin,
                                        announcements = announcements,
                                        onCheckUsername = { settingsVm.checkUsernameAvailability(it, userPrivate?.username.orEmpty()) },
                                        onResetUsernameCheck = { settingsVm.resetUsernameCheck() },
                                        onPinConfigured = {
                                            settingsVm.updateSettings(mapOf("chatLockPin" to "CONFIGURED"))
                                        },
                                        onSaveProfile = { dName, uName, bio, avatar, avatarPhoto, bannerPhoto ->
                                            settingsVm.updateIdentityProfile(dName, uName, bio, avatar, avatarPhoto, bannerPhoto)
                                        },
                                        onUpdateSettings = { settingsVm.updateSettings(it) },
                                        onUpdateExtendedSettings = { extra, fn -> settingsVm.updateExtendedSettings(extra, fn) },
                                        onSelectLanguage = { settingsVm.setAppLanguage(it) },
                                        onUpdateCustomLists = { settingsVm.updateCustomLists(it) },
                                        onUnblockUser = { settingsVm.toggleBlockUser(it) },
                                        onAccountSwitched = {
                                            chatListVm.selectChat(null)
                                            selectedTab = IxztTab.CHATS
                                        },
                                        onDeleteAccount = { onDone -> settingsVm.deleteAccountData(context, onDone) },
                                        onSubmitFeedback = { reason ->
                                            chatListVm.submitReport("FEEDBACK", "app", "iXZT App", reason)
                                        },
                                        onDevToggleModeActive = { devVm.devToggleModeActive(it) },
                                        onDevVerifyUser = { uid, v, b -> devVm.devVerifyUser(uid, v, b) },
                                        onDevMassVerify = { uids, b -> devVm.devMassVerify(uids, b) },
                                        onDevVerifyChat = { cid, v, b -> devVm.devVerifyChat(cid, v, b) },
                                        onDevBanUser = { uid, b, r -> devVm.devBanUser(uid, b, r) },
                                        onDevSuspendUser = { uid, hrs -> devVm.devSuspendUser(uid, hrs) },
                                        onDevToggleShadowBan = { uid, sb -> devVm.devToggleShadowBan(uid, sb) },
                                        onDevForceLogoutUser = { uid -> devVm.devForceLogoutUser(uid) },
                                        onDevDeleteChat = { cid -> devVm.devDeleteChat(cid) },
                                        onDevDeleteStory = { sid -> devVm.devDeleteStory(sid) },
                                        onDevPublishAnnouncement = { t, b, l, d, img -> devVm.devPublishAnnouncement(t, b, l, d, img) },
                                        onDevDeleteAnnouncement = { id -> devVm.devDeleteAnnouncement(id) },
                                        onDevSendIslandBroadcast = { t, b -> devVm.devSendIslandBroadcast(t, b) },
                                        onDevSendOfficialMessage = { r, txt -> devVm.devSendOfficialMessage(r, txt) },
                                        onDevForcePinChannel = { cid, pin -> devVm.devForcePinChannel(cid, pin) },
                                        onDevUpdateAppConfig = { map, detail -> devVm.devUpdateAppConfig(map, detail) },
                                        onDevGrantVip = { uid, granted -> devVm.devGrantVip(uid, granted) },
                                        onDevBoostChannel = { cid, score -> devVm.devBoostChannel(cid, score) },
                                        onDevForceRenameUser = { uid, u, d -> devVm.devForceRenameUser(uid, u, d) },
                                        onDevPurgeExpiredMedia = { devVm.devPurgeExpiredMedia() },
                                        onDevResolveReport = { rid, st -> devVm.devResolveReport(rid, st) },
                                        onDevExportBackupJson = { cb -> devVm.devExportBackupJson(cb) },
                                        onDevSetCustomFlair = { uid, flair -> devVm.devSetCustomFlair(uid, flair) },
                                        onDevForceAddMember = { cid, uid -> devVm.devForceAddMember(cid, uid) },
                                        onDevForceKickMember = { cid, uid -> devVm.devForceKickMember(cid, uid) },
                                        onDevSendWarning = { uid, msg -> devVm.devSendWarning(uid, msg) },
                                        onDevToggleAutoJoinChat = { cid -> devVm.devToggleAutoJoinChat(cid) },
                                        onToast = { coordinator.showToast(it) },
                                        onSensitiveSurfaceChange = onSensitiveSurfaceChange
                                    )
                                }
                            }

                            if (useTwoPane && selectedTab == IxztTab.CHATS) {
                                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    Box(modifier = Modifier.width(370.dp).fillMaxHeight().navigationBarsPadding()) {
                                        RenderChatsList()
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .background(palette.glassBorder)
                                    )
                                    Box(
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (activeChat != null) {
                                            RenderChatRoom(activeChat)
                                        } else {
                                            Column(
                                                modifier = Modifier
                                                    .widthIn(max = 380.dp)
                                                    .padding(24.dp)
                                                    .iosGlassSurface(24)
                                                    .padding(28.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(56.dp)
                                                        .clip(CircleShape)
                                                        .background(palette.accent.copy(alpha = 0.16f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                                        contentDescription = null,
                                                        tint = palette.accent,
                                                        modifier = Modifier.size(28.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "iXZT Desktop & Tablet",
                                                    color = palette.textPrimary,
                                                    fontSize = 17.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Pilih obrolan atau saluran di sebelah kiri untuk memulai",
                                                    color = palette.textSecondary,
                                                    fontSize = 13.sp,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                AnimatedContent(
                                    targetState = activeChat?.id,
                                    transitionSpec = {
                                        if (targetState != null) {
                                            (slideInHorizontally(tween(200)) { it } + fadeIn(tween(140))) togetherWith
                                                (slideOutHorizontally(tween(200)) { -it / 3 } + fadeOut(tween(140)))
                                        } else {
                                            (slideInHorizontally(tween(200)) { -it / 3 } + fadeIn(tween(140))) togetherWith
                                                (slideOutHorizontally(tween(200)) { it } + fadeOut(tween(140)))
                                        }
                                    },
                                    label = "ios_nav_controller",
                                    modifier = Modifier.weight(1f)
                                ) { roomId ->
                                    val room = allChats.firstOrNull { it.id == roomId }
                                    if (room != null) {
                                        RenderChatRoom(room)
                                    } else {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.TopCenter
                                        ) {
                                            Box(
                                                modifier = if (useRail) {
                                                    // Rail mode hides the bottom bar: pad the gesture
                                                    // nav so list/settings content is not covered
                                                    Modifier.fillMaxHeight().widthIn(max = 720.dp).fillMaxWidth().navigationBarsPadding()
                                                } else {
                                                    Modifier.fillMaxSize()
                                                }
                                            ) {
                                                RenderActiveTab(selectedTab)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Picture-in-Picture Call Floating Bubble when minimized
                    if (activeCall != null && pipCallMinimized) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 86.dp, end = 14.dp)
                                .iosGlassSurface(18)
                                .clickable { callVm.setPipMinimized(false) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = "PiP Call", tint = IosEmerald, modifier = Modifier.size(18.dp))
                            Text("PiP • ${activeCall.callerName}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (ext.appLockEnabled && !appLockUnlocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(palette.background.copy(alpha = 0.96f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 420.dp)
                                    .padding(24.dp)
                                    .iosGlassSurface(26)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.accent, modifier = Modifier.size(44.dp))
                                Text("iXZT Terkunci", color = palette.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text("App Lock aktif. Buka dengan Face ID atau PIN keamanan Anda.", color = palette.textSecondary, fontSize = 13.sp, textAlign = TextAlign.Center)
                                Button(
                                    onClick = { showAppLockPinDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Buka Kunci iXZT")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAppLockPinDialog) {
            ChatLockPinDialog(
                uid = currentUserId,
                onSensitiveSurfaceChange = onSensitiveSurfaceChange,
                onSuccess = {
                    appLockUnlocked = true
                    showAppLockPinDialog = false
                },
                onPinConfigured = {
                    settingsVm.updateSettings(mapOf("chatLockPin" to "CONFIGURED"))
                },
                onDismiss = { showAppLockPinDialog = false }
            )
        }

        if (activeCall != null && !pipCallMinimized) {
            FaceTimeCallOverlay(
                call = activeCall,
                onToggleMute = { callVm.updateCallState(activeCall.id, muted = !activeCall.muted) },
                onToggleVideo = { callVm.updateCallState(activeCall.id, videoEnabled = !activeCall.videoEnabled) },
                onMinimizePip = { callVm.setPipMinimized(true) },
                onEndCall = { callVm.updateCallState(activeCall.id, status = "ENDED") }
            )
        }

        if (showOnboardingPermissions) {
            IosPermissionManagerModal(
                onDismiss = {
                    showOnboardingPermissions = false
                    settingsVm.updateExtendedSettings { it.copy(permissionsPrompted = true) }
                }
            )
        }

        pendingContactPrompt?.let { peer ->
            AddContactPromptDialog(
                peer = peer,
                alreadyContact = userPrivate?.contactUids?.contains(peer.userId) == true,
                onConfirmAddOnly = { chatListVm.confirmAddContactFromPrompt(peer, startChatAfter = false) },
                onConfirmAddAndChat = { chatListVm.confirmAddContactFromPrompt(peer, startChatAfter = true) },
                onDismiss = { chatListVm.dismissContactPrompt() }
            )
        }

        val isSuspended = (userPrivate?.suspendedUntilEpochMs ?: 0L) > System.currentTimeMillis()
        when {
            !isPermanentDeveloper && userPrivate?.banned == true -> {
                AccountRestrictedFullScreen(
                    mode = "BANNED",
                    title = "Akun Diblokir Permanen",
                    subtitle = "Akses iXZT untuk akun ini telah diblokir oleh Developer.",
                    reason = userPrivate.banReason,
                    showSignOut = true,
                    onSignOut = { signOutUser(credentialManager, scope) {} }
                )
            }
            !isPermanentDeveloper && isSuspended -> {
                AccountRestrictedFullScreen(
                    mode = "SUSPENDED",
                    title = "Akun Ditangguhkan Sementara",
                    subtitle = "Akun Anda sedang dalam masa penangguhan sementara oleh Developer.",
                    reason = "Silakan coba kembali setelah masa penangguhan berakhir.",
                    showSignOut = true,
                    onSignOut = { signOutUser(credentialManager, scope) {} }
                )
            }
            !isPermanentDeveloper && !registrationLockedMessage.isNullOrBlank() -> {
                AccountRestrictedFullScreen(
                    mode = "REGISTRATION_LOCKED",
                    title = "Pendaftaran Akun Baru Ditutup",
                    subtitle = registrationLockedMessage.orEmpty(),
                    showSignOut = true,
                    onSignOut = { signOutUser(credentialManager, scope) {} }
                )
            }
            !isPermanentDeveloper && appConfig.maintenanceMode -> {
                AccountRestrictedFullScreen(
                    mode = "MAINTENANCE",
                    title = "Pemeliharaan Sistem iXZT",
                    subtitle = appConfig.maintenanceMessage.ifBlank {
                        "Server sedang dalam pemeliharaan oleh Developer."
                    },
                    showSignOut = false
                )
            }
            else -> {
                if (!isPermanentDeveloper && userPrivate != null &&
                    userPrivate.devWarningNonce > seenWarnNonce &&
                    userPrivate.devWarningMessage.isNotBlank()
                ) {
                    DeveloperWarningModal(
                        message = userPrivate.devWarningMessage,
                        onDismiss = {
                            seenWarnNonce = userPrivate.devWarningNonce
                            SecureStorage.setSeenWarningNonce(context, userPrivate.devWarningNonce)
                        }
                    )
                }
                if (!isPermanentDeveloper && appConfig.minAppVersionCode > BuildConfig.VERSION_CODE && !updateDismissed) {
                    RemoteAppUpdateDialog(
                        appConfig = appConfig,
                        onDismiss = { updateDismissed = true }
                    )
                }
                val activeAnnouncement = announcements.firstOrNull {
                    it.active && !dismissedAnnouncementIds.contains(it.id)
                }
                if (activeAnnouncement != null) {
                    GlobalAnnouncementModal(
                        announcement = activeAnnouncement,
                        onOpenDeepLink = { link -> chatListVm.resolveDeepLink(link) },
                        onDismiss = {
                            SecureStorage.dismissAnnouncement(context, activeAnnouncement.id)
                            dismissedAnnouncementIds = SecureStorage.getDismissedAnnouncementIds(context)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AddContactPromptDialog(
    peer: PublicProfile,
    alreadyContact: Boolean,
    onConfirmAddOnly: () -> Unit,
    onConfirmAddAndChat: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalIxztPalette.current
    val bannerBmp = rememberCachedBase64Bitmap(peer.bannerPhotoBase64)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface1,
        title = { Text("Tambahkan Kontak iXZT", color = palette.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        palette.accent.copy(alpha = 0.72f),
                                        palette.accentSecondary.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    ) {
                        if (bannerBmp != null) {
                            Image(
                                bitmap = bannerBmp,
                                contentDescription = "Banner Profil ${peer.displayName}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(palette.surface1)
                            .border(2.dp, palette.accent, CircleShape)
                            .padding(3.dp)
                    ) {
                        IxztAvatarView(
                            avatarPhotoBase64 = peer.avatarPhotoBase64,
                            avatarEmoji = peer.avatarEmoji.ifBlank { "⚡" },
                            sizeDp = 60.dp,
                            fontSizeSp = 28.sp
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = peer.displayName,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        IxztVerifiedAndRoleBadges(
                            verified = peer.verified,
                            badgeType = peer.verifiedBadgeType,
                            isDevVisible = peer.developer && peer.developerModeActive,
                            compact = true,
                            vipGranted = peer.vipGranted,
                            customFlair = peer.customFlair
                        )
                    }
                    Text(
                        text = "@${peer.username} • ${peer.xztId}",
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (peer.bio.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = peer.bio,
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }

                Text(
                    text = "Apakah anda ingin menambahkan kontak atas nama ${peer.displayName}?",
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onConfirmAddOnly,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (alreadyContact) "Sudah di Kontak" else "Tambahkan Kontak", fontSize = 12.sp)
                }
                Button(
                    onClick = onConfirmAddAndChat,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Tambah & Chat", fontSize = 12.sp)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = palette.textSecondary)
            }
        }
    )
}
