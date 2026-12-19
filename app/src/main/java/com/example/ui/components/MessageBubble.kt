package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.LocalFireDepartment
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatClockTime
import com.example.core.formatFileSize
import com.example.core.performIosHaptic
import com.example.core.rememberCachedBase64Bitmap
import com.example.model.BubbleStyle
import com.example.model.ChatMessage
import com.example.model.MessageType
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette
import kotlin.math.roundToInt

private fun iMessageBubbleShape(
    isMine: Boolean,
    hasTail: Boolean,
    cornerPx: Float,
    tailPx: Float
): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val r = cornerPx.coerceAtMost(minOf(w, h) / 2f)
    if (!hasTail) {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = 0f, top = 0f, right = w, bottom = h,
                radiusX = r, radiusY = r
            )
        )
    } else if (isMine) {
        val bw = (w - tailPx).coerceAtLeast(r * 2f)
        moveTo(r, 0f)
        lineTo(bw - r, 0f)
        quadraticTo(bw, 0f, bw, r)
        lineTo(bw, h - r)
        quadraticTo(bw, h, w, h)
        quadraticTo(bw - tailPx * 0.4f, h, bw - r, h)
        lineTo(r, h)
        quadraticTo(0f, h, 0f, h - r)
        lineTo(0f, r)
        quadraticTo(0f, 0f, r, 0f)
        close()
    } else {
        val left = tailPx
        moveTo(left + r, 0f)
        lineTo(w - r, 0f)
        quadraticTo(w, 0f, w, r)
        lineTo(w, h - r)
        quadraticTo(w, h, w - r, h)
        lineTo(left + r, h)
        quadraticTo(left + tailPx * 0.4f, h, 0f, h)
        quadraticTo(left, h, left, h - r)
        lineTo(left, r)
        quadraticTo(left, 0f, left + r, 0f)
        close()
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun MessageBubbleRow(
    message: ChatMessage,
    currentUserId: String,
    isChannel: Boolean,
    isLastInGroup: Boolean,
    bubbleStyle: BubbleStyle,
    cornerRadiusDp: Int,
    isPlayingVn: Boolean,
    playbackSpeed: Float,
    translatedText: String?,
    onSwipeReply: (ChatMessage) -> Unit,
    onLongPress: (ChatMessage) -> Unit,
    onTapQuote: (String) -> Unit,
    onTapPlayVn: (ChatMessage) -> Unit,
    onCycleSpeed: () -> Unit,
    onOpenViewOnce: (ChatMessage) -> Unit,
    onOpenImagePreview: (ChatMessage) -> Unit,
    onVotePoll: (ChatMessage, Int) -> Unit,
    customBubbleAccentHex: String = "",
    modifier: Modifier = Modifier
) {
    if (message.deletedForAll) return

    val context = LocalContext.current
    val palette = LocalIxztPalette.current
    val density = LocalDensity.current
    val isMine = message.authorUid == currentUserId && message.senderType != "AI"
    val isAi = message.senderType == "AI"

    val customMineColor = remember(customBubbleAccentHex) {
        if (customBubbleAccentHex.isBlank()) null
        else runCatching { Color(android.graphics.Color.parseColor(customBubbleAccentHex)) }.getOrNull()
    }
    val effectiveAccent = customMineColor ?: palette.accent

    var dragOffsetPx by remember(message.id) { mutableFloatStateOf(0f) }
    var triggeredHaptic by remember(message.id) { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = spring(stiffness = 500f),
        label = "swipe_reply"
    )
    val replyThresholdPx = with(density) { 58.dp.toPx() }

    val cornerPx = with(density) { cornerRadiusDp.dp.toPx() }
    val tailPx = with(density) { 7.dp.toPx() }
    val bubbleShape = remember(isMine, isLastInGroup, cornerPx, tailPx) {
        iMessageBubbleShape(isMine, isLastInGroup, cornerPx, tailPx)
    }

    val timeLabel = remember(message.createdAt) {
        formatClockTime(message.createdAt?.toDate())
    }

    val reactionCounts = remember(message.reactionEntries) {
        message.reactionEntries
            .mapNotNull { entry -> entry.substringAfter(':', "").takeIf { it.isNotBlank() } }
            .groupingBy { it }
            .eachCount()
    }

    val bubbleBrush = when {
        isAi -> Brush.linearGradient(
            listOf(Color(0xFF1D1B38), Color(0xFF281F4A))
        )
        isMine && bubbleStyle == BubbleStyle.GRADIENT -> Brush.linearGradient(
            listOf(effectiveAccent, palette.accentSecondary)
        )
        isMine && bubbleStyle == BubbleStyle.GLASS -> Brush.verticalGradient(
            listOf(effectiveAccent.copy(alpha = 0.72f), effectiveAccent.copy(alpha = 0.52f))
        )
        isMine -> Brush.linearGradient(listOf(effectiveAccent, effectiveAccent))
        else -> Brush.linearGradient(listOf(palette.incomingBubble, palette.incomingBubble))
    }

    val textColor = when {
        isMine || isAi -> Color.White
        else -> palette.incomingBubbleText
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = 10.dp,
                vertical = if (isLastInGroup) 5.dp else 1.5.dp
            )
    ) {
        if (animatedOffset > 14f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(palette.surface2),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                    contentDescription = "Balas pesan",
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        val next = (dragOffsetPx + delta).coerceIn(0f, replyThresholdPx * 1.4f)
                        dragOffsetPx = next
                        if (next >= replyThresholdPx && triggeredHaptic == 0f) {
                            triggeredHaptic = 1f
                            performIosHaptic(context)
                        }
                    },
                    onDragStopped = {
                        if (dragOffsetPx >= replyThresholdPx) {
                            onSwipeReply(message)
                        }
                        dragOffsetPx = 0f
                        triggeredHaptic = 0f
                    }
                ),
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
        ) {
            if (!isMine) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(start = 10.dp, bottom = 2.dp)
                ) {
                    if (isAi) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "AI Assistant",
                            tint = IosVioletNeon,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = message.senderName,
                        color = if (isAi) IosVioletNeon else palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .widthIn(max = 296.dp)
                    .clip(bubbleShape)
                    .background(bubbleBrush)
                    .then(
                        Modifier.border(
                            0.65.dp,
                            if (isAi) {
                                Brush.verticalGradient(listOf(IosVioletNeon.copy(alpha = 0.65f), IosVioletNeon.copy(alpha = 0.25f)))
                            } else if (bubbleStyle == BubbleStyle.GLASS || !isMine) {
                                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f)))
                            } else {
                                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.Transparent))
                            },
                            bubbleShape
                        )
                    )
                    .combinedClickable(
                        onClick = {
                            when (MessageType.fromRaw(message.messageType)) {
                                MessageType.IMAGE, MessageType.VIDEO -> {
                                    if (message.viewOnce) {
                                        val isOpened = message.viewOnceOpened ||
                                            (message.authorUid != currentUserId && message.viewedByUids.contains(currentUserId))
                                        if (!isOpened) onOpenViewOnce(message)
                                    } else {
                                        onOpenImagePreview(message)
                                    }
                                }
                                MessageType.VOICE_NOTE -> onTapPlayVn(message)
                                else -> {}
                            }
                        },
                        onLongClick = {
                            performIosHaptic(context, strong = true)
                            onLongPress(message)
                        }
                    )
                    .padding(
                        start = if (!isMine && isLastInGroup) 17.dp else 12.dp,
                        end = if (isMine && isLastInGroup) 17.dp else 12.dp,
                        top = 8.dp,
                        bottom = 7.dp
                    )
            ) {
                Column {
                    if (message.pinned) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(bottom = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Disematkan",
                                tint = IosAmber,
                                modifier = Modifier.size(11.dp)
                            )
                            Text("Disematkan", color = IosAmber, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (message.replyToPreview.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 5.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = if (isMine) 0.22f else 0.14f))
                                .clickable {
                                    if (message.replyToMessageId.isNotBlank()) {
                                        onTapQuote(message.replyToMessageId)
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (isMine) Color.White else palette.accent)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Column {
                                Text(
                                    text = message.replyToSender.ifBlank { "Balasan" },
                                    color = if (isMine) Color.White.copy(alpha = 0.9f) else palette.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Text(
                                    text = message.replyToPreview,
                                    color = textColor.copy(alpha = 0.78f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    when (MessageType.fromRaw(message.messageType)) {
                        MessageType.STICKER -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = message.text, fontSize = 52.sp)
                                if (message.mediaTitle.isNotBlank()) {
                                    Text(
                                        text = message.mediaTitle,
                                        color = textColor.copy(alpha = 0.75f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        MessageType.VOICE_NOTE -> {
                            VoiceNoteContent(
                                message = message,
                                isMine = isMine,
                                textColor = textColor,
                                isPlaying = isPlayingVn,
                                playbackSpeed = playbackSpeed,
                                onTogglePlay = { onTapPlayVn(message) },
                                onCycleSpeed = onCycleSpeed
                            )
                        }

                        MessageType.IMAGE -> {
                            val opened = message.viewOnce && (
                                message.viewOnceOpened ||
                                    (message.authorUid != currentUserId && message.viewedByUids.contains(currentUserId))
                                )
                            if (message.viewOnce) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.25f))
                                            .border(
                                                width = 1.4.dp,
                                                color = if (opened) textColor.copy(alpha = 0.35f) else IosAmber,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (opened) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Terbuka",
                                                tint = textColor.copy(alpha = 0.65f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "1",
                                                color = IosAmber,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = if (opened) "Opened" else "Photo",
                                            color = textColor,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = if (opened) "Terbuka (1) • Terkunci" else "Ketuk untuk melihat 1x",
                                            color = textColor.copy(alpha = 0.72f),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            } else {
                                val bmp = rememberCachedBase64Bitmap(message.mediaUrl.ifBlank { message.mediaDataBase64 })
                                if (bmp != null) {
                                    Box {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = message.mediaTitle.ifBlank { "Foto" },
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(190.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                        if (message.hdOriginal) {
                                            Row(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color.Black.copy(alpha = 0.65f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Hd,
                                                    contentDescription = "HD",
                                                    tint = IosCyan,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text("HD", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                Text(
                                    text = message.mediaTitle.ifBlank { message.text },
                                    color = textColor,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        MessageType.FILE -> {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = if (isMine) 0.22f else 0.14f))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.accent.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = "File",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = message.mediaTitle.ifBlank { message.text },
                                        color = textColor,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${message.mediaMimeOrExt.ifBlank { "FILE" }} • ${formatFileSize(message.mediaSizeBytes)}",
                                        color = textColor.copy(alpha = 0.72f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        MessageType.VIDEO -> {
                            val opened = message.viewOnce && (
                                message.viewOnceOpened ||
                                    (message.authorUid != currentUserId && message.viewedByUids.contains(currentUserId))
                                )
                            if (message.viewOnce) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.25f))
                                            .border(
                                                width = 1.4.dp,
                                                color = if (opened) textColor.copy(alpha = 0.35f) else IosAmber,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (opened) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Terbuka",
                                                tint = textColor.copy(alpha = 0.65f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "1",
                                                color = IosAmber,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = if (opened) "Opened" else "Video",
                                            color = textColor,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "${message.voiceDurationSec}s • ${if (opened) "Terbuka (1) • Terkunci" else "Ketuk lihat 1x"}",
                                            color = textColor.copy(alpha = 0.72f),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            } else {
                                val bmp = rememberCachedBase64Bitmap(message.mediaUrl.ifBlank { message.mediaDataBase64 })
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(175.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black.copy(alpha = 0.35f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = message.mediaTitle,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.65f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Video", tint = Color.White, modifier = Modifier.size(28.dp))
                                    }
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.65f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Videocam, contentDescription = null, tint = IosCyan, modifier = Modifier.size(13.dp))
                                        Text("${message.voiceDurationSec}s • ${formatFileSize(message.mediaSizeBytes)}", color = Color.White, fontSize = 10.sp)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(message.mediaTitle.ifBlank { "Video HD" }, color = textColor, fontSize = 12.sp)
                            }
                        }

                        MessageType.LOCATION -> {
                            val remainingMin = ((message.liveExpiresAtEpochMs - System.currentTimeMillis()) / 60_000L).toInt()
                            val isLiveActive = message.liveExpiresAtEpochMs > 0L && remainingMin > 0
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = if (isMine) 0.24f else 0.14f))
                                    .clickable {
                                        val uri = Uri.parse("geo:${message.locationLat},${message.locationLng}?q=${message.locationLat},${message.locationLng}(iXZT)")
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                    }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        Icons.Rounded.LocationOn,
                                        contentDescription = "Lokasi",
                                        tint = if (isLiveActive) com.example.ui.theme.IosEmerald else IosCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (isLiveActive) "Live Location" else "Lokasi Dibagikan",
                                        color = textColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    if (isLiveActive) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(com.example.ui.theme.IosEmerald.copy(alpha = 0.24f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "Live • Sisa $remainingMin mnt",
                                                color = com.example.ui.theme.IosEmerald,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = message.locationAddress.ifBlank { "${message.locationLat}, ${message.locationLng}" },
                                    color = textColor.copy(alpha = 0.85f),
                                    fontSize = 12.sp
                                )
                                Text("Ketuk untuk buka di Peta", color = IosCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        MessageType.POLL -> {
                            val totalVotes = message.pollVotes.size
                            val myVote = message.pollVotes.firstOrNull { it.startsWith("$currentUserId:") }
                                ?.substringAfter(":")?.toIntOrNull()
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Poll, contentDescription = "Polling", tint = IosAmber, modifier = Modifier.size(16.dp))
                                    Text(message.text, color = textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                message.pollOptions.forEachIndexed { idx, opt ->
                                    val optVotes = message.pollVotes.count { it.endsWith(":$idx") }
                                    val pct = if (totalVotes > 0) (optVotes * 100 / totalVotes) else 0
                                    val chosen = myVote == idx
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.Black.copy(alpha = if (chosen) 0.34f else 0.18f))
                                            .border(
                                                0.8.dp,
                                                if (chosen) IosCyan else Color.White.copy(alpha = 0.15f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onVotePoll(message, idx) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (chosen) "✓ $opt" else opt,
                                                color = textColor,
                                                fontSize = 13.sp,
                                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal
                                            )
                                            Text("$pct%", color = IosCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(Color.White.copy(alpha = 0.14f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                                                    .height(4.dp)
                                                    .background(if (chosen) IosCyan else palette.accent)
                                            )
                                        }
                                    }
                                }
                                Text("$totalVotes suara", color = textColor.copy(alpha = 0.7f), fontSize = 10.sp)
                            }
                        }

                        else -> {
                            Text(
                                text = message.text,
                                color = textColor,
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }

                    if (!translatedText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.24f))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = "Terjemahan",
                                tint = IosCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = translatedText,
                                color = textColor.copy(alpha = 0.9f),
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (message.edited) {
                            Text(
                                text = "Diedit",
                                color = textColor.copy(alpha = 0.65f),
                                fontSize = 10.sp
                            )
                        }
                        Text(
                            text = timeLabel,
                            color = textColor.copy(alpha = 0.68f),
                            fontSize = 10.sp
                        )
                        if (isChannel) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = "Views",
                                tint = textColor.copy(alpha = 0.7f),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${message.viewedByUids.size.coerceAtLeast(1)}",
                                color = textColor.copy(alpha = 0.7f),
                                fontSize = 10.sp
                            )
                        }
                        if (isMine) {
                            val isRead = message.readByUids.size > 1 || message.deliveryStatus == "READ"
                            val isDelivered = message.deliveryStatus == "DELIVERED" || isRead
                            Icon(
                                imageVector = if (isDelivered) Icons.Rounded.DoneAll else Icons.Rounded.Check,
                                contentDescription = "Status pesan",
                                tint = if (isRead) Color(0xFF7DD3FC) else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            if (reactionCounts.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.padding(top = 2.dp, start = 8.dp, end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    reactionCounts.forEach { (emoji, count) ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surface2)
                                .border(0.5.dp, palette.glassBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = emoji, fontSize = 12.sp)
                            if (count > 1) {
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(text = "$count", color = palette.textSecondary, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceNoteContent(
    message: ChatMessage,
    isMine: Boolean,
    textColor: Color,
    isPlaying: Boolean,
    playbackSpeed: Float,
    onTogglePlay: () -> Unit,
    onCycleSpeed: () -> Unit
) {
    val palette = LocalIxztPalette.current
    val wave = remember(message.voiceWaveform) {
        if (message.voiceWaveform.isNotEmpty()) message.voiceWaveform
        else listOf(22L, 45L, 76L, 38L, 84L, 62L, 40L, 90L, 52L, 34L, 66L, 48L, 28L, 58L)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (isMine) Color.White.copy(alpha = 0.22f) else palette.accent)
                .clickable { onTogglePlay() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "Putar Voice Note",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                modifier = Modifier.height(26.dp)
            ) {
                wave.take(22).forEachIndexed { idx, amp ->
                    val hDp = ((amp.coerceIn(10L, 100L) / 100f) * 22f).dp
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(hDp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (isPlaying && idx % 2 == 0) IosCyan
                                else textColor.copy(alpha = 0.85f)
                            )
                    )
                }
            }
            Text(
                text = "${message.voiceDurationSec}s • Voice Note",
                color = textColor.copy(alpha = 0.72f),
                fontSize = 10.sp
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.24f))
                .clickable { onCycleSpeed() }
                .padding(horizontal = 7.dp, vertical = 4.dp)
        ) {
            Text(
                text = "${playbackSpeed}x",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
