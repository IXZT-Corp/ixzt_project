package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.encodeImageUriForChat
import com.example.core.SearchDebouncer
import com.example.model.AppConfig
import com.example.model.ChatRoom
import com.example.model.ChatType
import com.example.model.IxztCatalog
import com.example.model.PublicProfile
import com.example.model.StoryPost
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.ui.components.GlobalTickerBanner
import com.example.ui.components.IosSwitch
import com.example.ui.components.iosCircularGlass
import com.example.ui.components.iosGlassSurface
import com.example.ui.components.updates.BoostShareStatusDialog
import com.example.ui.components.updates.ChannelListSection
import com.example.ui.components.updates.StatusSectionRow
import com.example.ui.components.updates.StatusViewerModal
import com.example.ui.components.updates.storyFontFamily
import com.example.ui.components.updates.storyPresetBrush
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.LocalIxztPalette
import com.example.ui.theme.LocalIxztStrings
import kotlinx.coroutines.launch

@Composable
fun UpdatesScreen(
    currentUserId: String,
    userPrivate: UserPrivate?,
    storiesState: UiState<List<StoryPost>>,
    chatsState: UiState<List<ChatRoom>>,
    publicChannelsState: UiState<List<ChatRoom>>,
    directory: List<PublicProfile>,
    appConfig: AppConfig = AppConfig(),
    isPermanentDeveloper: Boolean = false,
    initialStoryIndex: Int?,
    onSetInitialStoryIndex: (Int?) -> Unit,
    onMarkStoryViewed: (String) -> Unit,
    onCreateStory: (caption: String, musicTitle: String, musicArtist: String, preset: String, imageBase64: String, fontStyle: String) -> Unit,
    onBoostStory: (StoryPost) -> Unit,
    onDeleteStory: (String) -> Unit,
    onReplyStory: (StoryPost, String) -> Unit,
    onOpenChannel: (ChatRoom) -> Unit,
    onJoinChannel: (String) -> Unit,
    onCreateChannel: (title: String, handle: String, description: String, publicChannel: Boolean, verified: Boolean, emoji: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalIxztPalette.current
    val strings = LocalIxztStrings.current

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var debouncedSearchQuery by remember { mutableStateOf("") }
    val updatesSearchDebouncer = SearchDebouncer.create(
        scope = scope,
        delayMs = 300,
        onQuery = { debouncedSearchQuery = it }
    )
    var showQuickMenu by remember { mutableStateOf(false) }
    var showMyStatusScreen by remember { mutableStateOf(false) }
    var showTextStoryCreator by remember { mutableStateOf(false) }
    var showMediaStoryCreator by remember { mutableStateOf(false) }
    var preloadedMediaBase64 by remember { mutableStateOf("") }
    var showBoostDialog by remember { mutableStateOf(false) }
    var showCreateChannelDialog by remember { mutableStateOf(false) }

    val canCreateStory = appConfig.storyCreateEnabled || isPermanentDeveloper

    fun guardStoryCreate(action: () -> Unit) {
        if (canCreateStory) {
            action()
        } else {
            Toast.makeText(context, "Pembuatan Story sedang dinonaktifkan sementara oleh Developer.", Toast.LENGTH_SHORT).show()
        }
    }

    val directPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = encodeImageUriForChat(context, uri, hdOriginal = false)
                if (res != null) {
                    preloadedMediaBase64 = res.base64
                    showMediaStoryCreator = true
                }
            }
        }
    }

    val allStories = (storiesState as? UiState.Success)?.data ?: emptyList()
    val filteredStories = remember(allStories, debouncedSearchQuery) {
        if (debouncedSearchQuery.isBlank()) allStories
        else allStories.filter {
            it.authorName.contains(debouncedSearchQuery, ignoreCase = true) ||
                it.caption.contains(debouncedSearchQuery, ignoreCase = true)
        }
    }

    val allMyChats = (chatsState as? UiState.Success)?.data ?: emptyList()
    val myChannels = remember(allMyChats, debouncedSearchQuery) {
        allMyChats.filter { ch ->
            ch.chatType == ChatType.CHANNEL.name && (
                debouncedSearchQuery.isBlank() ||
                    ch.title.contains(debouncedSearchQuery, ignoreCase = true) ||
                    ch.channelHandle.contains(debouncedSearchQuery, ignoreCase = true)
                )
        }
    }
    val myChatIds = remember(allMyChats) { allMyChats.map { it.id }.toSet() }
    val exploreChannels = remember(publicChannelsState, myChatIds, debouncedSearchQuery) {
        ((publicChannelsState as? UiState.Success)?.data ?: emptyList()).filter { ch ->
            !myChatIds.contains(ch.id) && (
                debouncedSearchQuery.isBlank() ||
                    ch.title.contains(debouncedSearchQuery, ignoreCase = true) ||
                    ch.channelHandle.contains(debouncedSearchQuery, ignoreCase = true)
                )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header Updates matching Mockup 3: top-right circular glass Search & MoreHoriz, then large title
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showSearchBar = !showSearchBar },
                        modifier = Modifier
                            .testTag("updates_search_button")
                            .minimumInteractiveComponentSize()
                            .iosCircularGlass(38.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Cari Updates", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Box {
                        IconButton(
                            onClick = { showQuickMenu = true },
                            modifier = Modifier
                                .testTag("updates_add_menu_button")
                                .minimumInteractiveComponentSize()
                                .iosCircularGlass(38.dp)
                        ) {
                            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Aksi Cepat", tint = palette.textPrimary, modifier = Modifier.size(19.dp))
                        }
                        DropdownMenu(
                            expanded = showQuickMenu,
                            onDismissRequest = { showQuickMenu = false },
                            containerColor = palette.surface1
                        ) {
                            DropdownMenuItem(
                                text = { Text("Kelola Status Saya", color = palette.textPrimary) },
                                onClick = {
                                    showQuickMenu = false
                                    showMyStatusScreen = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Buat Status Teks", color = palette.textPrimary) },
                                onClick = {
                                    showQuickMenu = false
                                    guardStoryCreate { showTextStoryCreator = true }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Buat Status Foto / Media", color = palette.textPrimary) },
                                onClick = {
                                    showQuickMenu = false
                                    guardStoryCreate {
                                        directPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                }
                            )
                            val canCreateChannel = appConfig.channelCreateEnabled || isPermanentDeveloper
                            if (canCreateChannel) {
                                DropdownMenuItem(
                                    text = { Text("Buat Channel Baru", color = palette.textPrimary) },
                                    onClick = {
                                        showQuickMenu = false
                                        showCreateChannelDialog = true
                                    }
                                )
                            }
                        }
                    }
                }

                Text(
                    text = strings.updatesTitle,
                    color = palette.textPrimary,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                    modifier = Modifier.semantics { heading() }
                )
            }

            AnimatedVisibility(visible = showSearchBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .iosGlassSurface(16)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it; updatesSearchDebouncer.submit(it) },
                        singleLine = true,
                        cursorBrush = SolidColor(palette.accent),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (searchQuery.isEmpty()) {
                                    Text("Cari status teman atau @channel...", color = palette.textSecondary, fontSize = 13.sp)
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            GlobalTickerBanner(text = appConfig.globalTickerText)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "status_cards_section", contentType = "status_row") {
                    StatusSectionRow(
                        currentUserId = currentUserId,
                        userPrivate = userPrivate,
                        stories = filteredStories,
                        onAddStatusClick = { guardStoryCreate { showTextStoryCreator = true } },
                        onOpenMyStatus = { showMyStatusScreen = true },
                        onOpenStoryAt = { idx -> onSetInitialStoryIndex(idx) },
                        onBoostOrShareClick = { showBoostDialog = true }
                    )
                }

                item(key = "channels_list_section", contentType = "channels") {
                    ChannelListSection(
                        currentUserId = currentUserId,
                        myChannels = myChannels,
                        exploreChannels = exploreChannels,
                        pinnedChatIds = userPrivate?.pinnedChatIds ?: emptyList(),
                        officialPinnedChannelId = appConfig.officialPinnedChannelId,
                        channelCreateEnabled = appConfig.channelCreateEnabled || isPermanentDeveloper,
                        onOpenChannel = onOpenChannel,
                        onJoinChannel = onJoinChannel,
                        onOpenCreateChannel = { showCreateChannelDialog = true }
                    )
                }
            }
        }

        // Green-rimmed dark glass compose FAB + compact camera button above bottom pill bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .testTag("fab_camera_status")
                    .minimumInteractiveComponentSize()
                    .iosCircularGlass(42.dp)
                    .clickable {
                        guardStoryCreate {
                            directPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = "Buat Status Foto", tint = palette.textPrimary, modifier = Modifier.size(19.dp))
            }

            Box(
                modifier = Modifier
                    .testTag("fab_text_status")
                    .minimumInteractiveComponentSize()
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF10241A))
                    .border(1.1.dp, IosEmerald.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
                    .clickable { guardStoryCreate { showTextStoryCreator = true } },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.EditNote, contentDescription = "Buat Status Teks", tint = IosEmerald, modifier = Modifier.size(25.dp))
            }
        }

        if (showMyStatusScreen) {
            val myStories = allStories.filter { it.authorUid == currentUserId }
            MyStatusScreen(
                currentUserId = currentUserId,
                userPrivate = userPrivate,
                myStories = myStories,
                directory = directory,
                onBack = { showMyStatusScreen = false },
                onViewStory = { story ->
                    val idx = filteredStories.indexOfFirst { it.id == story.id }
                    if (idx >= 0) onSetInitialStoryIndex(idx)
                },
                onBoostStory = onBoostStory,
                onDeleteStory = onDeleteStory,
                onCreateTextStatus = { guardStoryCreate { showTextStoryCreator = true } },
                onCreatePhotoStatus = {
                    guardStoryCreate {
                        directPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
            )
        }
    }

    if (initialStoryIndex != null && filteredStories.isNotEmpty()) {
        StatusViewerModal(
            stories = filteredStories,
            initialIndex = initialStoryIndex,
            currentUserId = currentUserId,
            directory = directory,
            onMarkViewed = onMarkStoryViewed,
            onReplyStatus = onReplyStory,
            onBoostStatus = onBoostStory,
            onClose = { onSetInitialStoryIndex(null) }
        )
    }

    if (showBoostDialog) {
        val myStories = allStories.filter { it.authorUid == currentUserId }
        BoostShareStatusDialog(
            myStories = myStories,
            onBoostStory = onBoostStory,
            onShareHighlight = { s ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("iXZT Status", "Status iXZT oleh @${userPrivate?.username ?: "user"}: ${s.caption}"))
                Toast.makeText(context, "Highlight status disalin ke clipboard!", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showBoostDialog = false }
        )
    }

    if (showTextStoryCreator || showMediaStoryCreator) {
        CreateStatusModal(
            initialImageBase64 = if (showMediaStoryCreator) preloadedMediaBase64 else "",
            onDismiss = {
                showTextStoryCreator = false
                showMediaStoryCreator = false
                preloadedMediaBase64 = ""
            },
            onPublish = { cap, mTitle, mArtist, preset, b64, fontStyle ->
                onCreateStory(cap, mTitle, mArtist, preset, b64, fontStyle)
                showTextStoryCreator = false
                showMediaStoryCreator = false
                preloadedMediaBase64 = ""
            }
        )
    }

    if (showCreateChannelDialog) {
        CreateChannelQuickDialog(
            isPermanentDeveloper = isPermanentDeveloper,
            onDismiss = { showCreateChannelDialog = false },
            onCreate = { title, handle, desc, isPub, verified, emoji ->
                onCreateChannel(title, handle, desc, isPub, verified, emoji)
                showCreateChannelDialog = false
            }
        )
    }
}

@Composable
private fun CreateStatusModal(
    initialImageBase64: String,
    onDismiss: () -> Unit,
    onPublish: (caption: String, musicTitle: String, musicArtist: String, preset: String, imageBase64: String, fontStyle: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalIxztPalette.current
    var caption by remember { mutableStateOf("") }
    var selectedTrack by remember { mutableStateOf(IxztCatalog.musicTracks.first()) }
    var selectedPreset by remember { mutableStateOf("VIOLET_GLASS") }
    var selectedFont by remember { mutableStateOf("DISPLAY") }
    var imageBase64 by remember { mutableStateOf(initialImageBase64) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = encodeImageUriForChat(context, uri, hdOriginal = false)
                if (res != null) imageBase64 = res.base64
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface1,
        title = { Text(if (imageBase64.isNotBlank()) "Status Foto & Musik" else "Status Teks iOS 17", color = palette.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Tulis teks status...") },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = storyFontFamily(selectedFont)),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Gaya Font:", color = palette.textSecondary, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DISPLAY" to "Modern", "SERIF" to "Serif", "MONO" to "Mono", "CURSIVE" to "Script").forEach { (id, lbl) ->
                        val active = selectedFont == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) palette.accent else palette.surface2)
                                .clickable { selectedFont = id }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(lbl, color = if (active) Color.White else palette.textPrimary, fontSize = 11.sp)
                        }
                    }
                }
                Text("Warna Latar:", color = palette.textSecondary, fontSize = 11.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("VIOLET_GLASS", "AURORA_BLUE", "SUNSET_NEON", "EMERALD_GLOW", "OLED_MINIMAL").forEach { preset ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(storyPresetBrush(preset))
                                .border(if (selectedPreset == preset) 2.dp else 0.dp, Color.White, CircleShape)
                                .clickable { selectedPreset = preset }
                        )
                    }
                }
                Text("Musik Latar:", color = palette.textSecondary, fontSize = 11.sp)
                IxztCatalog.musicTracks.take(3).forEach { track ->
                    val chosen = selectedTrack == track
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (chosen) palette.accent.copy(alpha = 0.22f) else palette.surface2)
                            .clickable { selectedTrack = track }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${track.title} • ${track.artist}", color = palette.textPrimary, fontSize = 12.sp)
                        Text(track.bpmLabel, color = palette.accent, fontSize = 11.sp)
                    }
                }
                TextButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (imageBase64.isBlank()) "Pilih Foto dari Galeri" else "Foto Terpasang ✓")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onPublish(
                        caption.ifBlank { "iXZT Status ✨" },
                        selectedTrack.title,
                        selectedTrack.artist,
                        selectedPreset,
                        imageBase64,
                        selectedFont
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) {
                Text("Publikasikan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun CreateChannelQuickDialog(
    isPermanentDeveloper: Boolean = false,
    onDismiss: () -> Unit,
    onCreate: (title: String, handle: String, description: String, publicChannel: Boolean, verified: Boolean, emoji: String) -> Unit
) {
    val palette = LocalIxztPalette.current
    var title by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(true) }
    var verified by remember { mutableStateOf(false) }
    var emoji by remember { mutableStateOf("📢") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface1,
        title = { Text("Buat Channel Siaran", color = palette.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("📢", "⚡", "🎬", "📰", "🎮", "🎵").forEach { em ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (emoji == em) palette.accent.copy(alpha = 0.25f) else palette.surface2)
                                .clickable { emoji = em }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(em, fontSize = 16.sp)
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nama Channel") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it.lowercase().removePrefix("@").replace(Regex("[^a-z0-9._]"), "") },
                    label = { Text("@handle Unik") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi Channel") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Channel Publik", color = palette.textPrimary, fontSize = 12.sp)
                    IosSwitch(checked = isPublic, onCheckedChange = { isPublic = it })
                }
                if (isPermanentDeveloper) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Lencana Verifikasi", color = palette.textPrimary, fontSize = 12.sp)
                        IosSwitch(checked = verified, onCheckedChange = { verified = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        title.ifBlank { "iXZT Broadcast" },
                        handle,
                        description,
                        isPublic,
                        verified,
                        emoji
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) {
                Text("Buat Channel")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
