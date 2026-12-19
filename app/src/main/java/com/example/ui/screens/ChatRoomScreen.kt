package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.formatRelativeDateLabel
import com.example.model.AppConfig
import com.example.model.BubbleStyle
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.ChatType
import com.example.model.GameType
import com.example.model.IxztExtendedSettings
import com.example.model.IxztOwnerPrivilege
import com.example.model.MessageType
import com.example.model.PublicProfile
import com.example.model.ScheduledMessage
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.model.VerifiedBadgeType
import com.example.ui.components.ChatComposerBar
import com.example.ui.components.IosSwitch
import com.example.ui.components.IxztAvatarView
import com.example.ui.components.IxztVerifiedAndRoleBadges
import com.example.ui.components.MessageBubbleRow
import com.example.ui.components.MessageContextMenuOverlay
import com.example.ui.components.MiniGamesPanel
import com.example.ui.components.ViewOnceAndMediaDialog
import com.example.ui.components.WatchPartyBannerPanel
import com.example.ui.components.iosGlassSurface
import com.example.ui.screens.settings.ChatRoomWallpaperLayer
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette
import com.example.ui.viewmodel.ChatRoomViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ChatRoomScreen(
    chat: ChatRoom,
    allChats: List<ChatRoom>,
    directory: List<PublicProfile>,
    currentUserId: String,
    viewModel: ChatRoomViewModel,
    userPrivate: UserPrivate?,
    appConfig: AppConfig = AppConfig(),
    isPermanentDeveloper: Boolean = false,
    messagesState: UiState<List<ChatMessage>>,
    scheduledMessages: List<ScheduledMessage>,
    aiStreamingReply: String?,
    translatedMessages: Map<String, String>,
    playingMessageId: String?,
    playbackSpeed: Float,
    isRecordingVn: Boolean,
    isRecordingPaused: Boolean,
    isRecordingLocked: Boolean,
    recordingSeconds: Int,
    recordingWaveform: List<Long>,
    onBack: () -> Unit,
    onMessagesObserved: (List<ChatMessage>) -> Unit,
    onTypingChange: (Boolean) -> Unit,
    onSendText: (String, ChatMessage?) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onUnsendMessage: (ChatMessage) -> Unit,
    onToggleReaction: (ChatMessage, String) -> Unit,
    onTogglePinMessage: (ChatMessage) -> Unit,
    onTranslateAi: (ChatMessage) -> Unit,
    onForwardMessage: (ChatRoom, ChatMessage) -> Unit,
    onSendSticker: (String, String) -> Unit,
    onSendPhoto: (Uri, Boolean, Boolean, String) -> Unit,
    onSendVideo: (Uri, Boolean, Boolean, String) -> Unit,
    onSendDocument: (Uri) -> Unit,
    onSendLocation: (Double, Double, String, Int) -> Unit,
    onSendPoll: (String, List<String>) -> Unit,
    onVotePoll: (ChatMessage, Int) -> Unit,
    onMarkChannelPostViewed: (String) -> Unit,
    onUpdateRoomManagement: (String?, String?, Boolean?, List<String>?) -> Unit,
    onUpdateChannelDetails: (String?, String?, String?, Boolean?, Boolean?, Boolean?, String?, List<String>?, List<String>?, List<String>?, VerifiedBadgeType?) -> Unit,
    onTransferOwnership: (String) -> Unit,
    onDeleteChannel: () -> Unit,
    onToggleMuteChat: () -> Unit,
    onToggleAutoTranslate: () -> Unit,
    onLeaveChannel: () -> Unit,
    onStartVoiceRecording: () -> Unit,
    onTogglePauseVn: () -> Unit,
    onLockVn: () -> Unit,
    onCancelVn: () -> Unit,
    onSendVn: () -> Unit,
    onPlayVn: (ChatMessage) -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
    onOpenViewOnce: (ChatMessage) -> Unit,
    onScheduleMessage: (String, Int) -> Unit,
    onCancelScheduled: (String) -> Unit,
    onUpdateDisappearTimer: (Long) -> Unit,
    onToggleChatLock: () -> Unit,
    onUpdateWatchParty: (String, String, Boolean, Long) -> Unit,
    onUpdateMiniGame: (GameType, String, String, String) -> Unit,
    onStartCall: (String) -> Unit,
    onReportChannel: (String) -> Unit = {},
    onViewingViewOnceChange: (Boolean) -> Unit = {},
    onToastMessage: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val palette = LocalIxztPalette.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var draftText by remember(chat.id) { mutableStateOf("") }
    var replyTarget by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var editingTarget by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var contextTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var previewMediaTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardTarget by remember { mutableStateOf<ChatMessage?>(null) }

    val viewOnceMediaData by viewModel.viewOnceMediaData.collectAsState()

    var showWatchParty by remember(chat.id) { mutableStateOf(false) }
    var showMiniGames by remember(chat.id) { mutableStateOf(false) }
    var showInChatSearch by remember(chat.id) { mutableStateOf(false) }
    var inChatQuery by remember(chat.id) { mutableStateOf("") }
    var searchCursor by remember { mutableIntStateOf(0) }
    var showRoomMenu by remember { mutableStateOf(false) }
    var showRoomInfoDialog by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showScheduledQueueDialog by remember { mutableStateOf(false) }
    var pinnedIdx by remember { mutableIntStateOf(0) }
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val isChannel = chat.chatType == ChatType.CHANNEL.name
    val isGroup = chat.chatType == ChatType.GROUP.name
    val isAiSpace = chat.chatType == ChatType.AI_SPACE.name
    val peerProfile = remember(chat, directory, currentUserId) {
        if (chat.chatType == ChatType.DIRECT.name) {
            directory.firstOrNull { p -> p.userId != currentUserId && chat.memberUids.contains(p.userId) }
        } else null
    }

    val callCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartCall("VIDEO") else onToastMessage("Izin kamera diperlukan untuk Video Call.")
    }

    val rawMessages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val hasExpiringMessages = remember(rawMessages) { rawMessages.any { it.expiresAtEpochMs > 0L } }

    LaunchedEffect(hasExpiringMessages) {
        if (!hasExpiringMessages) return@LaunchedEffect
        while (true) {
            delay(1000L)
            nowEpochMs = System.currentTimeMillis()
        }
    }

    LaunchedEffect(rawMessages) {
        onMessagesObserved(rawMessages)
        if (isChannel) {
            rawMessages.filter { !it.viewedByUids.contains(currentUserId) }
                .takeLast(8)
                .forEach { onMarkChannelPostViewed(it.id) }
        }
    }

    val visibleMessages = remember(rawMessages, nowEpochMs) {
        rawMessages.filter { msg ->
            !msg.deletedForAll && (msg.expiresAtEpochMs == 0L || msg.expiresAtEpochMs > nowEpochMs)
        }
    }

    val pinnedMessages = remember(visibleMessages) { visibleMessages.filter { it.pinned } }
    val searchMatches = remember(visibleMessages, inChatQuery) {
        if (inChatQuery.isBlank()) emptyList()
        else visibleMessages.mapIndexedNotNull { idx, msg ->
            if (msg.text.contains(inChatQuery, ignoreCase = true) ||
                msg.mediaTitle.contains(inChatQuery, ignoreCase = true)
            ) idx else null
        }
    }

    val lastVisibleMsgId = visibleMessages.lastOrNull()?.id
    LaunchedEffect(lastVisibleMsgId, aiStreamingReply) {
        if (visibleMessages.isNotEmpty() && inChatQuery.isBlank()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    val ext = remember(userPrivate?.settingsBlobJson) {
        IxztExtendedSettings.fromJson(userPrivate?.settingsBlobJson)
    }
    val isMutedChannel = ext.mutedChatIds.contains(chat.id)
    val autoTranslateChannel = ext.autoTranslateChatIds.contains(chat.id)

    LaunchedEffect(isChannel, autoTranslateChannel, visibleMessages.size) {
        if (isChannel && autoTranslateChannel) {
            visibleMessages
                .filter { !it.deletedForAll && it.text.isNotBlank() && !translatedMessages.containsKey(it.id) }
                .takeLast(5)
                .forEach { msg ->
                    onTranslateAi(msg)
                }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        // Wallpaper Studio Layer (Gallery Photo + Blur/Dim, Doodles, Custom Gradients, Nebula)
        ChatRoomWallpaperLayer(
            userPrivate = userPrivate,
            ext = ext,
            modifier = Modifier.fillMaxSize()
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // iOS 17/18 Frosted Glass Navigation Header
            val topHeaderBg = if (palette.isDark) Color(0xD9101114) else palette.glassSurface.copy(alpha = 0.92f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(topHeaderBg)
                    .border(0.5.dp, palette.glassBorder)
                    .padding(start = 4.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_back_button").minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                        contentDescription = "Kembali",
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Compact circular room / peer avatar
                Box(
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .clickable { if (isGroup || isChannel) showRoomInfoDialog = true }
                ) {
                    if (isAiSpace) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ai_avatar),
                            contentDescription = "Avatar @ai",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .border(1.dp, IosVioletNeon, CircleShape)
                        )
                    } else {
                        IxztAvatarView(
                            avatarPhotoBase64 = peerProfile?.avatarPhotoBase64.orEmpty(),
                            avatarEmoji = peerProfile?.avatarEmoji?.ifBlank { chat.avatarEmoji.ifBlank { "💬" } }
                                ?: chat.avatarEmoji.ifBlank { "💬" },
                            sizeDp = 36.dp,
                            fontSizeSp = 17.sp
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { if (isGroup || isChannel) showRoomInfoDialog = true }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = chat.title,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        IxztVerifiedAndRoleBadges(
                            verified = chat.verified || peerProfile?.verified == true,
                            badgeType = if (chat.verified) chat.verifiedBadgeType else (peerProfile?.verifiedBadgeType ?: "NONE"),
                            compact = true
                        )
                    }
                    val peerTyping = chat.typingUids.any { it != currentUserId }
                    val peerRec = chat.recordingUids.any { it != currentUserId }
                    val sub = when {
                        peerRec -> "Merekam suara..."
                        peerTyping -> "Sedang mengetik..."
                        chat.disappearTimerSeconds > 0L -> "Timer hilang: ${chat.disappearTimerSeconds}s"
                        isChannel && chat.channelHandle.isNotBlank() -> "@${chat.channelHandle} • ${chat.memberUids.size} pengikut"
                        isGroup && chat.inviteCode.isNotBlank() -> "${chat.memberUids.size} anggota • ${chat.inviteCode}"
                        userPrivate?.ghostMode == true -> "Ghost Mode Aktif"
                        isAiSpace -> "iXZT AI Assistant • encrypted"
                        else -> "online"
                    }
                    Text(
                        text = sub,
                        color = if (peerTyping || peerRec) IosEmerald else palette.textSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }

                val isDev = isPermanentDeveloper || (userPrivate?.developer == true)
                val canCall = chat.chatType == ChatType.DIRECT.name || chat.chatType == ChatType.GROUP.name
                if (canCall && (appConfig.voiceCallEnabled || isDev)) {
                    IconButton(onClick = { onStartCall("VOICE") }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Call, contentDescription = "Voice Call", tint = palette.accent, modifier = Modifier.size(20.dp))
                    }
                }
                if (canCall && (appConfig.videoCallEnabled || isDev)) {
                    IconButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartCall("VIDEO") else callCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = "Video Call", tint = palette.accent, modifier = Modifier.size(21.dp))
                    }
                }
                if (isChannel) {
                    IconButton(onClick = { showInChatSearch = !showInChatSearch }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Search, contentDescription = "Cari Postingan Channel", tint = if (showInChatSearch) palette.accent else palette.textSecondary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { showRoomInfoDialog = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Info, contentDescription = "Info Channel", tint = palette.accent, modifier = Modifier.size(20.dp))
                    }
                }

                Box {
                    IconButton(onClick = { showRoomMenu = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Opsi Chat", tint = palette.textSecondary)
                    }
                    DropdownMenu(
                        expanded = showRoomMenu,
                        onDismissRequest = { showRoomMenu = false },
                        containerColor = palette.surface1
                    ) {
                        if (isGroup || isChannel) {
                            DropdownMenuItem(
                                text = { Text(if (isChannel) "Info & Kelola Channel" else "Info & Izin Grup", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null, tint = IosCyan) },
                                onClick = { showRoomInfoDialog = true; showRoomMenu = false }
                            )
                        }
                        if (!isChannel) {
                            DropdownMenuItem(
                                text = { Text(if (showWatchParty) "Tutup Watch Party" else "Watch Party", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = IosCyan) },
                                onClick = { showWatchParty = !showWatchParty; showRoomMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text(if (showMiniGames) "Tutup Mini Games" else "Mini Games", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = IosVioletNeon) },
                                onClick = { showMiniGames = !showMiniGames; showRoomMenu = false }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Cari Dalam Chat", color = palette.textPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.accent) },
                            onClick = { showInChatSearch = !showInChatSearch; showRoomMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Timer Pesan Hilang", color = palette.textPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null, tint = IosAmber) },
                            onClick = { showTimerDialog = true; showRoomMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Antrean Terjadwal (${scheduledMessages.count { it.chatId == chat.id && it.status == "PENDING" }})", color = palette.textPrimary) },
                            onClick = { showScheduledQueueDialog = true; showRoomMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text(if (chat.locked) "Buka Kunci Chat" else "Kunci Chat (PIN)", color = palette.textPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = IosVioletNeon) },
                            onClick = { onToggleChatLock(); showRoomMenu = false }
                        )
                    }
                }
            }

            // In-Chat Search Bar
            AnimatedVisibility(visible = showInChatSearch) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface1)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = inChatQuery,
                        onValueChange = { inChatQuery = it; searchCursor = 0 },
                        singleLine = true,
                        placeholder = { Text("Cari kata kunci di chat ini...", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    if (searchMatches.isNotEmpty()) {
                        Text("${searchCursor + 1}/${searchMatches.size}", color = palette.accent, fontSize = 11.sp)
                        IconButton(
                            onClick = {
                                searchCursor = (searchCursor - 1 + searchMatches.size) % searchMatches.size
                                scope.launch { listState.animateScrollToItem(searchMatches[searchCursor]) }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Sebelumnya", tint = palette.textPrimary)
                        }
                        IconButton(
                            onClick = {
                                searchCursor = (searchCursor + 1) % searchMatches.size
                                scope.launch { listState.animateScrollToItem(searchMatches[searchCursor]) }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Berikutnya", tint = palette.textPrimary)
                        }
                    }
                    IconButton(
                        onClick = { showInChatSearch = false; inChatQuery = "" },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup cari", tint = palette.textSecondary)
                    }
                }
            }

            // Pinned Messages Banner
            AnimatedVisibility(visible = pinnedMessages.isNotEmpty()) {
                val activePin = pinnedMessages[pinnedIdx % pinnedMessages.size]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface1.copy(alpha = 0.9f))
                        .clickable {
                            val idx = visibleMessages.indexOfFirst { it.id == activePin.id }
                            if (idx >= 0) scope.launch { listState.animateScrollToItem(idx) }
                            pinnedIdx = (pinnedIdx + 1) % pinnedMessages.size
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = IosAmber, modifier = Modifier.size(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pesan Disematkan (${pinnedMessages.size}/5)", color = IosAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(activePin.text.ifBlank { activePin.mediaTitle }, color = palette.textPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            WatchPartyBannerPanel(
                chat = chat,
                expanded = showWatchParty,
                onSyncUpdate = onUpdateWatchParty,
                onClose = { showWatchParty = false }
            )

            MiniGamesPanel(
                chat = chat,
                currentUserId = currentUserId,
                expanded = showMiniGames,
                onUpdateGame = onUpdateMiniGame,
                onClose = { showMiniGames = false }
            )

            // Message Stream
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                itemsIndexed(
                    items = visibleMessages,
                    key = { _, m -> m.id },
                    contentType = { _, m -> m.messageType }
                ) { idx, msg ->
                    val curDateLabel = remember(msg.id, msg.createdAt) {
                        formatRelativeDateLabel(msg.createdAt?.toDate())
                    }
                    val prevDateLabel = remember(idx, visibleMessages.getOrNull(idx - 1)?.id) {
                        visibleMessages.getOrNull(idx - 1)?.createdAt?.toDate()?.let { formatRelativeDateLabel(it) }
                    }
                    if (curDateLabel.isNotBlank() && curDateLabel != prevDateLabel) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (palette.isDark) Color(0xCC1E1F24) else palette.surface2.copy(alpha = 0.86f))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = curDateLabel,
                                    color = palette.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    val nextSender = visibleMessages.getOrNull(idx + 1)?.authorUid
                    val isLastInGroup = nextSender != msg.authorUid || visibleMessages.getOrNull(idx + 1)?.senderType != msg.senderType
                    MessageBubbleRow(
                        message = msg,
                        currentUserId = currentUserId,
                        isChannel = isChannel,
                        isLastInGroup = isLastInGroup,
                        bubbleStyle = BubbleStyle.fromRaw(userPrivate?.bubbleStyle),
                        cornerRadiusDp = (userPrivate?.bubbleCornerRadius ?: 18L).toInt(),
                        isPlayingVn = playingMessageId == msg.id,
                        playbackSpeed = playbackSpeed,
                        translatedText = translatedMessages[msg.id],
                        onSwipeReply = {
                            editingTarget = null
                            replyTarget = it
                        },
                        onLongPress = { contextTarget = it },
                        onTapQuote = { targetId ->
                            val targetIdx = visibleMessages.indexOfFirst { it.id == targetId }
                            if (targetIdx >= 0) scope.launch { listState.animateScrollToItem(targetIdx) }
                        },
                        onTapPlayVn = onPlayVn,
                        onCycleSpeed = onCyclePlaybackSpeed,
                        onOpenViewOnce = { target ->
                            val already = target.viewOnceOpened ||
                                (target.viewedByUids.contains(currentUserId) && target.authorUid != currentUserId)
                            if (already) {
                                onToastMessage("Media Sekali Lihat ini sudah terkunci.")
                            } else {
                                previewMediaTarget = target
                                onOpenViewOnce(target)
                            }
                        },
                        onOpenImagePreview = { previewMediaTarget = it },
                        onVotePoll = { targetMsg, optIdx -> onVotePoll(targetMsg, optIdx) },
                        customBubbleAccentHex = ext.customBubbleAccentHex
                    )
                }

                if (!aiStreamingReply.isNullOrBlank()) {
                    item(key = "ai_streaming_bubble") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF1D1B38))
                                .border(0.8.dp, IosVioletNeon.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = IosVioletNeon, modifier = Modifier.size(16.dp))
                            Text(
                                text = aiStreamingReply,
                                color = Color.White,
                                fontSize = 14.sp,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }
                    }
                }
            }

            val isPrivileged = isPermanentDeveloper || (userPrivate?.developer == true)
            val isCommunityLockedToVerified = !isPrivileged &&
                appConfig.onlyVerifiedCanPostCommunity &&
                (chat.id == IxztOwnerPrivilege.OFFICIAL_COMMUNITY_ID || chat.systemGroup) &&
                (userPrivate?.verified != true)

            ChatComposerBar(
                chat = chat,
                currentUserId = currentUserId,
                viewOnceEnabled = appConfig.viewOnceEnabled || isPrivileged,
                aiAssistantEnabled = appConfig.aiAssistantEnabled || isPrivileged,
                mediaUploadEnabled = appConfig.mediaUploadEnabled || isPrivileged,
                slowModeSeconds = if (isPrivileged) 0L else appConfig.globalSlowModeSeconds,
                communityVerifiedOnlyBlocked = isCommunityLockedToVerified,
                draftText = draftText,
                onDraftChange = {
                    draftText = it
                    onTypingChange(it.isNotBlank())
                },
                replyTarget = replyTarget,
                editingTarget = editingTarget,
                isRecordingVn = isRecordingVn,
                isRecordingPaused = isRecordingPaused,
                isRecordingLocked = isRecordingLocked,
                recordingSeconds = recordingSeconds,
                recordingWaveform = recordingWaveform,
                onClearReplyOrEdit = {
                    replyTarget = null
                    editingTarget = null
                    draftText = ""
                },
                onSendText = {
                    if (editingTarget != null) {
                        onEditMessage(editingTarget!!.id, draftText)
                        editingTarget = null
                    } else {
                        onSendText(draftText, replyTarget)
                        replyTarget = null
                    }
                    draftText = ""
                    onTypingChange(false)
                },
                onSendSticker = onSendSticker,
                onSendPhoto = onSendPhoto,
                onSendVideo = onSendVideo,
                onSendDocument = onSendDocument,
                onSendLocation = onSendLocation,
                onSendPoll = onSendPoll,
                onStartVoiceRecording = onStartVoiceRecording,
                onTogglePauseVn = onTogglePauseVn,
                onLockVn = onLockVn,
                onCancelVn = onCancelVn,
                onSendVn = onSendVn,
                onScheduleMessage = { mins ->
                    val content = draftText.ifBlank { "Pengingat otomatis dari iXZT" }
                    onScheduleMessage(content, mins)
                    draftText = ""
                },
                onPermissionDenied = onToastMessage
            )
        }

        // Long-press iOS 17 Context Menu Overlay
        MessageContextMenuOverlay(
            message = contextTarget,
            currentUserId = currentUserId,
            onDismiss = { contextTarget = null },
            onReact = { emoji -> contextTarget?.let { onToggleReaction(it, emoji) } },
            onReply = { editingTarget = null; replyTarget = contextTarget },
            onCopy = {
                contextTarget?.let { msg ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("iXZT", msg.text))
                    onToastMessage("Pesan disalin")
                }
            },
            onEdit = {
                contextTarget?.let { msg ->
                    replyTarget = null
                    editingTarget = msg
                    draftText = msg.text
                }
            },
            onForward = { forwardTarget = contextTarget },
            onPin = { contextTarget?.let(onTogglePinMessage) },
            onTranslate = { contextTarget?.let(onTranslateAi) },
            onDelete = { contextTarget?.let(onUnsendMessage) }
        )
    }

previewMediaTarget?.let { target ->
    val mediaData = viewOnceMediaData[target.id]
    ViewOnceAndMediaDialog(
        message = target,
        mediaDataBase64Override = mediaData,
        onViewingViewOnceChange = onViewingViewOnceChange,
        onClose = {
            previewMediaTarget = null
            viewModel.consumeViewOnceMedia(target.id)
        }
    )
}

    if (showTimerDialog) {
        AlertDialog(
            onDismissRequest = { showTimerDialog = false },
            containerColor = palette.surface1,
            title = { Text("Timer Pesan Hilang Otomatis", color = palette.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0L to "Nonaktif",
                        5L to "5 Detik",
                        60L to "1 Menit",
                        3600L to "1 Jam",
                        86400L to "24 Jam"
                    ).forEach { (sec, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (chat.disappearTimerSeconds == sec) palette.accent.copy(alpha = 0.22f) else palette.surface2)
                                .clickable {
                                    onUpdateDisappearTimer(sec)
                                    showTimerDialog = false
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, color = palette.textPrimary)
                            if (chat.disappearTimerSeconds == sec) {
                                Text("Aktif", color = palette.accent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimerDialog = false }) { Text("Tutup", color = palette.accent) }
            }
        )
    }

    if (showScheduledQueueDialog) {
        val pending = scheduledMessages.filter { it.chatId == chat.id && it.status == "PENDING" }
        AlertDialog(
            onDismissRequest = { showScheduledQueueDialog = false },
            containerColor = palette.surface1,
            title = { Text("Pesan Terjadwal", color = palette.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (pending.isEmpty()) {
                        Text("Belum ada pesan terjadwal di obrolan ini.", color = palette.textSecondary)
                    } else {
                        pending.forEach { sched ->
                            Row(
                                modifier = Modifier.fillMaxWidth().iosGlassSurface(12).padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(sched.text, color = palette.textPrimary, maxLines = 2, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onCancelScheduled(sched.id) }) {
                                    Text("Batalkan", color = Color(0xFFFF3B30), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showScheduledQueueDialog = false }) { Text("Tutup") }
            }
        )
    }

    if (forwardTarget != null) {
        AlertDialog(
            onDismissRequest = { forwardTarget = null },
            containerColor = palette.surface1,
            title = { Text("Teruskan ke...", color = palette.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allChats.filter { it.id != chat.id }.take(6).forEach { targetRoom ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surface2)
                                .clickable {
                                    onForwardMessage(targetRoom, forwardTarget!!)
                                    forwardTarget = null
                                }
                                .padding(12.dp)
                        ) {
                            Text("${targetRoom.avatarEmoji} ${targetRoom.title}", color = palette.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { forwardTarget = null }) { Text("Batal") }
            }
        )
    }

    if (showRoomInfoDialog && isChannel) {
        ChannelInfoScreen(
            chat = chat,
            allChats = allChats,
            messages = visibleMessages,
            directory = directory,
            currentUserId = currentUserId,
            isPermanentDeveloper = isPermanentDeveloper,
            isMuted = isMutedChannel,
            autoTranslateEnabled = autoTranslateChannel,
            onBack = { showRoomInfoDialog = false },
            onOpenSearchInChannel = {
                showRoomInfoDialog = false
                showInChatSearch = true
            },
            onForwardChannelToChat = { targetRoom, text ->
                onForwardMessage(
                    targetRoom,
                    ChatMessage(
                        chatId = chat.id,
                        authorUid = currentUserId,
                        senderType = "USER",
                        senderName = userPrivate?.displayName ?: "Saya",
                        messageType = MessageType.TEXT.name,
                        text = text
                    )
                )
            },
            onToggleMute = onToggleMuteChat,
            onToggleAutoTranslate = onToggleAutoTranslate,
            onUpdateChannelDetails = onUpdateChannelDetails,
            onTransferOwnership = onTransferOwnership,
            onDeleteChannel = onDeleteChannel,
            onLeaveChannel = onLeaveChannel,
            onOpenMediaPreview = { target ->
                showRoomInfoDialog = false
                previewMediaTarget = target
            },
            onReportChannel = onReportChannel,
            onToast = onToastMessage
        )
    } else if (showRoomInfoDialog) {
        val isAdmin = chat.ownerId == currentUserId || chat.adminUids.contains(currentUserId)
        val link = "https://ixzt.app/g/${chat.inviteCode.ifBlank { chat.id.take(8) }}"
        var adminOnlyState by remember(chat.onlyAdminsCanPost) { mutableStateOf(chat.onlyAdminsCanPost) }
        AlertDialog(
            onDismissRequest = { showRoomInfoDialog = false },
            containerColor = palette.surface1,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${chat.avatarEmoji} ${chat.title}", color = palette.textPrimary)
                    IxztVerifiedAndRoleBadges(verified = chat.verified, badgeType = chat.verifiedBadgeType, compact = true)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (chat.description.isNotBlank()) {
                        Text(chat.description, color = palette.textSecondary, fontSize = 13.sp)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface2)
                            .clickable {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("iXZT Invite", link))
                                Toast.makeText(context, "Tautan disalin: $link", Toast.LENGTH_SHORT).show()
                            }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(link, color = palette.accent, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin Link", tint = palette.accent, modifier = Modifier.size(16.dp))
                    }

                    if (isAdmin) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Hanya Admin Boleh Kirim", color = palette.textPrimary, fontSize = 13.sp)
                            IosSwitch(
                                checked = adminOnlyState,
                                onCheckedChange = {
                                    adminOnlyState = it
                                    onUpdateRoomManagement(null, null, it, null)
                                }
                            )
                        }
                    }

                    Text("ANGGOTA (${chat.memberUids.size})", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    chat.memberUids.take(6).forEach { mUid ->
                        val prof = directory.firstOrNull { it.userId == mUid }
                        val roleLabel = when {
                            mUid == chat.ownerId -> "Pemilik"
                            chat.adminUids.contains(mUid) -> "Admin"
                            chat.moderatorUids.contains(mUid) -> "Moderator"
                            else -> "Anggota"
                        }
                        val isMod = chat.moderatorUids.contains(mUid)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prof?.displayName ?: if (mUid == currentUserId) "Anda" else mUid.take(10), color = palette.textPrimary, fontSize = 13.sp)
                                Text(roleLabel, color = IosCyan, fontSize = 11.sp)
                            }
                            if (isAdmin && mUid != chat.ownerId && !chat.adminUids.contains(mUid)) {
                                TextButton(onClick = {
                                    val nextMods = if (isMod) chat.moderatorUids - mUid else chat.moderatorUids + mUid
                                    onUpdateRoomManagement(null, null, null, nextMods)
                                }) {
                                    Text(if (isMod) "Hapus Mod" else "Jadikan Mod", fontSize = 11.sp, color = palette.accent)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (isChannel && chat.ownerId != currentUserId) {
                    Button(
                        onClick = {
                            onLeaveChannel()
                            showRoomInfoDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3B30))
                    ) {
                        Text("Berhenti Ikuti")
                    }
                } else {
                    TextButton(onClick = { showRoomInfoDialog = false }) { Text("Tutup", color = palette.accent) }
                }
            }
        )
    }
}
