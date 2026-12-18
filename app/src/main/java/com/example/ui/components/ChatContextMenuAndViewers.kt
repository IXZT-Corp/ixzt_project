package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.CallEnd
import android.content.Context
import android.media.AudioManager
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.FragmentActivity
import com.example.core.BiometricHelper
import com.example.core.SecureStorage
import com.example.core.formatClockTime
import com.example.core.rememberCachedBase64Bitmap
import com.example.model.CallSession
import com.example.model.ChatMessage
import com.example.model.IxztCatalog
import com.example.model.MessageType
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.LocalIxztPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.rememberCoroutineScope

@Composable
fun MessageContextMenuOverlay(
    message: ChatMessage?,
    currentUserId: String,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onForward: () -> Unit,
    onPin: () -> Unit,
    onTranslate: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalIxztPalette.current
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.94f),
        exit = fadeOut(tween(120))
    ) {
        val msg = message ?: return@AnimatedVisibility
        val isMine = msg.authorUid == currentUserId && msg.senderType != "AI"
        val previewBg = if (isMine) palette.accent else Color(0xFF2B2B30)
        val topRim = Color.White.copy(alpha = 0.24f)
        val bottomRim = Color.White.copy(alpha = 0.06f)
        val timeText = remember(msg.createdAt) { formatClockTime(msg.createdAt?.toDate()) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 310.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {},
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.End
            ) {
                // Floating Glass Emoji Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xEE2C2C30), Color(0xE8202024))
                            )
                        )
                        .border(
                            0.75.dp,
                            Brush.verticalGradient(listOf(topRim, bottomRim)),
                            RoundedCornerShape(28.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IxztCatalog.quickEmojis.forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 23.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    onReact(emoji)
                                    onDismiss()
                                }
                                .padding(2.dp)
                        )
                    }
                }

                // Highlighted Message Bubble Preview
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(previewBg)
                        .border(0.7.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = msg.text.ifBlank { msg.mediaTitle },
                        color = Color.White,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = timeText,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 10.sp,
                        modifier = Modifier.align(Alignment.End)
                    )
                }

                // iOS 17 Frosted Action Menu Card
                Column(
                    modifier = Modifier
                        .widthIn(min = 228.dp, max = 264.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xED26262A), Color(0xEA1D1D20))
                            )
                        )
                        .border(
                            0.75.dp,
                            Brush.verticalGradient(listOf(topRim, bottomRim)),
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    ContextActionItem("Reply", Icons.AutoMirrored.Rounded.Reply, Color.White) {
                        onReply(); onDismiss()
                    }
                    ContextDivider()
                    ContextActionItem("Copy", Icons.Rounded.ContentCopy, Color.White) {
                        onCopy(); onDismiss()
                    }
                    if (isMine && MessageType.fromRaw(msg.messageType) == MessageType.TEXT) {
                        ContextDivider()
                        ContextActionItem("Edit", Icons.Rounded.Edit, Color.White) {
                            onEdit(); onDismiss()
                        }
                    }
                    ContextDivider()
                    ContextActionItem(
                        if (msg.pinned) "Unpin" else "Pin",
                        Icons.Rounded.PushPin,
                        Color.White
                    ) {
                        onPin(); onDismiss()
                    }
                    if (msg.text.isNotBlank()) {
                        ContextDivider()
                        ContextActionItem("Translate (@ai)", Icons.Rounded.Translate, palette.accent) {
                            onTranslate(); onDismiss()
                        }
                    }
                    ContextDivider()
                    ContextActionItem("Forward", Icons.AutoMirrored.Rounded.Forward, Color.White) {
                        onForward(); onDismiss()
                    }
                    if (isMine) {
                        ContextDivider()
                        ContextActionItem("Delete", Icons.Rounded.Delete, IosCrimson) {
                            onDelete(); onDismiss()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextDivider() {
    HorizontalDivider(color = Color.White.copy(alpha = 0.10f), thickness = 0.5.dp)
}

@Composable
private fun ContextActionItem(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = tint, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
fun ViewOnceAndMediaDialog(
    message: ChatMessage?,
    onViewingViewOnceChange: (Boolean) -> Unit = {},
    onClose: () -> Unit
) {
    val msg = message ?: return
    val bmp = rememberCachedBase64Bitmap(msg.mediaDataBase64)
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SecureSurfaceEffect(enabled = msg.viewOnce, onSensitiveSurfaceChange = onViewingViewOnceChange)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = msg.mediaTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(16.dp)
                )
            } else {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = IosAmber, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (msg.viewOnce) "Media Terkunci (Sudah Dibuka)" else "Media tidak tersedia",
                        color = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (msg.viewOnce) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = "Sekali lihat", tint = IosAmber, modifier = Modifier.size(16.dp))
                        Text("Sekali Lihat • Terkunci setelah ditutup", color = Color.White, fontSize = 12.sp)
                    } else {
                        Text(msg.mediaTitle.ifBlank { "Preview Media" }, color = Color.White, fontSize = 12.sp)
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun FaceTimeCallOverlay(
    call: CallSession,
    onToggleMute: () -> Unit,
    onToggleVideo: () -> Unit,
    onMinimizePip: () -> Unit,
    onEndCall: () -> Unit
) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    var speakerOn by remember(call.id) { mutableStateOf(call.callType == "VIDEO") }
    var frontCamera by remember(call.id) { mutableStateOf(true) }

    DisposableEffect(call.id, speakerOn) {
        runCatching {
            @Suppress("DEPRECATION")
            audioManager?.isSpeakerphoneOn = speakerOn
        }
        onDispose {
            runCatching {
                @Suppress("DEPRECATION")
                audioManager?.isSpeakerphoneOn = false
            }
        }
    }

    var seconds by remember(call.id) { mutableIntStateOf(0) }
    LaunchedEffect(call.id) {
        while (true) {
            delay(1000L)
            seconds++
        }
    }
    val mm = (seconds / 60).toString().padStart(2, '0')
    val ss = (seconds % 60).toString().padStart(2, '0')
    val inf = rememberInfiniteTransition(label = "call_glow")
    val glowAlpha by inf.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow"
    )

    Dialog(
        onDismissRequest = onMinimizePip,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A1628), Color(0xFF050507), Color(0xFF1A0E2E))
                    )
                )
                .statusBarsPadding()
                .padding(24.dp)
        ) {
            IconButton(
                onClick = onMinimizePip,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Minimize PiP", tint = Color.White)
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .background(IosEmerald.copy(alpha = glowAlpha * 0.35f))
                        .border(2.dp, IosEmerald.copy(alpha = glowAlpha), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = call.callerName.take(1).uppercase(),
                        color = Color.White,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = call.callerName,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "FaceTime ${call.callType} • $mm:$ss",
                    color = IosEmerald,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(10.dp))
                val camLabel = if (call.videoEnabled) {
                    if (frontCamera) "Kamera Depan HD" else "Kamera Belakang HD"
                } else "Audio Terenkripsi"
                val spkLabel = if (speakerOn) "Speaker Aktif" else "Earpiece"
                Text(
                    text = "$camLabel • $spkLabel • E2EE",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
                    .iosGlassSurface(32)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { speakerOn = !speakerOn },
                    modifier = Modifier
                        .testTag("call_speaker_button")
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (speakerOn) Color.White else Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Speaker",
                        tint = if (speakerOn) Color.Black else Color.White
                    )
                }
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .testTag("call_mute_button")
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (call.muted) Color.White else Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = if (call.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = "Mute",
                        tint = if (call.muted) Color.Black else Color.White
                    )
                }
                IconButton(
                    onClick = onToggleVideo,
                    modifier = Modifier
                        .testTag("call_video_button")
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (!call.videoEnabled) Color.White else Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = if (call.videoEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        contentDescription = "Video",
                        tint = if (!call.videoEnabled) Color.Black else Color.White
                    )
                }
                if (call.videoEnabled) {
                    IconButton(
                        onClick = { frontCamera = !frontCamera },
                        modifier = Modifier
                            .testTag("call_flip_camera_button")
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = "Flip Camera",
                            tint = Color.White
                        )
                    }
                }
                IconButton(
                    onClick = onEndCall,
                    modifier = Modifier
                        .testTag("call_end_button")
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(IosCrimson)
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "Akhiri", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun ChatLockPinDialog(
    uid: String,
    forceSetupMode: Boolean = false,
    onSensitiveSurfaceChange: (Boolean) -> Unit = {},
    onSuccess: () -> Unit,
    onPinConfigured: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalIxztPalette.current
    val coroutineScope = rememberCoroutineScope()
    var hasConfigured by remember(uid, forceSetupMode) { mutableStateOf(!forceSetupMode) }
    val isSetupMode = !hasConfigured
    val canUseBiometrics = remember(context) { BiometricHelper.canAuthenticateWithBiometrics(context) }

    LaunchedEffect(uid, forceSetupMode) {
        if (!forceSetupMode) {
            hasConfigured = SecureStorage.hasPinConfigured(context, uid)
        }
    }

    var entered by remember(uid, isSetupMode) { mutableStateOf("") }
    var errorMsg by remember(uid, isSetupMode) { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        SecureSurfaceEffect(enabled = true, onSensitiveSurfaceChange = onSensitiveSurfaceChange)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .iosGlassSurface(26)
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (isSetupMode) Icons.Rounded.Lock else Icons.Rounded.Face,
                contentDescription = if (isSetupMode) "Atur PIN" else "Biometrik",
                tint = palette.accent,
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isSetupMode) "Atur PIN Keamanan (4 Digit)" else "Keamanan iXZT Terkunci",
                color = palette.textPrimary,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                    text = when {
                    isSetupMode -> "PIN disimpan terenkripsi (PBKDF2) di perangkat"
                    canUseBiometrics -> "Masukkan PIN 4 digit atau verifikasi Biometrik"
                    else -> "Masukkan PIN 4 digit Anda untuk membuka akses"
                },
                color = palette.textSecondary,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(4) { idx ->
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (idx < entered.length) palette.accent else palette.surface3)
                    )
                }
            }

            if (errorMsg != null) {
                Spacer(Modifier.height(8.dp))
                Text(errorMsg!!, color = IosCrimson, fontSize = 12.sp)
            }

            Spacer(Modifier.height(16.dp))
            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("FaceID", "0", "DEL")
            )
            keys.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(vertical = 5.dp)
                ) {
                    row.forEach { k ->
                        val isBioKey = k == "FaceID"
                        val keyEnabled = !isBioKey || (!isSetupMode && canUseBiometrics)
                        Box(
                            modifier = Modifier
                                .testTag("pin_key_$k")
                                .minimumInteractiveComponentSize()
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(if (keyEnabled) palette.surface2 else palette.surface2.copy(alpha = 0.35f))
                                .clickable(enabled = keyEnabled) {
                                    errorMsg = null
                                    when (k) {
                                        "FaceID" -> {
                                            val activity = context as? FragmentActivity
                                            if (activity != null) {
                                                BiometricHelper.authenticate(
                                                    activity = activity,
                                                    title = "Verifikasi Biometrik iXZT",
                                                    subtitle = "Gunakan sidik jari atau wajah untuk membuka akses",
                                                    onSuccess = onSuccess,
                                                    onFallbackToPin = {
                                                        errorMsg = "Silakan masukkan PIN 4 digit Anda"
                                                    },
                                                    onError = { msg -> errorMsg = msg }
                                                )
                                            } else {
                                                errorMsg = "Biometrik tidak tersedia, gunakan PIN 4 digit"
                                            }
                                        }
                                        "DEL" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                        else -> {
                                            if (entered.length < 4) {
                                                entered += k
                                                if (entered.length == 4) {
                                                    if (isSetupMode) {
                                                        if (!isProcessing) {
                                                            isProcessing = true
                                                            coroutineScope.launch {
                                                                try {
                                                                    val ok = SecureStorage.savePin(context, uid, entered)
                                                                    if (ok) {
                                                                        onPinConfigured()
                                                                        onSuccess()
                                                                    } else {
                                                                        errorMsg = "Gagal menyimpan PIN terenkripsi"
                                                                        entered = ""
                                                                    }
                                                                } finally {
                                                                    isProcessing = false
                                                                }
                                                            }
                                                        }
                                                    } else {
                                                        if (!isProcessing) {
                                                            isProcessing = true
                                                            coroutineScope.launch {
                                                                try {
                                                                    val ok = SecureStorage.verifyPin(context, uid, entered)
                                                                    if (ok) {
                                                                        onSuccess()
                                                                    } else {
                                                                        errorMsg = "PIN salah, coba lagi"
                                                                        entered = ""
                                                                    }
                                                                } finally {
                                                                    isProcessing = false
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            when (k) {
                                "FaceID" -> Icon(
                                    imageVector = Icons.Rounded.Face,
                                    contentDescription = if (isSetupMode) "Biometrik tidak aktif saat buat PIN" else "Verifikasi Biometrik",
                                    tint = if (keyEnabled) palette.accent else palette.textSecondary.copy(alpha = 0.4f)
                                )
                                "DEL" -> Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Hapus", tint = palette.textPrimary)
                                else -> Text(k, color = palette.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
