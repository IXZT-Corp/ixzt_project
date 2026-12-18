package com.example.ui.components.updates

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatClockTime
import com.example.model.ChatRoom
import com.example.ui.components.IxztVerifiedAndRoleBadges
import com.example.ui.components.iosCircularGlass
import com.example.ui.components.iosGlassSurface
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.LocalIxztPalette
import com.example.ui.theme.LocalIxztStrings

@Composable
fun ChannelListSection(
    currentUserId: String,
    myChannels: List<ChatRoom>,
    exploreChannels: List<ChatRoom>,
    pinnedChatIds: List<String>,
    officialPinnedChannelId: String = "",
    channelCreateEnabled: Boolean = true,
    onOpenChannel: (ChatRoom) -> Unit,
    onJoinChannel: (String) -> Unit,
    onOpenCreateChannel: () -> Unit
) {
    val sortedMyChannels = remember(myChannels, officialPinnedChannelId) {
        myChannels.sortedWith(
            compareByDescending<ChatRoom> { it.forcePinned || it.id == officialPinnedChannelId }
                .thenByDescending { it.boostScore }
        )
    }
    val sortedExploreChannels = remember(exploreChannels, officialPinnedChannelId) {
        exploreChannels.sortedWith(
            compareByDescending<ChatRoom> { it.forcePinned || it.id == officialPinnedChannelId }
                .thenByDescending { it.boostScore }
        )
    }
    val palette = LocalIxztPalette.current
    val strings = LocalIxztStrings.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.channelsHeader,
                color = palette.textPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            if (channelCreateEnabled) {
                IconButton(
                    onClick = { onOpenCreateChannel() },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .iosCircularGlass(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Explore,
                        contentDescription = strings.exploreCreateChannel,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (sortedMyChannels.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .iosGlassSurface(18)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Belum ada Channel diikuti", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text("Buat channel siaran pribadi atau ikuti saluran publik di bawah.", color = palette.textSecondary, fontSize = 12.sp)
            }
        } else {
            sortedMyChannels.forEachIndexed { idx, ch ->
                val isPinned = pinnedChatIds.contains(ch.id) || ch.forcePinned || ch.id == officialPinnedChannelId
                val hasUnread = ch.lastMessageSenderId.isNotBlank() && ch.lastMessageSenderId != currentUserId
                val isMineLast = ch.lastMessageSenderId == currentUserId
                val timeText = remember(ch.lastMessageAt) {
                    formatClockTime(ch.lastMessageAt?.toDate())
                }
                val preview = ch.lastMessageText.ifBlank { ch.description.ifBlank { "@${ch.channelHandle}" } }
                val mediaIcon = when {
                    preview.contains("Foto") -> Icons.Rounded.Image
                    preview.contains("Video") -> Icons.Rounded.Videocam
                    preview.contains("Stiker") -> Icons.Rounded.AutoAwesome
                    preview.contains("Polling") -> Icons.Rounded.Poll
                    preview.contains("Voice") -> Icons.Rounded.Mic
                    preview.contains("http") || preview.contains("ixzt.app") -> Icons.Rounded.Link
                    else -> null
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenChannel(ch) }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.surface2)
                            .border(0.6.dp, palette.glassBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(ch.avatarEmoji.ifBlank { "📢" }, fontSize = 21.sp)
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = ch.title,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IxztVerifiedAndRoleBadges(
                                    verified = ch.verified,
                                    badgeType = ch.verifiedBadgeType,
                                    compact = true
                                )
                            }
                            Text(
                                text = timeText,
                                color = if (hasUnread) palette.accent else palette.textSecondary,
                                fontSize = 11.5.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isMineLast) {
                                    Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = IosEmerald, modifier = Modifier.size(14.dp))
                                } else if (mediaIcon != null) {
                                    Icon(mediaIcon, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                                }
                                Text(
                                    text = preview,
                                    color = palette.textSecondary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (hasUnread) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(palette.accent)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("1", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (isPinned) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = palette.textSecondary.copy(alpha = 0.7f), modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                }
                if (idx < sortedMyChannels.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 76.dp, end = 16.dp),
                        thickness = 0.5.dp,
                        color = palette.glassBorder
                    )
                }
            }
        }

        if (sortedExploreChannels.isNotEmpty()) {
            Text(
                text = "TEMUKAN CHANNEL PUBLIK",
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 8.dp)
            )
            sortedExploreChannels.forEach { ch ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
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
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(palette.surface2),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(ch.avatarEmoji.ifBlank { "📢" }, fontSize = 20.sp)
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(ch.title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                IxztVerifiedAndRoleBadges(
                                    verified = ch.verified,
                                    badgeType = ch.verifiedBadgeType,
                                    compact = true
                                )
                            }
                            Text(
                                text = "@${ch.channelHandle.ifBlank { "channel" }} • ${ch.memberUids.size} pengikut",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Button(
                        onClick = { onJoinChannel(ch.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text("Follow", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
