package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.formatClockTime
import com.example.model.AppConfig
import com.example.model.ChatRoom
import com.example.model.ChatType
import com.example.model.ContactRequest
import com.example.model.PublicProfile
import com.example.model.StoryPost
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.ui.components.ChatLockPinDialog
import com.example.ui.components.GlobalTickerBanner
import com.example.ui.components.IosSwitch
import com.example.ui.components.IxztAvatarView
import com.example.ui.components.IxztVerifiedAndRoleBadges
import com.example.ui.components.XztQrCodeCard
import com.example.ui.components.iosCircularGlass
import com.example.ui.components.iosGlassSurface
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette
import com.example.ui.theme.LocalIxztStrings

@Composable
fun ChatsListScreen(
    currentUserId: String,
    userPrivate: UserPrivate?,
    chatsState: UiState<List<ChatRoom>>,
    publicChannelsState: UiState<List<ChatRoom>>,
    directoryState: UiState<List<PublicProfile>>,
    contactRequestsState: UiState<List<ContactRequest>>,
    storiesState: UiState<List<StoryPost>>,
    appConfig: AppConfig = AppConfig(),
    isPermanentDeveloper: Boolean = false,
    provisioningError: String? = null,
    onRetryProvisioning: () -> Unit = {},
    lockedUnlocked: Boolean,
    onUnlockLockedFolder: (Boolean) -> Unit,
    onPinConfigured: () -> Unit = {},
    onSelectChat: (ChatRoom) -> Unit,
    onStartChatWithPeer: (PublicProfile) -> Unit,
    onToggleContact: (String) -> Unit,
    onSendContactRequest: (PublicProfile) -> Unit,
    onRespondContactRequest: (ContactRequest, Boolean) -> Unit,
    onCreateGroupOrChannel: (
        title: String,
        isChannel: Boolean,
        members: List<String>,
        description: String,
        channelHandle: String,
        publicChannel: Boolean,
        onlyAdminsCanPost: Boolean,
        verified: Boolean,
        avatarEmoji: String
    ) -> Unit,
    onJoinChannel: (String) -> Unit,
    onTogglePinChat: (String) -> Unit,
    onOpenStoriesTab: () -> Unit,
    onOpenStoryViewer: (StoryPost) -> Unit,
    onOpenProfileLink: (String) -> Unit = {},
    onSensitiveSurfaceChange: (Boolean) -> Unit = {}
) {
    val palette = LocalIxztPalette.current
    val strings = LocalIxztStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showNewChatSheet by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showMyQrDialog by remember { mutableStateOf(false) }

    val customFolderChips = remember(userPrivate?.customLists) {
        (userPrivate?.customLists ?: emptyList()).mapNotNull { raw ->
            val parts = raw.split("|")
            if (parts.isNotEmpty() && parts[0].isNotBlank()) {
                val emoji = parts.getOrNull(2).orEmpty().ifBlank { "📁" }
                "LIST:$raw" to "$emoji ${parts[0]}"
            } else null
        }
    }
    val filters = listOf(
        "ALL" to strings.filterAll,
        "UNREAD" to strings.filterUnread,
        "GROUPS" to strings.filterGroups,
        "LOCKED" to strings.filterLocked,
        "CONTACTS" to strings.filterContacts,
        "CHANNELS" to strings.filterChannels,
        "AI" to "AI"
    ) + customFolderChips

    val pinnedIds = userPrivate?.pinnedChatIds ?: emptyList()
    val blockedIds = userPrivate?.blockedUserIds ?: emptyList()
    val directory = (directoryState as? UiState.Success)?.data ?: emptyList()

    // DIRECT rows show the real peer photo (same resolution ChatRoomScreen uses).
    // shortcut: GROUP/CHANNEL stay on room emoji — ChatRoom has no photo field;
    // upgrade path: add avatarPhotoBase64 to ChatRoom + upload in createGroupOrChannel
    fun peerAvatarPhoto(room: ChatRoom): String =
        if (room.chatType == ChatType.DIRECT.name) {
            directory.firstOrNull { p -> p.userId != currentUserId && room.memberUids.contains(p.userId) }
                ?.avatarPhotoBase64 ?: ""
        } else ""

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // iOS 17 Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showMyQrDialog = true }
            ) {
                Text(
                    text = strings.chatsTitle,
                    color = palette.textPrimary,
                    style = MaterialTheme.typography.displayLarge,
                    modifier = Modifier.semantics { heading() }
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${userPrivate?.avatarEmoji ?: "⚡"} @${userPrivate?.username ?: "ixzt"} • ${userPrivate?.xztId ?: "Sinkronisasi..."}",
                        color = palette.accent,
                        style = MaterialTheme.typography.labelSmall
                    )
                    IxztVerifiedAndRoleBadges(
                        verified = userPrivate?.verified == true,
                        badgeType = userPrivate?.verifiedBadgeType ?: "NONE",
                        isDevVisible = isPermanentDeveloper && (userPrivate?.developerModeActive != false),
                        showOwnerLabel = isPermanentDeveloper,
                        compact = true,
                        vipGranted = userPrivate?.vipGranted == true,
                        customFlair = userPrivate?.customFlair.orEmpty()
                    )
                    if (userPrivate?.ghostMode == true) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(IosVioletNeon.copy(alpha = 0.18f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = IosVioletNeon, modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Ghost", color = IosVioletNeon, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            IconButton(
                onClick = { showNewChatSheet = true },
                modifier = Modifier
                    .testTag("new_chat_button")
                    .minimumInteractiveComponentSize()
                    .iosCircularGlass(42.dp)
            ) {
                Icon(Icons.Rounded.EditNote, contentDescription = "Pesan Baru", tint = palette.accent)
            }
        }

        // Glass Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .iosGlassSurface(16)
                .padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, contentDescription = "Cari", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            androidx.compose.foundation.text.BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                cursorBrush = SolidColor(palette.accent),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                decorationBox = { inner ->
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        if (searchQuery.isEmpty()) {
                            Text(strings.searchPlaceholder, color = palette.textSecondary, fontSize = 14.sp)
                        }
                        inner()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { (id, label) ->
                val active = selectedFilter == id
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .semantics { selected = active }
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) palette.accent else palette.surface1)
                        .clickable {
                            if (id == "LOCKED" && !lockedUnlocked) {
                                showPinDialog = true
                            }
                            selectedFilter = id
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (active) Color.White else palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        GlobalTickerBanner(text = appConfig.globalTickerText)

        if (userPrivate == null || !provisioningError.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .iosGlassSurface(14)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = provisioningError ?: "Menyinkronkan akun & saluran resmi iXZT...",
                    color = if (provisioningError != null) IosAmber else palette.textSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
                Spacer(Modifier.width(8.dp))
                TextButton(
                    onClick = onRetryProvisioning,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Coba Lagi", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Stories Strip
            val stories = (storiesState as? UiState.Success)?.data ?: emptyList()
            item(key = "stories_strip") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenStoriesTab() }
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(palette.surface2)
                                    .border(1.5.dp, palette.accent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Tambah Story", tint = palette.accent)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Story Anda", color = palette.textSecondary, fontSize = 11.sp)
                        }
                    }
                    items(stories, key = { it.id }) { story ->
                        val viewed = story.viewerUids.contains(currentUserId)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenStoryViewer(story) }
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 2.dp,
                                        brush = if (viewed) Brush.linearGradient(listOf(palette.surface3, palette.surface3))
                                        else Brush.linearGradient(listOf(palette.accent, IosVioletNeon, IosCyan)),
                                        shape = CircleShape
                                    )
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(palette.surface1),
                                contentAlignment = Alignment.Center
                            ) {
                                IxztAvatarView(
                                    avatarPhotoBase64 = directory.firstOrNull { it.userId == story.authorUid }
                                        ?.avatarPhotoBase64.orEmpty(),
                                    avatarEmoji = story.authorAvatarEmoji.ifBlank { "✨" },
                                    sizeDp = 50.dp,
                                    fontSizeSp = 24.sp
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = story.authorName.substringBefore(" "),
                                color = palette.textPrimary,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            val myContacts = userPrivate?.contactUids ?: emptyList()
            val allRequests = (contactRequestsState as? UiState.Success)?.data ?: emptyList()
            val incomingPending = allRequests.filter { it.toUid == currentUserId && it.status == "PENDING" }

            // Incoming Friend / Chat Requests
            if (incomingPending.isNotEmpty()) {
                item(key = "incoming_requests") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .iosGlassSurface(16)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "PERMINTAAN PERTEMANAN (${incomingPending.size})",
                            color = IosAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                        incomingPending.forEach { req ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    Text(req.fromAvatarEmoji.ifBlank { "⚡" }, fontSize = 20.sp)
                                    Column {
                                        Text(req.fromName, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text("@${req.fromUsername}", color = palette.accent, fontSize = 11.sp)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(onClick = { onRespondContactRequest(req, false) }) {
                                        Text("Tolak", color = IosCrimson, fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = { onRespondContactRequest(req, true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Terima", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Global @username Search Results or Contacts Tab
            val cleanQuery = searchQuery.trim().removePrefix("@")
            val globalMatches = if (cleanQuery.isNotEmpty() || selectedFilter == "CONTACTS") {
                directory.filter { peer ->
                    peer.userId != currentUserId && !blockedIds.contains(peer.userId) && (
                        if (selectedFilter == "CONTACTS" && cleanQuery.isEmpty()) myContacts.contains(peer.userId)
                        else peer.username.contains(cleanQuery, ignoreCase = true) ||
                            peer.displayName.contains(cleanQuery, ignoreCase = true) ||
                            peer.xztId.contains(cleanQuery, ignoreCase = true)
                        )
                }
            } else emptyList()

            if (globalMatches.isNotEmpty()) {
                item(key = "global_users_header") {
                    Text(
                        text = if (selectedFilter == "CONTACTS" && cleanQuery.isEmpty()) "KONTAK SAYA (${globalMatches.size})" else "PENGGUNA @USERNAME",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                            .semantics { heading() }
                    )
                }
                items(
                    items = globalMatches.take(8),
                    key = { "peer_${it.userId}" },
                    contentType = { "peer" }
                ) { peer ->
                    val isContact = myContacts.contains(peer.userId) ||
                        allRequests.any { it.status == "ACCEPTED" && (it.fromUid == peer.userId || it.toUid == peer.userId) }
                    val needsApproval = peer.directChatPermission == "APPROVAL" && !isContact
                    val requestPending = allRequests.any { it.fromUid == currentUserId && it.toUid == peer.userId && it.status == "PENDING" }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .iosGlassSurface(16)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            IxztAvatarView(
                                avatarPhotoBase64 = peer.avatarPhotoBase64,
                                avatarEmoji = peer.avatarEmoji.ifBlank { "⚡" },
                                sizeDp = 40.dp,
                                fontSizeSp = 18.sp
                            )
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(peer.displayName, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    IxztVerifiedAndRoleBadges(
                                        verified = peer.verified,
                                        badgeType = peer.verifiedBadgeType,
                                        isDevVisible = peer.developer && peer.developerModeActive,
                                        compact = true,
                                        vipGranted = peer.vipGranted,
                                        customFlair = peer.customFlair
                                    )
                                }
                                Text("@${peer.username} • ${peer.xztId}", color = palette.accent, fontSize = 11.sp)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onToggleContact(peer.userId) }) {
                                Text(if (isContact) "✓ Kontak" else "+ Add", color = if (isContact) IosEmerald else palette.textSecondary, fontSize = 11.sp)
                            }
                            Button(
                                onClick = {
                                    if (needsApproval) {
                                        if (!requestPending) onSendContactRequest(peer)
                                    } else {
                                        onStartChatWithPeer(peer)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = if (requestPending) palette.surface2 else palette.accent),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = when {
                                        requestPending -> "Menunggu"
                                        needsApproval -> "Minta Chat"
                                        else -> "Chat"
                                    },
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            } else if (selectedFilter == "CONTACTS" && cleanQuery.isEmpty()) {
                item(key = "empty_contacts") {
                    Text(
                        text = "Belum ada kontak tersimpan. Ketik @username di kolom cari di atas untuk mencari & menambahkan teman.",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                }
            }

            when (chatsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = palette.accent)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(
                            text = chatsState.message,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
                is UiState.Success -> {
                    val allChats = chatsState.data.filter { room ->
                        if (room.chatType == ChatType.DIRECT.name) {
                            val peerId = room.memberUids.firstOrNull { it != currentUserId }
                            peerId == null || !blockedIds.contains(peerId)
                        } else {
                            true
                        }
                    }

                    val lockedChats = allChats.filter { it.locked }
                    if (lockedChats.isNotEmpty()) {
                        item(key = "locked_folder") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .iosGlassSurface(16)
                                    .clickable {
                                        if (lockedUnlocked) onUnlockLockedFolder(false)
                                        else showPinDialog = true
                                    }
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(
                                        imageVector = if (lockedUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = palette.accent
                                    )
                                    Column {
                                        Text("Obrolan Terkunci (${lockedChats.size})", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text(
                                            if (lockedUnlocked) "Terbuka • Ketuk untuk sembunyikan lagi" else "Ketuk untuk buka dengan PIN / Face ID",
                                            color = palette.textSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val visibleChats = allChats.filter { room ->
                        val hasUnread = room.lastMessageSenderId.isNotBlank() && room.lastMessageSenderId != currentUserId
                        val lockedMatch = if (selectedFilter == "LOCKED") room.locked && lockedUnlocked else (!room.locked || lockedUnlocked)
                        val folderMatch = if (selectedFilter.startsWith("LIST:")) {
                            val parts = selectedFilter.removePrefix("LIST:").split("|")
                            val kind = parts.getOrNull(1).orEmpty()
                            val ids = parts.getOrNull(3).orEmpty().split(",").filter { it.isNotBlank() }
                            if (ids.isNotEmpty()) ids.contains(room.id)
                            else when (kind) {
                                "FRIENDS" -> room.chatType == ChatType.DIRECT.name
                                "WORK" -> room.chatType == ChatType.GROUP.name
                                "CHANNELS" -> room.chatType == ChatType.CHANNEL.name
                                else -> true
                            }
                        } else true

                        lockedMatch &&
                            folderMatch &&
                            (searchQuery.isBlank() ||
                                room.title.contains(searchQuery, ignoreCase = true) ||
                                room.lastMessageText.contains(searchQuery, ignoreCase = true)) &&
                            when (selectedFilter) {
                                "UNREAD" -> hasUnread
                                "GROUPS" -> room.chatType == ChatType.GROUP.name
                                "LOCKED" -> room.locked
                                "CHANNELS" -> room.chatType == ChatType.CHANNEL.name
                                "AI" -> room.chatType == ChatType.AI_SPACE.name
                                else -> true
                            }
                    }

                    val pinned = visibleChats
                        .filter {
                            pinnedIds.contains(it.id) ||
                                it.forcePinned ||
                                it.systemGroup ||
                                it.id == appConfig.officialPinnedChannelId
                        }
                        .sortedWith(
                            compareByDescending<ChatRoom> { it.systemGroup }
                                .thenByDescending { it.forcePinned || it.id == appConfig.officialPinnedChannelId }
                        )
                    val regular = visibleChats.filterNot { room ->
                        pinnedIds.contains(room.id) ||
                            room.forcePinned ||
                            room.systemGroup ||
                            room.id == appConfig.officialPinnedChannelId
                    }

                    if (pinned.isNotEmpty()) {
                        item {
                            Text(
                                text = "DISEMATKAN",
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(horizontal = 18.dp, vertical = 6.dp)
                                    .semantics { heading() }
                            )
                        }
                        items(
                            items = pinned,
                            key = { "pin_${it.id}" },
                            contentType = { "pinned_chat" }
                        ) { room ->
                            val hasUnread = room.lastMessageSenderId.isNotBlank() && room.lastMessageSenderId != currentUserId
                            ChatRoomRow(room, avatarPhoto = peerAvatarPhoto(room), isPinned = true, hasUnread = hasUnread, onClick = { onSelectChat(room) }, onTogglePin = { onTogglePinChat(room.id) })
                        }
                    }

                    items(
                        items = regular,
                        key = { it.id },
                        contentType = { "chat" }
                    ) { room ->
                        val hasUnread = room.lastMessageSenderId.isNotBlank() && room.lastMessageSenderId != currentUserId
                        ChatRoomRow(room, avatarPhoto = peerAvatarPhoto(room), isPinned = false, hasUnread = hasUnread, onClick = { onSelectChat(room) }, onTogglePin = { onTogglePinChat(room.id) })
                    }
                }
            }

            // Discover Public Channels
            val myChatIds = (chatsState as? UiState.Success)?.data?.map { it.id }?.toSet() ?: emptySet()
            val channels = (publicChannelsState as? UiState.Success)?.data
                ?.filter { !myChatIds.contains(it.id) }
                ?: emptyList()
            if (channels.isNotEmpty()) {
                item {
                    Text(
                        text = "SALURAN KOMUNITAS TERBUKA",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 6.dp)
                            .semantics { heading() }
                    )
                }
                items(
                    items = channels,
                    key = { "pub_${it.id}" },
                    contentType = { "public_channel" }
                ) { ch ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .iosGlassSurface(16)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = "Channel", tint = IosCyan)
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = ch.title,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    IxztVerifiedAndRoleBadges(
                                        verified = ch.verified,
                                        badgeType = ch.verifiedBadgeType,
                                        compact = true
                                    )
                                }
                                Text("${ch.memberUids.size} anggota", color = palette.textSecondary, fontSize = 12.sp)
                            }
                        }
                        Button(
                            onClick = { onJoinChannel(ch.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Gabung", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        ChatLockPinDialog(
            uid = currentUserId,
            onSensitiveSurfaceChange = onSensitiveSurfaceChange,
            onSuccess = {
                onUnlockLockedFolder(true)
                showPinDialog = false
            },
            onPinConfigured = onPinConfigured,
            onDismiss = { showPinDialog = false }
        )
    }

    if (showNewChatSheet) {
        NewChatAndDirectoryDialog(
            currentUserId = currentUserId,
            userPrivate = userPrivate,
            directory = (directoryState as? UiState.Success)?.data ?: emptyList(),
            canCreateChannel = appConfig.channelCreateEnabled || isPermanentDeveloper,
            isPermanentDeveloper = isPermanentDeveloper,
            onDismiss = { showNewChatSheet = false },
            onStartPeerChat = {
                onStartChatWithPeer(it)
                showNewChatSheet = false
            },
            onCreateGroupOrChannel = { title, isChan, members, desc, handle, isPublic, adminOnly, verified, emoji ->
                onCreateGroupOrChannel(title, isChan, members, desc, handle, isPublic, adminOnly, verified, emoji)
                showNewChatSheet = false
            }
        )
    }

    if (showMyQrDialog) {
        var linkInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMyQrDialog = false },
            containerColor = palette.surface1,
            title = { Text("Kartu Profil & QR iXZT", color = palette.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    XztQrCodeCard(
                        xztId = userPrivate?.xztId ?: "XZT-0000",
                        username = userPrivate?.username ?: "ixzt_user",
                        displayName = userPrivate?.displayName ?: "iXZT User",
                        avatarEmoji = userPrivate?.avatarEmoji ?: "⚡",
                        avatarPhotoBase64 = userPrivate?.avatarPhotoBase64 ?: "",
                        bannerPhotoBase64 = userPrivate?.bannerPhotoBase64 ?: "",
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = linkInput,
                        onValueChange = { linkInput = it },
                        label = { Text("Buka link profil teman (ixzt.app/u/@...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (linkInput.isNotBlank()) {
                        Button(
                            onClick = {
                                val target = linkInput.trim()
                                showMyQrDialog = false
                                onOpenProfileLink(target)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Buka Tautan Profil")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMyQrDialog = false }) { Text("Tutup", color = palette.accent) }
            }
        )
    }
}

@Composable
private fun ChatRoomRow(
    room: ChatRoom,
    avatarPhoto: String = "",
    isPinned: Boolean,
    hasUnread: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit
) {
    val palette = LocalIxztPalette.current
    val isAi = room.chatType == ChatType.AI_SPACE.name
    val timeText = remember(room.lastMessageAt) {
        formatClockTime(room.lastMessageAt?.toDate())
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isAi) {
                Image(
                    painter = painterResource(id = R.drawable.img_ai_avatar),
                    contentDescription = "Avatar @ai",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, IosVioletNeon, CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(palette.surface2)
                        .border(0.6.dp, palette.glassBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IxztAvatarView(
                        avatarPhotoBase64 = avatarPhoto,
                        avatarEmoji = room.avatarEmoji.ifBlank { "💬" },
                        sizeDp = 54.dp,
                        fontSizeSp = 24.sp
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = room.title,
                            color = palette.textPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        IxztVerifiedAndRoleBadges(
                            verified = room.verified,
                            badgeType = room.verifiedBadgeType,
                            compact = true
                        )
                        if (room.systemGroup) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.accent.copy(alpha = 0.2f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text("Resmi", color = palette.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (room.locked) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Terkunci", tint = IosAmber, modifier = Modifier.size(13.dp))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (hasUnread) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                            )
                        }
                        Text(text = timeText, color = if (hasUnread) palette.accent else palette.textSecondary, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = room.lastMessageText.ifBlank { "Ketuk untuk mulai mengobrol" },
                        color = if (room.typingUids.isNotEmpty()) IosEmerald else palette.textSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.minimumInteractiveComponentSize().size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pin Chat",
                            tint = if (isPinned) palette.accent else palette.textSecondary.copy(alpha = 0.45f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = 82.dp, end = 16.dp),
            thickness = 0.5.dp,
            color = palette.glassBorder
        )
    }
}

@Composable
private fun NewChatAndDirectoryDialog(
    currentUserId: String,
    userPrivate: UserPrivate?,
    directory: List<PublicProfile>,
    canCreateChannel: Boolean = true,
    isPermanentDeveloper: Boolean = false,
    onDismiss: () -> Unit,
    onStartPeerChat: (PublicProfile) -> Unit,
    onCreateGroupOrChannel: (
        title: String,
        isChannel: Boolean,
        members: List<String>,
        description: String,
        channelHandle: String,
        publicChannel: Boolean,
        onlyAdminsCanPost: Boolean,
        verified: Boolean,
        avatarEmoji: String
    ) -> Unit
) {
    val palette = LocalIxztPalette.current
    var mode by remember { mutableStateOf("FIND") } // FIND, GROUP, CHANNEL
    var query by remember { mutableStateOf("") }
    var groupTitle by remember { mutableStateOf("") }
    var groupDescription by remember { mutableStateOf("") }
    var channelHandle by remember { mutableStateOf("") }
    var isPublicChannel by remember { mutableStateOf(true) }
    var onlyAdminsCanPost by remember { mutableStateOf(false) }
    var verifiedBadge by remember { mutableStateOf(false) }
    var avatarEmoji by remember { mutableStateOf("👥") }
    var selectedMemberIds by remember { mutableStateOf<List<String>>(emptyList()) }

    val cleanQ = query.trim().removePrefix("@")
    val peers = directory.filter {
        it.userId != currentUserId &&
            (cleanQ.isBlank() ||
                it.username.contains(cleanQ, ignoreCase = true) ||
                it.xztId.contains(cleanQ, ignoreCase = true) ||
                it.displayName.contains(cleanQ, ignoreCase = true))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface1,
        title = { Text("Obrolan, Grup & Channel Baru", color = palette.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val tabs = buildList {
                    add("FIND" to "Cari @ID")
                    add("GROUP" to "New Group")
                    if (canCreateChannel) add("CHANNEL" to "New Channel")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tabs.forEach { (id, lbl) ->
                        val active = mode == id
                        Box(
                            modifier = Modifier
                                .semantics { selected = active }
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) palette.accent else palette.surface2)
                                .clickable {
                                    mode = id
                                    avatarEmoji = if (id == "CHANNEL") "📢" else "👥"
                                    onlyAdminsCanPost = id == "CHANNEL"
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(lbl, color = if (active) Color.White else palette.textSecondary, fontSize = 12.sp)
                        }
                    }
                }

                if (mode == "FIND") {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Cari @username atau XZT-ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (peers.isEmpty()) {
                        Text(
                            text = "Belum ada pengguna lain yang cocok. Pengguna baru dengan akun Google lain akan muncul di direktori ini.",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    } else {
                        peers.take(6).forEach { peer ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surface2)
                                    .clickable { onStartPeerChat(peer) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(peer.displayName, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                                        IxztVerifiedAndRoleBadges(
                                            verified = peer.verified,
                                            badgeType = peer.verifiedBadgeType,
                                            isDevVisible = peer.developer && peer.developerModeActive,
                                            compact = true,
                                            vipGranted = peer.vipGranted,
                                            customFlair = peer.customFlair
                                        )
                                    }
                                    Text("@${peer.username} • ${peer.xztId}", color = palette.accent, fontSize = 11.sp)
                                }
                                Icon(Icons.Rounded.PersonAdd, contentDescription = "Mulai Chat", tint = palette.accent)
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("👥", "📢", "⚡", "🎮", "🚀", "🎧").forEach { em ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (avatarEmoji == em) palette.accent.copy(alpha = 0.25f) else palette.surface2)
                                    .clickable { avatarEmoji = em }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(em, fontSize = 16.sp)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = groupTitle,
                        onValueChange = { groupTitle = it },
                        label = { Text(if (mode == "CHANNEL") "Nama Channel" else "Nama Grup Chat") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (mode == "CHANNEL") {
                        OutlinedTextField(
                            value = channelHandle,
                            onValueChange = { channelHandle = it.lowercase().removePrefix("@").replace(Regex("[^a-z0-9._]"), "") },
                            label = { Text("@handle Unik Channel") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = groupDescription,
                        onValueChange = { groupDescription = it },
                        label = { Text("Deskripsi (Opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (mode == "CHANNEL") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Channel Publik (Dapat Dicari)", color = palette.textPrimary, fontSize = 12.sp)
                            IosSwitch(checked = isPublicChannel, onCheckedChange = { isPublicChannel = it })
                        }
                        if (isPermanentDeveloper) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Badge Terverifikasi", color = palette.textPrimary, fontSize = 12.sp)
                                IosSwitch(checked = verifiedBadge, onCheckedChange = { verifiedBadge = it })
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Hanya Admin Boleh Kirim Pesan", color = palette.textPrimary, fontSize = 12.sp)
                            IosSwitch(checked = onlyAdminsCanPost, onCheckedChange = { onlyAdminsCanPost = it })
                        }
                    }
                    if (peers.isNotEmpty()) {
                        Text("Pilih anggota (${selectedMemberIds.size}):", color = palette.textSecondary, fontSize = 12.sp)
                        peers.take(4).forEach { peer ->
                            val checked = selectedMemberIds.contains(peer.userId)
                            val isSavedContact = userPrivate?.contactUids?.contains(peer.userId) == true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (checked) palette.accent.copy(alpha = 0.2f) else palette.surface2)
                                    .clickable {
                                        selectedMemberIds = if (checked) selectedMemberIds - peer.userId else selectedMemberIds + peer.userId
                                    }
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${peer.displayName} (@${peer.username})${if (isSavedContact) " ★" else ""}",
                                    color = palette.textPrimary,
                                    fontSize = 12.sp
                                )
                                if (checked) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (mode != "FIND") {
                Button(
                    onClick = {
                        if (groupTitle.isNotBlank()) {
                            onCreateGroupOrChannel(
                                groupTitle,
                                mode == "CHANNEL",
                                selectedMemberIds,
                                groupDescription,
                                channelHandle,
                                if (mode == "CHANNEL") isPublicChannel else false,
                                onlyAdminsCanPost,
                                verifiedBadge,
                                avatarEmoji
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Icon(if (mode == "CHANNEL") Icons.Rounded.Campaign else Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (mode == "CHANNEL") "Buat Channel" else "Buat Grup")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup", color = palette.textSecondary) }
        }
    )
}
