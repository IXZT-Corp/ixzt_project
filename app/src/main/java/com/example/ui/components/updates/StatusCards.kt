package com.example.ui.components.updates

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.rememberCachedBase64Bitmap
import com.example.model.PublicProfile
import com.example.model.StoryPost
import com.example.model.UserPrivate
import com.example.ui.components.IxztAvatarView
import com.example.ui.components.IxztVerifiedAndRoleBadges
import com.example.ui.components.iosGlassSurface
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosPink
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette
import com.example.ui.theme.LocalIxztStrings
import kotlinx.coroutines.delay

@Composable
fun StatusSectionRow(
    currentUserId: String,
    userPrivate: UserPrivate?,
    stories: List<StoryPost>,
    directory: List<PublicProfile> = emptyList(),
    onAddStatusClick: () -> Unit,
    onOpenMyStatus: () -> Unit,
    onOpenStoryAt: (Int) -> Unit,
    onBoostOrShareClick: () -> Unit
) {
    val palette = LocalIxztPalette.current
    val strings = LocalIxztStrings.current
    val myStoriesCount = remember(stories, currentUserId) { stories.count { it.authorUid == currentUserId } }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Status",
                color = palette.textPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surface1)
                    .border(0.6.dp, palette.glassBorder, RoundedCornerShape(999.dp))
                    .clickable { onOpenMyStatus() }
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (myStoriesCount > 0) "Status Saya ($myStoriesCount) ›" else "Kelola Status ›",
                    color = palette.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 1: "Add status" matching Mockup 3
            item(key = "add_status_card", contentType = "add_status") {
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(148.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(palette.surface1, palette.surface2.copy(alpha = 0.72f))
                            )
                        )
                        .border(
                            width = 0.7.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.05f))
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { onAddStatusClick() }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(modifier = Modifier.padding(top = 4.dp)) {
                            IxztAvatarView(
                                avatarPhotoBase64 = userPrivate?.avatarPhotoBase64.orEmpty(),
                                avatarEmoji = userPrivate?.avatarEmoji?.ifBlank { "⚡" } ?: "⚡",
                                sizeDp = 48.dp,
                                fontSizeSp = 22.sp
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(19.dp)
                                    .clip(CircleShape)
                                    .background(IosEmerald)
                                    .border(1.8.dp, palette.surface1, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                // No label here: the card's "Tambah Status" text below is merged
                                // into the same clickable node — a label here would be read twice
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.11f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                        }

                        Text(
                            text = strings.addStatus,
                            color = palette.textPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Friend & Self Story Cards
            itemsIndexed(
                items = stories,
                key = { _, s -> s.id },
                contentType = { _, s -> if (s.globalDevStatus) "dev_story" else "story" }
            ) { index, story ->
                val isViewed = story.viewerUids.contains(currentUserId)
                val bmp = rememberCachedBase64Bitmap(story.imageBase64)
                val cardShape = RoundedCornerShape(18.dp)
                val borderBrush = when {
                    story.globalDevStatus -> Brush.linearGradient(listOf(IosVioletNeon, IosCyan, IosVioletNeon))
                    story.boosted -> Brush.linearGradient(listOf(IosAmber, IosAmber.copy(alpha = 0.5f)))
                    else -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.05f)))
                }
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(148.dp)
                        .clip(cardShape)
                        .background(
                            if (story.globalDevStatus) Brush.verticalGradient(listOf(Color(0xFF141126), Color(0xFF0A0A12)))
                            else storyPresetBrush(story.backgroundPreset)
                        )
                        .border(
                            width = if (story.globalDevStatus) 1.7.dp else if (story.boosted) 1.3.dp else 0.7.dp,
                            brush = borderBrush,
                            shape = cardShape
                        )
                        .clickable { onOpenStoryAt(index) }
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = story.caption,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.25f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.78f)
                                        )
                                    )
                                )
                        )
                    } else if (!story.globalDevStatus) {
                        Text(
                            text = story.caption,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = storyFontFamily(story.fontStyle),
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(top = 28.dp, start = 8.dp, end = 8.dp)
                        )
                    }

                    // Top-centered avatar with blue or neon unread ring
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .size(if (story.globalDevStatus) 50.dp else 40.dp)
                            .clip(CircleShape)
                            .border(
                                width = 2.dp,
                                brush = when {
                                    story.globalDevStatus -> Brush.linearGradient(listOf(IosVioletNeon, IosCyan))
                                    isViewed -> Brush.linearGradient(listOf(palette.surface3, palette.surface3))
                                    else -> Brush.linearGradient(listOf(IosBlue, IosCyan))
                                },
                                shape = CircleShape
                            )
                            .padding(2.5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF14151B)),
                        contentAlignment = Alignment.Center
                    ) {
                        IxztAvatarView(
                            avatarPhotoBase64 = directory.firstOrNull { it.userId == story.authorUid }
                                ?.avatarPhotoBase64.orEmpty(),
                            avatarEmoji = story.authorAvatarEmoji.ifBlank { "✨" },
                            sizeDp = if (story.globalDevStatus) 45.dp else 35.dp,
                            fontSizeSp = if (story.globalDevStatus) 22.sp else 17.sp
                        )
                    }

                    if (story.boosted && !story.globalDevStatus) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .clip(CircleShape)
                                .background(IosAmber)
                                .padding(3.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = "Boosted", tint = Color.Black, modifier = Modifier.size(10.dp))
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 8.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = if (story.authorUid == currentUserId) "Status Saya" else story.authorName,
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            lineHeight = 13.5.sp,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        IxztVerifiedAndRoleBadges(
                            verified = story.authorVerified,
                            badgeType = story.authorVerifiedBadgeType,
                            isDevVisible = false,
                            compact = true
                        )
                    }
                }
            }
        }

        // Wide dark-glass pill button: Boost Status (emerald accent matching Mockup 3)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(palette.surface1)
                .border(
                    width = 0.7.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f))
                    ),
                    shape = RoundedCornerShape(999.dp)
                )
                .clickable { onBoostOrShareClick() }
                .padding(horizontal = 16.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = IosEmerald, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
            Text(
                text = strings.boostShareStatus,
                color = IosEmerald,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun StatusViewerModal(
    stories: List<StoryPost>,
    initialIndex: Int,
    currentUserId: String,
    directory: List<PublicProfile>,
    onMarkViewed: (String) -> Unit,
    onReplyStatus: (StoryPost, String) -> Unit,
    onBoostStatus: (StoryPost) -> Unit,
    onClose: () -> Unit
) {
    if (stories.isEmpty()) return
    var currentIndex by remember(initialIndex) { mutableIntStateOf(initialIndex.coerceIn(0, stories.lastIndex)) }
    val story = stories.getOrElse(currentIndex) { stories.first() }
    var progress by remember(story.id) { mutableFloatStateOf(0f) }
    var isPaused by remember { mutableStateOf(false) }
    var showViewersSheet by remember { mutableStateOf(false) }
    var replyText by remember(story.id) { mutableStateOf("") }
    val palette = LocalIxztPalette.current

    LaunchedEffect(story.id) {
        if (!story.viewerUids.contains(currentUserId)) {
            onMarkViewed(story.id)
        }
    }

    LaunchedEffect(story.id, isPaused, showViewersSheet) {
        while (progress < 1f) {
            delay(50L)
            if (!isPaused && !showViewersSheet && replyText.isBlank()) {
                progress += 0.0085f
            }
        }
        if (currentIndex < stories.lastIndex) {
            currentIndex += 1
            progress = 0f
        } else {
            onClose()
        }
    }

    val bmp = rememberCachedBase64Bitmap(story.imageBase64)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(storyPresetBrush(story.backgroundPreset))
                .pointerInput(currentIndex, stories.size) {
                    detectTapGestures(
                        onPress = {
                            isPaused = true
                            tryAwaitRelease()
                            isPaused = false
                        },
                        onTap = { offset ->
                            if (offset.x < size.width * 0.35f) {
                                if (currentIndex > 0) {
                                    currentIndex -= 1
                                    progress = 0f
                                } else {
                                    progress = 0f
                                }
                            } else {
                                if (currentIndex < stories.lastIndex) {
                                    currentIndex += 1
                                    progress = 0f
                                } else {
                                    onClose()
                                }
                            }
                        }
                    )
                }
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = story.caption,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
            }

            // Progress bars + Author header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    stories.forEachIndexed { idx, _ ->
                        val barFraction = when {
                            idx < currentIndex -> 1f
                            idx == currentIndex -> progress.coerceIn(0f, 1f)
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.3f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(barFraction)
                                    .background(Color.White)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            IxztAvatarView(
                                avatarPhotoBase64 = directory.firstOrNull { it.userId == story.authorUid }
                                    ?.avatarPhotoBase64.orEmpty(),
                                avatarEmoji = story.authorAvatarEmoji.ifBlank { "✨" },
                                sizeDp = 38.dp,
                                fontSizeSp = 20.sp
                            )
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(story.authorName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                IxztVerifiedAndRoleBadges(
                                    verified = story.authorVerified,
                                    badgeType = story.authorVerifiedBadgeType,
                                    isDevVisible = story.authorDevVisible,
                                    compact = true
                                )
                                if (story.boosted) {
                                    Icon(Icons.Rounded.Bolt, contentDescription = "Boosted", tint = IosAmber, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                text = if (isPaused) "Dijeda (tahan)" else "Tahan untuk jeda • Tap kiri/kanan",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (story.authorUid == currentUserId) {
                            IconButton(
                                onClick = { onBoostStatus(story) },
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = "Boost", tint = if (story.boosted) IosAmber else Color.White)
                            }
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White)
                        }
                    }
                }
            }

            // Center Typography Caption
            if (story.caption.isNotBlank()) {
                Text(
                    text = story.caption,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    fontFamily = storyFontFamily(story.fontStyle),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 28.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (bmp != null) Color.Black.copy(alpha = 0.35f) else Color.Transparent)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // Bottom Music + Viewers + Reply Status Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (story.musicTitle.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = IosCyan, modifier = Modifier.size(16.dp))
                        Text("${story.musicTitle} — ${story.musicArtist}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.Black.copy(alpha = 0.58f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                            .clickable { showViewersSheet = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = "Penonton", tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("${story.viewerUids.size}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.Black.copy(alpha = 0.58f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = replyText,
                            onValueChange = { replyText = it },
                            singleLine = true,
                            cursorBrush = SolidColor(Color.White),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (replyText.isEmpty()) {
                                        Text("Balas status ${story.authorName}...", color = Color.White.copy(alpha = 0.68f), fontSize = 13.sp)
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (replyText.isNotBlank()) {
                                onReplyStatus(story, replyText)
                                replyText = ""
                            }
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Kirim Balasan", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showViewersSheet) {
        AlertDialog(
            onDismissRequest = { showViewersSheet = false },
            containerColor = palette.surface1,
            title = { Text("Penonton Status (${story.viewerUids.size})", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (story.viewerUids.isEmpty()) {
                        Text("Belum ada yang melihat status ini.", color = palette.textSecondary, fontSize = 13.sp)
                    } else {
                        story.viewerUids.forEach { uid ->
                            val profile = directory.firstOrNull { it.userId == uid }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.surface2)
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IxztAvatarView(
                                    avatarPhotoBase64 = profile?.avatarPhotoBase64.orEmpty(),
                                    avatarEmoji = profile?.avatarEmoji?.ifBlank { "⚡" } ?: "👀",
                                    sizeDp = 30.dp,
                                    fontSizeSp = 15.sp
                                )
                                Column {
                                    Text(
                                        text = if (uid == currentUserId) "Anda" else (profile?.displayName ?: "Pengguna ${uid.take(6)}"),
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    if (profile != null) {
                                        Text("@${profile.username}", color = palette.accent, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showViewersSheet = false }) { Text("Tutup", color = palette.accent) }
            }
        )
    }
}

@Composable
fun BoostShareStatusDialog(
    myStories: List<StoryPost>,
    onBoostStory: (StoryPost) -> Unit,
    onShareHighlight: (StoryPost) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalIxztPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface1,
        title = { Text("Boost & Bagikan Status", color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (myStories.isEmpty()) {
                    Text(
                        text = "Anda belum memiliki status aktif. Buat status teks atau foto terlebih dahulu untuk menyorotnya!",
                        color = palette.textSecondary,
                        fontSize = 13.sp
                    )
                } else {
                    myStories.forEach { s ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .iosGlassSurface(14)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(s.caption.ifBlank { "Status Visual" }, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 2)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onBoostStory(s) },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (s.boosted) IosAmber else palette.accent),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (s.boosted) "Boost Aktif" else "Boost Status", fontSize = 12.sp)
                                }
                                TextButton(onClick = { onShareHighlight(s) }) {
                                    Text("Salin Link", color = palette.accent, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Selesai", color = palette.accent) }
        }
    )
}

fun storyPresetBrush(preset: String): Brush = when (preset) {
    "AURORA_BLUE" -> Brush.linearGradient(listOf(Color(0xFF0051D5), Color(0xFF0EA5E9), Color(0xFF0A0A0F)))
    "SUNSET_NEON" -> Brush.linearGradient(listOf(IosPink, IosVioletNeon, Color(0xFF1E1B4B)))
    "EMERALD_GLOW" -> Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF0D9488), Color(0xFF09090B)))
    "OLED_MINIMAL" -> Brush.linearGradient(listOf(Color(0xFF18181B), Color(0xFF000000)))
    else -> Brush.linearGradient(listOf(IosVioletNeon, Color(0xFF2563EB), Color(0xFF09090B)))
}

fun storyFontFamily(style: String): FontFamily = when (style) {
    "SERIF" -> FontFamily.Serif
    "MONO" -> FontFamily.Monospace
    "CURSIVE" -> FontFamily.Cursive
    else -> FontFamily.SansSerif
}
