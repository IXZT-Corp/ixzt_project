package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CallSession
import com.example.model.DynamicIslandEvent
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette
import kotlinx.coroutines.delay

@Composable
fun DynamicIslandPill(
    event: DynamicIslandEvent,
    activeCall: CallSession?,
    ghostMode: Boolean,
    onTapCall: () -> Unit,
    onTapCycleSpeed: () -> Unit,
    onTapBannerChat: (String) -> Unit,
    onQuickReply: (chatId: String, replyText: String) -> Unit = { _, _ -> },
    onToggleVnPlayPause: () -> Unit = {},
    onPinBanner: (Boolean) -> Unit = {},
    onEndCall: () -> Unit = {},
    speakerOn: Boolean = false,
    onToggleSpeaker: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalIxztPalette.current
    val pulseTransition = rememberInfiniteTransition(label = "island_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val wavePhase by pulseTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(480, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_phase"
    )

    var callElapsedSec by remember(activeCall?.id) { mutableIntStateOf(0) }
    LaunchedEffect(activeCall?.id) {
        if (activeCall == null) {
            callElapsedSec = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(1000L)
            callElapsedSec++
        }
    }

    var replyExpanded by remember(event) { mutableStateOf(false) }
    var quickReplyText by remember(event) { mutableStateOf("") }

    LaunchedEffect(replyExpanded) {
        onPinBanner(replyExpanded)
    }

    val effectiveEvent = when {
        activeCall != null -> DynamicIslandEvent.ActiveCall(
            peerName = activeCall.callerName,
            callType = activeCall.callType,
            elapsedSec = callElapsedSec
        )
        else -> event
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 6.dp, bottom = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        val pillShape = RoundedCornerShape(26.dp)
        Box(
            modifier = Modifier
                .testTag("dynamic_island_pill")
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                .widthIn(min = 132.dp, max = 368.dp)
                .clip(pillShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF09090B), Color(0xFF141418))
                    )
                )
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.06f)
                        )
                    ),
                    shape = pillShape
                )
                .clickable(enabled = effectiveEvent !is DynamicIslandEvent.Idle && !replyExpanded) {
                    when (effectiveEvent) {
                        is DynamicIslandEvent.ActiveCall -> onTapCall()
                        is DynamicIslandEvent.PlayingVoiceNote -> onTapCycleSpeed()
                        is DynamicIslandEvent.IncomingBanner -> {
                            if (effectiveEvent.chatId.isNotBlank()) onTapBannerChat(effectiveEvent.chatId)
                        }
                        else -> {}
                    }
                }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = effectiveEvent,
                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                label = "island_content"
            ) { state ->
                when (state) {
                    is DynamicIslandEvent.Idle -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (ghostMode) IosVioletNeon else IosEmerald)
                            )
                            Text(
                                text = if (ghostMode) "iXZT • Ghost" else "iXZT",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.4.sp
                            )
                            Icon(
                                imageVector = if (ghostMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Lock,
                                contentDescription = "Status keamanan",
                                tint = if (ghostMode) IosVioletNeon else Color(0xFF8E8E93),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    is DynamicIslandEvent.ActiveCall -> {
                        val mm = (state.elapsedSec / 60).toString().padStart(2, '0')
                        val ss = (state.elapsedSec % 60).toString().padStart(2, '0')
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.size(26.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = state.peerName.take(1).uppercase(),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(IosEmerald)
                                        .border(1.2.dp, Color(0xFF0A0A0C), CircleShape)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.peerName,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${if (state.callType == "VIDEO") "Video Call" else "Voice Call"} • Active",
                                    color = Color(0xFF9E9EA6),
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    // live region on the static status only — the call timer below
                                    // ticks every second and must never be announced
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(0.55f, 0.95f, 0.65f, 0.85f).forEachIndexed { idx, base ->
                                    val mult = if (idx % 2 == 0) wavePhase else (1.3f - wavePhase)
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height((12f * base * mult).coerceIn(4f, 14f).dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color.White.copy(alpha = 0.9f))
                                    )
                                }
                            }
                            Text(
                                text = "$mm:$ss",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(IosCrimson)
                                    .clickable { onEndCall() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CallEnd,
                                    contentDescription = "Akhiri panggilan",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (speakerOn) IosEmerald else Color(0xFF28282C))
                                    .clickable { onToggleSpeaker() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (speakerOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    contentDescription = "Speaker",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    is DynamicIslandEvent.PlayingVoiceNote -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent.copy(alpha = 0.24f))
                                    .clickable { onToggleVnPlayPause() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (state.isPaused) "Putar" else "Jeda",
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "VN: ${state.title}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 135.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.accent.copy(alpha = 0.25f))
                                    .clickable { onTapCycleSpeed() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${state.speed}x",
                                    color = palette.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    is DynamicIslandEvent.LiveStatus -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (state.recording) Icons.Rounded.Mic else Icons.Rounded.GraphicEq,
                                contentDescription = "Aktivitas langsung",
                                tint = if (state.recording) IosCrimson else palette.accent,
                                modifier = Modifier
                                    .size(16.dp)
                                    .scale(pulseScale)
                            )
                            Text(
                                text = state.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }
                    }

                    is DynamicIslandEvent.IncomingBanner -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = state.sender.take(1).uppercase(),
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .semantics { liveRegion = LiveRegionMode.Polite }
                                ) {
                                    Text(
                                        text = state.sender,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = state.preview,
                                        color = Color(0xFFB0B0B8),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (state.chatId.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.accent.copy(alpha = 0.22f))
                                            .clickable { replyExpanded = !replyExpanded }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (replyExpanded) "Tutup" else "Balas",
                                            color = palette.accent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = replyExpanded && state.chatId.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF1F1F24))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BasicTextField(
                                        value = quickReplyText,
                                        onValueChange = { quickReplyText = it },
                                        singleLine = true,
                                        cursorBrush = SolidColor(palette.accent),
                                        textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White, fontSize = 12.sp),
                                        decorationBox = { inner ->
                                            Box(modifier = Modifier.fillMaxWidth()) {
                                                if (quickReplyText.isEmpty()) {
                                                    Text("Balas cepat...", color = Color(0xFF8E8E93), fontSize = 12.sp)
                                                }
                                                inner()
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent)
                                            .clickable {
                                                if (quickReplyText.isNotBlank()) {
                                                    onQuickReply(state.chatId, quickReplyText)
                                                    quickReplyText = ""
                                                    replyExpanded = false
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Kirim Balasan Cepat",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .clickable { replyExpanded = false },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Batal",
                                            tint = Color(0xFF8E8E93),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is DynamicIslandEvent.CloudSync -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = state.message,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }
                    }
                }
            }
        }
    }
}
