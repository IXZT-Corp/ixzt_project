package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbDownOffAlt
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.decodeBase64ToImageBitmap
import com.example.model.ChatMessage
import com.example.model.ChatRoom
import com.example.model.MessageType
import com.example.model.PublicProfile
import com.example.model.VerifiedBadgeType
import com.example.ui.components.IosSwitch
import com.example.ui.components.IxztVerifiedAndRoleBadges
import com.example.ui.screens.settings.DevBadgeTypeSelector
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.LocalIxztPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChannelInfoScreen(
    chat: ChatRoom,
    allChats: List<ChatRoom>,
    messages: List<ChatMessage>,
    directory: List<PublicProfile>,
    currentUserId: String,
    isPermanentDeveloper: Boolean = false,
    isMuted: Boolean,
    autoTranslateEnabled: Boolean,
    onBack: () -> Unit,
    onOpenSearchInChannel: () -> Unit,
    onForwardChannelToChat: (ChatRoom, String) -> Unit,
    onToggleMute: () -> Unit,
    onToggleAutoTranslate: () -> Unit,
    onUpdateChannelDetails: (
        title: String?,
        description: String?,
        channelHandle: String?,
        publicChannel: Boolean?,
        onlyAdminsCanPost: Boolean?,
        verified: Boolean?,
        avatarEmoji: String?,
        adminUids: List<String>?,
        moderatorUids: List<String>?,
        memberUids: List<String>?,
        verifiedBadgeType: VerifiedBadgeType?
    ) -> Unit,
    onTransferOwnership: (String) -> Unit,
    onDeleteChannel: () -> Unit,
    onLeaveChannel: () -> Unit,
    onOpenMediaPreview: (ChatMessage) -> Unit,
    onReportChannel: (String) -> Unit = {},
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalIxztPalette.current
    val isOwner = chat.ownerId == currentUserId
    val isAdmin = isOwner || chat.adminUids.contains(currentUserId)
    val channelHandle = chat.channelHandle.ifBlank { chat.title.lowercase().replace(Regex("[^a-z0-9]"), "_").take(20) }
    val channelLink = "https://ixzt.app/c/@$channelHandle"

    var showTopMenu by remember { mutableStateOf(false) }
    var expandDescription by remember { mutableStateOf(false) }
    var showForwardDialog by remember { mutableStateOf(false) }
    var showMediaGalleryDialog by remember { mutableStateOf(false) }
    var showChannelSettingsDialog by remember { mutableStateOf(false) }
    var showChannelAlertsDialog by remember { mutableStateOf(false) }
    var showInsightsDialog by remember { mutableStateOf(false) }
    var showPublicPrivacyDialog by remember { mutableStateOf(false) }
    var showInviteFollowersDialog by remember { mutableStateOf(false) }
    var showInviteAdminsDialog by remember { mutableStateOf(false) }
    var showTransferOwnerDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showFollowerSearch by remember { mutableStateOf(false) }
    var followerQuery by remember { mutableStateOf("") }

    val mediaAndLinks = remember(messages) {
        messages.filter { msg ->
            !msg.deletedForAll && (
                msg.messageType == MessageType.IMAGE.name ||
                    msg.messageType == MessageType.VIDEO.name ||
                    msg.messageType == MessageType.FILE.name ||
                    msg.text.contains("http", ignoreCase = true) ||
                    msg.text.contains("ixzt.app", ignoreCase = true)
                )
        }.reversed()
    }

    val accountsReached = remember(messages, chat.memberUids) {
        val uniqueReaders = messages.flatMap { it.viewedByUids + it.readByUids }.distinct().size
        maxOf(uniqueReaders, chat.memberUids.size)
    }

    val createdDateText = remember(chat.createdAt) {
        SimpleDateFormat("M/d/yy", Locale.US).format(chat.createdAt?.toDate() ?: Date())
    }

    fun copyAndNotify(label: String, value: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "$label disalin: $value", Toast.LENGTH_SHORT).show()
    }

    fun shareChannelLink() {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Ikuti channel ${chat.title} di iXZT: $channelLink")
        }
        context.startActivity(Intent.createChooser(sendIntent, "Bagikan Channel"))
    }

    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { onBack() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = palette.textPrimary)
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.surface2),
                    contentAlignment = Alignment.Center
                ) {
                    Text(chat.avatarEmoji.ifBlank { "📢" }, fontSize = 17.sp)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = chat.title,
                    color = palette.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    IconButton(onClick = { showTopMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Opsi Channel", tint = palette.textPrimary)
                    }
                    DropdownMenu(
                        expanded = showTopMenu,
                        onDismissRequest = { showTopMenu = false },
                        containerColor = palette.surface1
                    ) {
                        DropdownMenuItem(
                            text = { Text("Salin Tautan Channel", color = palette.textPrimary) },
                            onClick = { showTopMenu = false; copyAndNotify("Tautan Channel", channelLink) }
                        )
                        DropdownMenuItem(
                            text = { Text("Bagikan Channel", color = palette.textPrimary) },
                            onClick = { showTopMenu = false; shareChannelLink() }
                        )
                        if (isAdmin) {
                            DropdownMenuItem(
                                text = { Text("Edit Pengaturan Channel", color = palette.textPrimary) },
                                onClick = { showTopMenu = false; showChannelSettingsDialog = true }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Cari Postingan", color = palette.textPrimary) },
                            onClick = { showTopMenu = false; onOpenSearchInChannel() }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                // Hero Avatar + Title + Follower count + Forward / Share / Search pills
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(palette.surface2)
                                .border(1.5.dp, palette.glassBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(chat.avatarEmoji.ifBlank { "📢" }, fontSize = 44.sp)
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = chat.title,
                                color = palette.textPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            IxztVerifiedAndRoleBadges(
                                verified = chat.verified,
                                badgeType = chat.verifiedBadgeType
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Channel • ${chat.memberUids.size} pengikut",
                            color = palette.textSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(18.dp))

                        // 3 Action Pills: Forward, Share, Search
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ChannelPillAction(
                                icon = Icons.AutoMirrored.Rounded.Shortcut,
                                label = "Forward",
                                modifier = Modifier.weight(1f),
                                onClick = { showForwardDialog = true }
                            )
                            ChannelPillAction(
                                icon = Icons.Rounded.Share,
                                label = "Share",
                                modifier = Modifier.weight(1f),
                                onClick = { shareChannelLink() }
                            )
                            ChannelPillAction(
                                icon = Icons.Rounded.Search,
                                label = "Search",
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenSearchInChannel() }
                            )
                        }
                    }
                }

                // Description & Created On
                item {
                    HorizontalDivider(color = palette.glassBorder.copy(alpha = 0.45f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandDescription = !expandDescription }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val descText = chat.description.ifBlank {
                            "@$channelHandle • Saluran resmi di iXZT"
                        }
                        Text(
                            text = descText,
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            maxLines = if (expandDescription) 20 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (descText.length > 55) {
                            Text(
                                text = if (expandDescription) "Tampilkan lebih sedikit" else "Read more",
                                color = IosEmerald,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Created on $createdDateText",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    HorizontalDivider(color = palette.glassBorder.copy(alpha = 0.45f))
                }

                // Insights for last 30 days
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clickable { showInsightsDialog = true }
                        ) {
                            Text(
                                text = "Insights for last 30 days",
                                color = palette.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(Icons.Outlined.Info, contentDescription = "Info Insights", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.surface1)
                                    .border(0.6.dp, palette.glassBorder, RoundedCornerShape(14.dp))
                                    .clickable { showInsightsDialog = true }
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (accountsReached > 0) "$accountsReached" else "— —",
                                    color = palette.textPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Accounts reached", color = palette.textSecondary, fontSize = 12.sp)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.surface1)
                                    .border(0.6.dp, palette.glassBorder, RoundedCornerShape(14.dp))
                                    .clickable { showInsightsDialog = true }
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "+${chat.memberUids.size}",
                                    color = palette.textPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Net follows", color = palette.textSecondary, fontSize = 12.sp)
                            }
                        }
                        if (chat.memberUids.size < 100) {
                            Text(
                                text = "Analitik jangkauan detail terbuka penuh setelah mencapai 100 pengikut.",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    HorizontalDivider(color = palette.glassBorder.copy(alpha = 0.45f))
                }

                // Media and links strip
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showMediaGalleryDialog = true }
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Media and links", color = palette.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${mediaAndLinks.size}", color = palette.textSecondary, fontSize = 13.sp)
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }

                        if (mediaAndLinks.isEmpty()) {
                            Text(
                                text = "Belum ada media, dokumen, atau tautan yang dibagikan di channel ini.",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(mediaAndLinks.take(15), key = { it.id }) { msg ->
                                    val bmp = remember(msg.mediaDataBase64) {
                                        if (msg.messageType == MessageType.IMAGE.name || msg.messageType == MessageType.VIDEO.name) {
                                            decodeBase64ToImageBitmap(msg.mediaDataBase64)
                                        } else null
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.surface2)
                                            .border(0.6.dp, palette.glassBorder, RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (msg.messageType == MessageType.IMAGE.name || msg.messageType == MessageType.VIDEO.name) {
                                                    onOpenMediaPreview(msg)
                                                } else {
                                                    copyAndNotify("Tautan / File", msg.text.ifBlank { msg.mediaTitle })
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = msg.mediaTitle,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (msg.messageType == MessageType.VIDEO.name) {
                                                Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                                            }
                                        } else {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.padding(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (msg.messageType == MessageType.FILE.name) Icons.Rounded.Description else Icons.Rounded.Link,
                                                    contentDescription = null,
                                                    tint = IosCyan,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = msg.mediaTitle.ifBlank { msg.text },
                                                    color = palette.textPrimary,
                                                    fontSize = 10.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = palette.glassBorder.copy(alpha = 0.45f))
                }

                // Notifications, Public channel, Channel settings, Channel alerts
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleMute() }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Icon(Icons.Outlined.Notifications, contentDescription = null, tint = palette.textSecondary)
                            Text("Notifications", color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                        IosSwitch(checked = !isMuted, onCheckedChange = { onToggleMute() })
                    }

                    ChannelSettingRow(
                        icon = Icons.Rounded.Public,
                        title = if (chat.publicChannel) "Public channel" else "Private channel",
                        subtitle = if (chat.publicChannel) {
                            "What you share is visible to anyone, but your personal info isn't. Tap to learn more."
                        } else {
                            "Hanya pengikut dengan tautan undangan yang dapat melihat dan mengikuti channel ini."
                        },
                        onClick = { showPublicPrivacyDialog = true }
                    )

                    ChannelSettingRow(
                        icon = Icons.Rounded.Settings,
                        title = "Channel settings",
                        subtitle = if (isAdmin) "Edit nama, @handle, deskripsi & izin kirim pesan" else "Lihat konfigurasi saluran",
                        onClick = { showChannelSettingsDialog = true }
                    )

                    ChannelSettingRow(
                        icon = Icons.Rounded.WarningAmber,
                        title = "Channel alerts",
                        subtitle = "${if (chat.onlyAdminsCanPost) "Mode Siaran Admin" else "Diskusi Terbuka"} • ${chat.pinnedMessageIds.size} disematkan",
                        onClick = { showChannelAlertsDialog = true }
                    )
                    HorizontalDivider(color = palette.glassBorder.copy(alpha = 0.45f))
                }

                // Followers header + Invite followers / Invite admins / Channel link
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${chat.memberUids.size} followers",
                            color = palette.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        IconButton(onClick = { showFollowerSearch = !showFollowerSearch }) {
                            Icon(Icons.Rounded.Search, contentDescription = "Cari pengikut", tint = palette.textSecondary)
                        }
                    }

                    AnimatedVisibility(visible = showFollowerSearch) {
                        OutlinedTextField(
                            value = followerQuery,
                            onValueChange = { followerQuery = it },
                            placeholder = { Text("Cari nama atau @username pengikut...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 6.dp)
                        )
                    }

                    ChannelGreenActionRow(
                        icon = Icons.Rounded.PersonAdd,
                        title = "Invite followers",
                        onClick = { showInviteFollowersDialog = true }
                    )
                    if (isAdmin) {
                        ChannelGreenActionRow(
                            icon = Icons.Rounded.Add,
                            title = "Invite admins",
                            onClick = { showInviteAdminsDialog = true }
                        )
                    }
                    ChannelGreenActionRow(
                        icon = Icons.Rounded.Link,
                        title = "Channel link",
                        subtitle = channelLink,
                        onClick = { copyAndNotify("Channel link", channelLink) }
                    )

                    // Current user ("You") row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4A2533)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = Color(0xFFFF8BA7), modifier = Modifier.size(22.dp))
                            }
                            Column {
                                Text("You", color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text("You're not visible to followers", color = palette.textSecondary, fontSize = 12.sp)
                            }
                        }
                        val myRole = when {
                            isOwner -> "Owner"
                            chat.adminUids.contains(currentUserId) -> "Admin"
                            chat.moderatorUids.contains(currentUserId) -> "Mod"
                            else -> "Follower"
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.surface2)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(myRole, color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Other followers/admins list
                val otherFollowers = chat.memberUids.filter { it != currentUserId }.filter { uid ->
                    if (followerQuery.isBlank()) true
                    else {
                        val prof = directory.firstOrNull { it.userId == uid }
                        (prof?.displayName?.contains(followerQuery, ignoreCase = true) == true) ||
                            (prof?.username?.contains(followerQuery, ignoreCase = true) == true) ||
                            uid.contains(followerQuery, ignoreCase = true)
                    }
                }
                items(otherFollowers, key = { "follower_$it" }) { memberUid ->
                    val prof = directory.firstOrNull { it.userId == memberUid }
                    val memberBmp = remember(prof?.avatarPhotoBase64) { decodeBase64ToImageBitmap(prof?.avatarPhotoBase64.orEmpty()) }
                    val roleBadge = when {
                        memberUid == chat.ownerId -> "Owner"
                        chat.adminUids.contains(memberUid) -> "Admin"
                        chat.moderatorUids.contains(memberUid) -> "Mod"
                        else -> ""
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isAdmin) { showInviteAdminsDialog = true }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(palette.surface2),
                                contentAlignment = Alignment.Center
                            ) {
                                if (memberBmp != null) {
                                    Image(bitmap = memberBmp, contentDescription = prof?.displayName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Text(prof?.avatarEmoji?.ifBlank { "⚡" } ?: "⚡", fontSize = 19.sp)
                                }
                            }
                            Column {
                                Text(
                                    text = prof?.displayName ?: "Pengikut ${memberUid.take(6)}",
                                    color = palette.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                if (prof != null) {
                                    Text("@${prof.username}", color = palette.textSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                        if (roleBadge.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.surface2)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(roleBadge, color = IosEmerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Translate messages toggle
                item {
                    HorizontalDivider(color = palette.glassBorder.copy(alpha = 0.45f), modifier = Modifier.padding(top = 6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleAutoTranslate() }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Icon(Icons.Rounded.Translate, contentDescription = null, tint = palette.textSecondary)
                            Text("Translate messages", color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                        IosSwitch(checked = autoTranslateEnabled, onCheckedChange = { onToggleAutoTranslate() })
                    }
                    Text(
                        text = "You can only view individual followers who are contacts.",
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                    HorizontalDivider(color = palette.glassBorder.copy(alpha = 0.45f))
                }

                // Transfer ownership, Delete channel / Leave channel, Report channel
                item {
                    if (isOwner) {
                        ChannelFooterActionRow(
                            icon = Icons.AutoMirrored.Rounded.ArrowForward,
                            label = "Transfer ownership",
                            color = IosEmerald,
                            onClick = { showTransferOwnerDialog = true }
                        )
                        ChannelFooterActionRow(
                            icon = Icons.Rounded.DeleteOutline,
                            label = "Delete channel",
                            color = IosCrimson,
                            onClick = { showDeleteConfirm = true }
                        )
                    } else {
                        ChannelFooterActionRow(
                            icon = Icons.AutoMirrored.Rounded.ExitToApp,
                            label = "Unfollow channel",
                            color = IosCrimson,
                            onClick = {
                                onLeaveChannel()
                                onBack()
                            }
                        )
                    }
                    ChannelFooterActionRow(
                        icon = Icons.Rounded.ThumbDownOffAlt,
                        label = "Report channel",
                        color = IosCrimson,
                        onClick = { showReportDialog = true }
                    )
                }
            }
        }
    }

    // --- Dialogs ---
    if (showForwardDialog) {
        AlertDialog(
            onDismissRequest = { showForwardDialog = false },
            containerColor = palette.surface1,
            title = { Text("Teruskan Channel ke...", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val targets = allChats.filter { it.id != chat.id }
                    if (targets.isEmpty()) {
                        Text("Belum ada obrolan lain untuk diteruskan.", color = palette.textSecondary, fontSize = 13.sp)
                    } else {
                        targets.take(6).forEach { target ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surface2)
                                    .clickable {
                                        onForwardChannelToChat(target, "📢 Ikuti channel ${chat.title}: $channelLink")
                                        showForwardDialog = false
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(target.avatarEmoji.ifBlank { "💬" }, fontSize = 18.sp)
                                Text(target.title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showForwardDialog = false }) { Text("Batal", color = palette.accent) } }
        )
    }

    if (showMediaGalleryDialog) {
        AlertDialog(
            onDismissRequest = { showMediaGalleryDialog = false },
            containerColor = palette.surface1,
            title = { Text("Media & Tautan (${mediaAndLinks.size})", color = palette.textPrimary) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (mediaAndLinks.isEmpty()) {
                        item { Text("Belum ada media atau tautan.", color = palette.textSecondary, fontSize = 13.sp) }
                    } else {
                        items(mediaAndLinks, key = { "gal_${it.id}" }) { msg ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surface2)
                                    .clickable {
                                        if (msg.messageType == MessageType.IMAGE.name || msg.messageType == MessageType.VIDEO.name) {
                                            showMediaGalleryDialog = false
                                            onOpenMediaPreview(msg)
                                        } else {
                                            copyAndNotify("Tautan / File", msg.text.ifBlank { msg.mediaTitle })
                                        }
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = when (msg.messageType) {
                                        MessageType.VIDEO.name -> Icons.Rounded.PlayCircle
                                        MessageType.FILE.name -> Icons.Rounded.Description
                                        else -> Icons.Rounded.Link
                                    },
                                    contentDescription = null,
                                    tint = IosCyan
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = msg.mediaTitle.ifBlank { msg.text }.ifBlank { msg.messageType },
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(msg.senderName, color = palette.textSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMediaGalleryDialog = false }) { Text("Tutup", color = palette.accent) } }
        )
    }

    if (showChannelSettingsDialog) {
        var title by remember(chat.title) { mutableStateOf(chat.title) }
        var handle by remember(chat.channelHandle) { mutableStateOf(channelHandle) }
        var desc by remember(chat.description) { mutableStateOf(chat.description) }
        var emoji by remember(chat.avatarEmoji) { mutableStateOf(chat.avatarEmoji.ifBlank { "📢" }) }
        var onlyAdmins by remember(chat.onlyAdminsCanPost) { mutableStateOf(chat.onlyAdminsCanPost) }
        var isPub by remember(chat.publicChannel) { mutableStateOf(chat.publicChannel) }
        var isVerified by remember(chat.verified) { mutableStateOf(chat.verified) }
        var badgeType by remember(chat.verifiedBadgeType, chat.verified) {
            mutableStateOf(
                // TODO: Migrasi data legacy — hapus fallback BLUE setelah konfirmasi tidak ada channel
                // dengan verified=true + verifiedBadgeType="NONE" di produksi.
                if (chat.verified && chat.verifiedBadgeType == "NONE") VerifiedBadgeType.BLUE
                else VerifiedBadgeType.fromRaw(chat.verifiedBadgeType)
            )
        }

        AlertDialog(
            onDismissRequest = { showChannelSettingsDialog = false },
            containerColor = palette.surface1,
            title = { Text("Channel Settings", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isAdmin) {
                        Text("Hanya pemilik dan admin channel yang dapat mengubah pengaturan ini.", color = palette.textSecondary, fontSize = 13.sp)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("📢", "⚡", "🎬", "📰", "🔥", "💎").forEach { em ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (emoji == em) palette.accent.copy(alpha = 0.25f) else palette.surface2)
                                        .clickable { emoji = em }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) { Text(em, fontSize = 16.sp) }
                            }
                        }
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nama Channel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = handle,
                            onValueChange = { handle = it.lowercase().removePrefix("@").replace(Regex("[^a-z0-9._]"), "") },
                            label = { Text("@handle Channel") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Deskripsi") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Hanya Admin Boleh Post", color = palette.textPrimary, fontSize = 13.sp)
                            IosSwitch(checked = onlyAdmins, onCheckedChange = { onlyAdmins = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Channel Publik", color = palette.textPrimary, fontSize = 13.sp)
                            IosSwitch(checked = isPub, onCheckedChange = { isPub = it })
                        }
                        if (isPermanentDeveloper) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Lencana Verified", color = palette.textPrimary, fontSize = 13.sp)
                                IosSwitch(
                                    checked = isVerified,
                                    onCheckedChange = { checked ->
                                        isVerified = checked
                                        badgeType = if (checked) {
                                            badgeType.takeIf { it != VerifiedBadgeType.NONE } ?: VerifiedBadgeType.BLUE
                                        } else {
                                            VerifiedBadgeType.NONE
                                        }
                                    }
                                )
                            }
                            DevBadgeTypeSelector(
                                selected = badgeType,
                                onSelect = { selected ->
                                    badgeType = selected
                                    isVerified = selected != VerifiedBadgeType.NONE
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (isAdmin) {
                    Button(
                        onClick = {
                            val resolvedBadge = if (isPermanentDeveloper) {
                                if (isVerified) badgeType.takeIf { it != VerifiedBadgeType.NONE } ?: VerifiedBadgeType.BLUE
                                else VerifiedBadgeType.NONE
                            } else null
                            onUpdateChannelDetails(
                                title,
                                desc,
                                handle,
                                isPub,
                                onlyAdmins,
                                if (isPermanentDeveloper) isVerified else null,
                                emoji,
                                null,
                                null,
                                null,
                                resolvedBadge
                            )
                            showChannelSettingsDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) { Text("Simpan") }
                } else {
                    TextButton(onClick = { showChannelSettingsDialog = false }) { Text("Tutup", color = palette.accent) }
                }
            },
            dismissButton = {
                if (isAdmin) TextButton(onClick = { showChannelSettingsDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showChannelAlertsDialog) {
        AlertDialog(
            onDismissRequest = { showChannelAlertsDialog = false },
            containerColor = palette.surface1,
            title = { Text("Channel Alerts & Status", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Status Saluran: ${if (chat.publicChannel) "Publik & Dapat Dicari" else "Privat (Link Khusus)"}", color = palette.textPrimary, fontSize = 13.sp)
                    Text("• Izin Posting: ${if (chat.onlyAdminsCanPost) "Hanya Owner & Admin" else "Semua Pengikut"}", color = palette.textPrimary, fontSize = 13.sp)
                    Text("• Total Admin: ${chat.adminUids.size} | Moderator: ${chat.moderatorUids.size}", color = palette.textSecondary, fontSize = 13.sp)
                    Text("• Tidak ada pelanggaran kebijakan komunitas pada saluran ini.", color = IosEmerald, fontSize = 13.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showChannelAlertsDialog = false }) { Text("Mengerti", color = palette.accent) } }
        )
    }

    if (showInsightsDialog) {
        AlertDialog(
            onDismissRequest = { showInsightsDialog = false },
            containerColor = palette.surface1,
            title = { Text("Channel Insights (30 Hari)", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Akun Terjangkau: $accountsReached akun", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("• Total Pengikut Bersih: +${chat.memberUids.size}", color = IosEmerald, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("• Total Postingan: ${messages.size} pesan", color = palette.textSecondary, fontSize = 13.sp)
                    Text("• Media & Tautan: ${mediaAndLinks.size} item", color = palette.textSecondary, fontSize = 13.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showInsightsDialog = false }) { Text("Tutup", color = palette.accent) } }
        )
    }

    if (showPublicPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPublicPrivacyDialog = false },
            containerColor = palette.surface1,
            title = { Text(if (chat.publicChannel) "Public Channel Privacy" else "Private Channel Privacy", color = palette.textPrimary) },
            text = {
                Text(
                    "Di iXZT, pengikut tidak dapat melihat email, XZT-ID pribadi, atau daftar kontak sesama pengikut. Identitas Anda sebagai Admin tetap terlindungi.",
                    color = palette.textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                if (isAdmin) {
                    Button(
                        onClick = {
                            onUpdateChannelDetails(null, null, null, !chat.publicChannel, null, null, null, null, null, null, null)
                            showPublicPrivacyDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) { Text(if (chat.publicChannel) "Ubah ke Privat" else "Ubah ke Publik") }
                } else {
                    TextButton(onClick = { showPublicPrivacyDialog = false }) { Text("Tutup", color = palette.accent) }
                }
            },
            dismissButton = {
                if (isAdmin) TextButton(onClick = { showPublicPrivacyDialog = false }) { Text("Tutup") }
            }
        )
    }

    if (showInviteFollowersDialog) {
        val candidates = directory.filter { it.userId != currentUserId && !chat.memberUids.contains(it.userId) }
        AlertDialog(
            onDismissRequest = { showInviteFollowersDialog = false },
            containerColor = palette.surface1,
            title = { Text("Invite Followers", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface2)
                            .clickable { copyAndNotify("Link Undangan Channel", channelLink) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(channelLink, color = IosEmerald, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = IosEmerald, modifier = Modifier.size(18.dp))
                    }
                    if (isAdmin && candidates.isNotEmpty()) {
                        Text("Tambahkan Langsung dari Direktori:", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        candidates.take(5).forEach { peer ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.surface2)
                                    .clickable {
                                        val nextMembers = (chat.memberUids + peer.userId).distinct().take(500)
                                        onUpdateChannelDetails(null, null, null, null, null, null, null, null, null, nextMembers, null)
                                    }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${peer.displayName} (@${peer.username})", color = palette.textPrimary, fontSize = 13.sp)
                                Text("+ Undang", color = IosEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { shareChannelLink() }, colors = ButtonDefaults.buttonColors(containerColor = IosEmerald)) {
                    Text("Bagikan Link", color = Color.Black)
                }
            },
            dismissButton = { TextButton(onClick = { showInviteFollowersDialog = false }) { Text("Tutup") } }
        )
    }

    if (showInviteAdminsDialog) {
        val candidates = chat.memberUids.filter { it != chat.ownerId }
        AlertDialog(
            onDismissRequest = { showInviteAdminsDialog = false },
            containerColor = palette.surface1,
            title = { Text("Kelola Admin & Moderator", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (candidates.isEmpty()) {
                        Text("Undang pengikut terlebih dahulu untuk menjadikannya Admin.", color = palette.textSecondary, fontSize = 13.sp)
                    } else {
                        candidates.forEach { uid ->
                            val prof = directory.firstOrNull { it.userId == uid }
                            val isMemberAdmin = chat.adminUids.contains(uid)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.surface2)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prof?.displayName ?: uid.take(10), color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(if (isMemberAdmin) "Admin Channel" else "Pengikut", color = palette.textSecondary, fontSize = 11.sp)
                                }
                                TextButton(onClick = {
                                    val nextAdmins = if (isMemberAdmin) {
                                        (chat.adminUids - uid).ifEmpty { listOf(chat.ownerId) }
                                    } else {
                                        (chat.adminUids + uid).distinct().take(50)
                                    }
                                    onUpdateChannelDetails(null, null, null, null, null, null, null, nextAdmins, null, null, null)
                                }) {
                                    Text(if (isMemberAdmin) "Hapus Admin" else "+ Jadikan Admin", color = if (isMemberAdmin) IosCrimson else IosEmerald, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showInviteAdminsDialog = false }) { Text("Selesai", color = palette.accent) } }
        )
    }

    if (showTransferOwnerDialog) {
        val candidates = chat.memberUids.filter { it != currentUserId }
        AlertDialog(
            onDismissRequest = { showTransferOwnerDialog = false },
            containerColor = palette.surface1,
            title = { Text("Transfer Ownership", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (candidates.isEmpty()) {
                        Text("Belum ada pengikut/admin lain di channel ini untuk menerima kepemilikan.", color = palette.textSecondary, fontSize = 13.sp)
                    } else {
                        Text("Pilih anggota/admin yang akan menjadi Pemilik baru channel ${chat.title}:", color = palette.textSecondary, fontSize = 12.sp)
                        candidates.forEach { uid ->
                            val prof = directory.firstOrNull { it.userId == uid }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.surface2)
                                    .clickable {
                                        onTransferOwnership(uid)
                                        showTransferOwnerDialog = false
                                    }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(prof?.displayName ?: uid.take(10), color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                                Text("Jadikan Owner", color = IosEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTransferOwnerDialog = false }) { Text("Batal", color = palette.accent) } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.surface1,
            title = { Text("Hapus Channel?", color = IosCrimson) },
            text = { Text("Channel \"${chat.title}\" dan seluruh siarannya akan dihapus permanen. Lanjutkan?", color = palette.textSecondary, fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteChannel()
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IosCrimson)
                ) { Text("Hapus Channel") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") } }
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = palette.surface1,
            title = { Text("Laporkan Channel", color = IosCrimson) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Spam atau Penipuan", "Konten Kekerasan / Ilegal", "Pelanggaran Hak Cipta", "Informasi Menyesatkan").forEach { reason ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surface2)
                                .clickable {
                                    showReportDialog = false
                                    onReportChannel(reason)
                                }
                                .padding(12.dp)
                        ) {
                            Text(reason, color = palette.textPrimary, fontSize = 13.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showReportDialog = false }) { Text("Batal", color = palette.accent) } }
        )
    }
}

@Composable
private fun ChannelPillAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalIxztPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface1)
            .border(0.6.dp, palette.glassBorder, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = palette.textPrimary, modifier = Modifier.size(20.dp))
        Text(label, color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ChannelSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalIxztPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, contentDescription = title, tint = palette.textSecondary, modifier = Modifier.padding(top = 2.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = palette.textSecondary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ChannelGreenActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String = "",
    onClick: () -> Unit
) {
    val palette = LocalIxztPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(IosEmerald),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = Color.Black, modifier = Modifier.size(21.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = IosEmerald, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ChannelFooterActionRow(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(icon, contentDescription = label, tint = color)
        Text(label, color = color, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}
