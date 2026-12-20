package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.core.performIosHaptic
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.IxztCatalog
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette

@Composable
fun ChatComposerBar(
    chat: ChatRoom,
    currentUserId: String,
    draftText: String,
    onDraftChange: (String) -> Unit,
    replyTarget: ChatMessage?,
    editingTarget: ChatMessage?,
    isRecordingVn: Boolean,
    isRecordingPaused: Boolean,
    isRecordingLocked: Boolean,
    recordingSeconds: Int,
    recordingWaveform: List<Long>,
    onClearReplyOrEdit: () -> Unit,
    onSendText: () -> Unit,
    onSendSticker: (emoji: String, label: String) -> Unit,
    onSendPhoto: (uri: Uri, hdOriginal: Boolean, viewOnce: Boolean, caption: String) -> Unit,
    onSendVideo: (uri: Uri, viewOnce: Boolean, hdOriginal: Boolean, caption: String) -> Unit,
    onSendDocument: (uri: Uri) -> Unit,
    onSendLocation: (lat: Double, lng: Double, label: String, liveMinutes: Int) -> Unit,
    onSendPoll: (question: String, options: List<String>) -> Unit,
    onStartVoiceRecording: () -> Unit,
    onTogglePauseVn: () -> Unit,
    onLockVn: () -> Unit,
    onCancelVn: () -> Unit,
    onSendVn: () -> Unit,
    onScheduleMessage: (delayMinutes: Int) -> Unit,
    onPermissionDenied: (String) -> Unit,
    viewOnceEnabled: Boolean = true,
    aiAssistantEnabled: Boolean = true,
    mediaUploadEnabled: Boolean = true,
    slowModeSeconds: Long = 0L,
    communityVerifiedOnlyBlocked: Boolean = false
) {
    val context = LocalContext.current
    val palette = LocalIxztPalette.current
    var showAttachTray by remember { mutableStateOf(false) }
    var showStickerTray by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var pendingHd by remember { mutableStateOf(true) }
    var pendingViewOnce by remember { mutableStateOf(false) }
    LaunchedEffect(viewOnceEnabled) {
        if (!viewOnceEnabled && pendingViewOnce) {
            pendingViewOnce = false
        }
    }
    var pendingMediaPreview by remember { mutableStateOf<Pair<Uri, Boolean>?>(null) }
    var showLocationPicker by remember { mutableStateOf(false) }

    val canPost = !chat.onlyAdminsCanPost ||
        chat.ownerId == currentUserId ||
        chat.adminUids.contains(currentUserId) ||
        chat.moderatorUids.contains(currentUserId)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingMediaPreview = uri to false
            showAttachTray = false
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingMediaPreview = uri to true
            showAttachTray = false
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onSendDocument(uri)
            showAttachTray = false
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            performIosHaptic(context)
            onStartVoiceRecording()
        } else {
            onPermissionDenied("Izin mikrofon diperlukan untuk merekam Voice Note.")
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        showLocationPicker = true
        showAttachTray = false
        if (!granted) {
            onPermissionDenied("Menggunakan pin lokasi default karena izin lokasi tidak diberikan.")
        }
    }

    if (!canPost || communityVerifiedOnlyBlocked) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.glassSurface.copy(alpha = 0.94f))
                .border(0.5.dp, palette.glassBorder)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (communityVerifiedOnlyBlocked) {
                    "Grup iXZT komunitas saat ini hanya untuk akun terverifikasi (centang biru)."
                } else {
                    "Hanya Pemilik & Admin yang dapat memposting siaran"
                },
                color = palette.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.background.copy(alpha = 0.94f))
            .border(0.5.dp, palette.glassBorder)
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        if (slowModeSeconds > 0L) {
            Text(
                text = "⏱️ Mode Pelan aktif: jeda ${slowModeSeconds}s antar pesan",
                color = IosAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
        // Reply or Edit Banner
        AnimatedVisibility(visible = replyTarget != null || editingTarget != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface2)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editingTarget != null) "Mengedit Pesan" else "Membalas ${replyTarget?.senderName ?: ""}",
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = editingTarget?.text ?: replyTarget?.text ?: replyTarget?.mediaTitle ?: "",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onClearReplyOrEdit, modifier = Modifier.minimumInteractiveComponentSize().size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Batal", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Attachment Tray (HD / View Once / Document / Schedule / @ai)
        AnimatedVisibility(visible = showAttachTray) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .iosGlassSurface(16)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToggleBadgeChip(
                        active = pendingHd,
                        icon = Icons.Rounded.Hd,
                        label = "Original HD",
                        activeColor = IosCyan,
                        onClick = { pendingHd = !pendingHd }
                    )
                    if (viewOnceEnabled) {
                        ToggleBadgeChip(
                            active = pendingViewOnce,
                            icon = Icons.Rounded.LocalFireDepartment,
                            label = "Sekali Lihat",
                            activeColor = IosAmber,
                            onClick = { pendingViewOnce = !pendingViewOnce }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AttachActionTile(Icons.Rounded.Image, IosCyan, "Foto HD") {
                        if (mediaUploadEnabled) {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        } else {
                            onPermissionDenied("Unggah media & dokumen sedang dikunci sementara oleh Developer.")
                        }
                    }
                    AttachActionTile(Icons.Rounded.Videocam, palette.accentSecondary, "Video") {
                        if (mediaUploadEnabled) {
                            videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        } else {
                            onPermissionDenied("Unggah media & dokumen sedang dikunci sementara oleh Developer.")
                        }
                    }
                    AttachActionTile(Icons.Rounded.AttachFile, palette.accent, "APK/PDF/File") {
                        if (mediaUploadEnabled) {
                            documentPickerLauncher.launch(arrayOf("*/*"))
                        } else {
                            onPermissionDenied("Unggah media & dokumen sedang dikunci sementara oleh Developer.")
                        }
                    }
                    AttachActionTile(Icons.Rounded.LocationOn, com.example.ui.theme.IosEmerald, "Lokasi Live") {
                        val hasFine = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasFine || hasCoarse) {
                            showLocationPicker = true
                            showAttachTray = false
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                    AttachActionTile(Icons.Rounded.Poll, IosAmber, "Polling") {
                        showPollDialog = true
                        showAttachTray = false
                    }
                    AttachActionTile(Icons.Rounded.Schedule, IosAmber, "Jadwalkan") {
                        showScheduleDialog = true
                        showAttachTray = false
                    }
                    if (aiAssistantEnabled) {
                        AttachActionTile(Icons.Rounded.AutoAwesome, IosVioletNeon, "@ai Rangkum") {
                            onDraftChange("@ai Rangkum percakapan terbaru secara ringkas")
                            showAttachTray = false
                        }
                    }
                }
            }
        }

        // Sticker Picker Tray
        AnimatedVisibility(visible = showStickerTray) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .iosGlassSurface(16)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IxztCatalog.stickers.forEach { stk ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSendSticker(stk.emoji, stk.label)
                                showStickerTray = false
                            }
                            .padding(6.dp)
                    ) {
                        Text(stk.emoji, fontSize = 30.sp)
                        Text(stk.label, color = palette.textSecondary, fontSize = 10.sp)
                    }
                }
            }
        }

        if (isRecordingVn) {
            // Live Voice Note Recorder Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.surface2)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onCancelVn, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Batal VN", tint = IosCrimson, modifier = Modifier.size(20.dp))
                }
                Text(
                    text = "${recordingSeconds / 60}:${(recordingSeconds % 60).toString().padStart(2, '0')}",
                    color = IosCrimson,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Row(
                    modifier = Modifier.weight(1f).height(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    recordingWaveform.takeLast(20).forEach { amp ->
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(((amp.coerceIn(10, 100) / 100f) * 20f).dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(palette.accent)
                        )
                    }
                }
                IconButton(onClick = onTogglePauseVn, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
                    Icon(
                        imageVector = if (isRecordingPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = "Jeda atau Lanjutkan Rekaman",
                        tint = palette.textPrimary
                    )
                }
                if (!isRecordingLocked) {
                    IconButton(onClick = onLockVn, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Kunci rekaman", tint = IosAmber, modifier = Modifier.size(18.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable { onSendVn() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Kirim VN", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        } else {
            // Standard iMessage / Mockup 4 Composer Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        showAttachTray = !showAttachTray
                        showStickerTray = false
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (showAttachTray) Icons.Rounded.Close else Icons.Rounded.Add,
                        contentDescription = "Lampiran",
                        tint = palette.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.surface1)
                        .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = draftText,
                        onValueChange = onDraftChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                        cursorBrush = SolidColor(palette.accent),
                        maxLines = 4,
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (draftText.isEmpty()) {
                                    Text(
                                        text = if (aiAssistantEnabled) "Pesan iXZT (@ai...)" else "Pesan iXZT...",
                                        color = palette.textSecondary,
                                        fontSize = 14.sp
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .testTag("message_input")
                            .weight(1f)
                    )
                    IconButton(
                        onClick = {
                            showStickerTray = !showStickerTray
                            showAttachTray = false
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEmotions,
                            contentDescription = "Stiker & Emoji",
                            tint = if (showStickerTray) palette.accent else palette.accent.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                AnimatedContent(
                    targetState = draftText.isBlank(),
                    transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(100)) },
                    label = "composer_trailing_action"
                ) { emptyDraft ->
                    if (emptyDraft) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        performIosHaptic(context)
                                        onStartVoiceRecording()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                modifier = Modifier
                                    .testTag("record_vn_button")
                                    .minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    Icons.Rounded.Mic,
                                    contentDescription = "Rekam Voice Note",
                                    tint = palette.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (mediaUploadEnabled) {
                                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    } else {
                                        onPermissionDenied("Unggah media & dokumen sedang dikunci sementara oleh Developer.")
                                    }
                                },
                                modifier = Modifier
                                    .testTag("composer_camera_button")
                                    .minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    Icons.Rounded.PhotoCamera,
                                    contentDescription = "Kirim Foto",
                                    tint = palette.accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = onSendText,
                            modifier = Modifier
                                .testTag("send_message_button")
                                .minimumInteractiveComponentSize()
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Kirim",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showScheduleDialog) {
        var delayMin by remember { mutableIntStateOf(5) }
        AlertDialog(
            onDismissRequest = { showScheduleDialog = false },
            containerColor = palette.surface1,
            title = { Text("Jadwalkan Pesan", color = palette.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (draftText.isBlank()) "Tulis pesan di kolom chat terlebih dahulu, atau kirim pengingat default." else "Pesan: \"$draftText\"",
                        color = palette.textSecondary,
                        fontSize = 13.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "1 mnt", 5 to "5 mnt", 15 to "15 mnt", 60 to "1 jam").forEach { (mins, lbl) ->
                            val selected = delayMin == mins
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) palette.accent else palette.surface2)
                                    .clickable { delayMin = mins }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, color = if (selected) Color.White else palette.textPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onScheduleMessage(delayMin)
                        showScheduleDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text("Jadwalkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showScheduleDialog = false }) {
                    Text("Batal", color = palette.textSecondary)
                }
            }
        )
    }

    if (showPollDialog) {
        var question by remember { mutableStateOf("") }
        var opt1 by remember { mutableStateOf("") }
        var opt2 by remember { mutableStateOf("") }
        var opt3 by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPollDialog = false },
            containerColor = palette.surface1,
            title = { Text("Buat Polling Live", color = palette.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = { Text("Pertanyaan Polling") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = opt1,
                        onValueChange = { opt1 = it },
                        label = { Text("Pilihan 1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = opt2,
                        onValueChange = { opt2 = it },
                        label = { Text("Pilihan 2") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = opt3,
                        onValueChange = { opt3 = it },
                        label = { Text("Pilihan 3 (Opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSendPoll(question, listOf(opt1, opt2, opt3))
                        showPollDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text("Kirim Polling")
                }
            },
                    dismissButton = {
                TextButton(onClick = { showPollDialog = false }) {
                    Text("Batal", color = palette.textSecondary)
                }
            }
        )
    }

    pendingMediaPreview?.let { (mediaUri, isVideo) ->
        MediaPreviewSendModal(
            uri = mediaUri,
            isVideo = isVideo,
            initialHd = pendingHd,
            initialViewOnce = pendingViewOnce && viewOnceEnabled,
            viewOnceEnabled = viewOnceEnabled,
            onDismiss = { pendingMediaPreview = null },
            onConfirmSend = { hd, viewOnce, caption ->
                if (isVideo) {
                    onSendVideo(mediaUri, viewOnce, hd, caption)
                } else {
                    onSendPhoto(mediaUri, hd, viewOnce, caption)
                }
                pendingMediaPreview = null
            }
        )
    }

    if (showLocationPicker) {
        LocationPickerModal(
            onDismiss = { showLocationPicker = false },
            onSendLocation = { lat, lng, label, liveMinutes ->
                onSendLocation(lat, lng, label, liveMinutes)
                showLocationPicker = false
            }
        )
    }
}

@Composable
private fun ToggleBadgeChip(
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    activeColor: Color,
    onClick: () -> Unit
) {
    val palette = LocalIxztPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) activeColor.copy(alpha = 0.22f) else palette.surface2)
            .border(0.7.dp, if (active) activeColor else palette.glassBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) activeColor else palette.textSecondary, modifier = Modifier.size(15.dp))
        Text(label, color = if (active) activeColor else palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AttachActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalIxztPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface2)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = palette.textPrimary, fontSize = 11.sp)
    }
}
