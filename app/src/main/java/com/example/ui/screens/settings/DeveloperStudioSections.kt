package com.example.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.encodeImageUriForChat
import com.example.model.AppConfig
import com.example.model.ChatRoom
import com.example.model.ChatType
import com.example.model.DeveloperAuditLog
import com.example.model.DeveloperReport
import com.example.model.GlobalAnnouncement
import com.example.model.StoryPost
import com.example.model.UserPrivate
import com.example.model.VerifiedBadgeType
import com.example.ui.components.IosSwitch
import com.example.ui.components.IxztVerifiedAndRoleBadges
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun DevBadgeTypeSelector(
    selected: VerifiedBadgeType,
    onSelect: (VerifiedBadgeType) -> Unit
) {
    val palette = LocalIxztPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VerifiedBadgeType.entries.forEach { badge ->
            val active = selected == badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) palette.accent else palette.surface2)
                    .clickable { onSelect(badge) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = badge.label,
                    color = if (active) Color.White else palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
internal fun DevCategoryAVerification(
    currentUser: UserPrivate?,
    allUsers: List<UserPrivate>,
    allChats: List<ChatRoom>,
    matchesQuery: (String) -> Boolean,
    onVerifyUser: (String, Boolean, VerifiedBadgeType) -> Unit,
    onMassVerify: (List<String>, VerifiedBadgeType) -> Unit,
    onVerifyChat: (String, Boolean, VerifiedBadgeType) -> Unit
) {
    val palette = LocalIxztPalette.current
    var showUserVerifyDialog by remember { mutableStateOf(false) }
    var showGroupVerifyDialog by remember { mutableStateOf(false) }
    var showChannelVerifyDialog by remember { mutableStateOf(false) }
    var activeBadge by remember(currentUser?.verifiedBadgeType) {
        mutableStateOf(VerifiedBadgeType.fromRaw(currentUser?.verifiedBadgeType))
    }

    val showSelf = matchesQuery("verifikasi diri self verify badge lencana biru emas creator")
    val showUser = matchesQuery("verifikasi akun user lain centang biru massal")
    val showGroup = matchesQuery("verifikasi grup")
    val showChannel = matchesQuery("verifikasi channel")
    if (!showSelf && !showUser && !showGroup && !showChannel) return

    IosGroupedSection(header = "A. Verifikasi & Lencana (1–6)") {
        if (showSelf) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("1 & 5. Self-Verify & Tipe Lencana Owner", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Pilih gaya lencana untuk akun Developer Anda", color = palette.textSecondary, fontSize = 11.sp)
                    }
                    IosSwitch(
                        checked = currentUser?.verified == true,
                        onCheckedChange = { checked ->
                            currentUser?.userId?.let { uid ->
                                val nextBadge = if (checked && activeBadge == VerifiedBadgeType.NONE) VerifiedBadgeType.BLUE else activeBadge
                                activeBadge = nextBadge
                                onVerifyUser(uid, checked, nextBadge)
                            }
                        }
                    )
                }
                DevBadgeTypeSelector(
                    selected = activeBadge,
                    onSelect = { badge ->
                        activeBadge = badge
                        currentUser?.userId?.let { uid ->
                            onVerifyUser(uid, badge != VerifiedBadgeType.NONE, badge)
                        }
                    }
                )
            }
            IosHairlineDivider()
        }

        if (showUser) {
            IosNavRow(
                icon = Icons.Rounded.Verified,
                iconBg = IosCyan,
                title = "2. Verifikasi Akun User Lain",
                subtitle = "Kelola lencana Blue, Gold, atau Creator untuk ${allUsers.size} user",
                onClick = { showUserVerifyDialog = true }
            )
            IosHairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onMassVerify(allUsers.map { it.userId }, activeBadge.takeIf { it != VerifiedBadgeType.NONE } ?: VerifiedBadgeType.BLUE)
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("6. Mass Verification (${allUsers.size} Akun)", color = palette.textPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text("Berikan lencana ${activeBadge.label} ke seluruh akun sekaligus", color = palette.textSecondary, fontSize = 11.sp)
                }
                Text("Terapkan", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            IosHairlineDivider()
        }

        if (showGroup) {
            val groups = allChats.filter { it.chatType == ChatType.GROUP.name }
            IosNavRow(
                icon = Icons.Rounded.Group,
                iconBg = IosBlue,
                title = "3. Verifikasi Grup (${groups.size})",
                subtitle = "Beri atau cabut centang terverifikasi pada grup komunitas",
                onClick = { showGroupVerifyDialog = true }
            )
            IosHairlineDivider()
        }

        if (showChannel) {
            val channels = allChats.filter { it.chatType == ChatType.CHANNEL.name }
            IosNavRow(
                icon = Icons.Rounded.Campaign,
                iconBg = IosVioletNeon,
                title = "4. Verifikasi Channel (${channels.size})",
                subtitle = "Beri atau cabut lencana resmi pada channel publik/privat",
                onClick = { showChannelVerifyDialog = true }
            )
        }
    }

    if (showUserVerifyDialog) {
        var userFilter by remember { mutableStateOf("") }
        val q = userFilter.trim().removePrefix("@")
        val filteredUsers = allUsers.filter {
            q.isBlank() ||
                it.displayName.contains(q, ignoreCase = true) ||
                it.username.contains(q, ignoreCase = true) ||
                it.xztId.contains(q, ignoreCase = true) ||
                it.email.contains(q, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { showUserVerifyDialog = false },
            containerColor = palette.surface1,
            title = { Text("Verifikasi Akun (${filteredUsers.size})", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DevBadgeTypeSelector(selected = activeBadge, onSelect = { activeBadge = it })
                    OutlinedTextField(
                        value = userFilter,
                        onValueChange = { userFilter = it },
                        label = { Text("Cari @username / nama / XZT-ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filteredUsers.isEmpty()) {
                            Text("Tidak ada akun yang cocok.", color = palette.textSecondary, fontSize = 12.sp)
                        } else {
                            filteredUsers.forEach { u ->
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
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(u.displayName, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            IxztVerifiedAndRoleBadges(
                                                verified = u.verified,
                                                badgeType = u.verifiedBadgeType,
                                                isDevVisible = u.developer && u.developerModeActive,
                                                compact = true,
                                                vipGranted = u.vipGranted,
                                                customFlair = u.customFlair
                                            )
                                        }
                                        Text("@${u.username} • ${u.xztId}", color = palette.accent, fontSize = 11.sp)
                                    }
                                    TextButton(onClick = {
                                        val nextVer = !u.verified
                                        val badge = if (nextVer) (activeBadge.takeIf { it != VerifiedBadgeType.NONE } ?: VerifiedBadgeType.BLUE) else VerifiedBadgeType.NONE
                                        onVerifyUser(u.userId, nextVer, badge)
                                    }) {
                                        Text(if (u.verified) "Cabut" else "Verifikasi", color = if (u.verified) IosCrimson else IosEmerald, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showUserVerifyDialog = false }) { Text("Tutup") } }
        )
    }

    if (showGroupVerifyDialog || showChannelVerifyDialog) {
        val isChan = showChannelVerifyDialog
        var roomFilter by remember { mutableStateOf("") }
        val q = roomFilter.trim().removePrefix("@")
        val rooms = allChats.filter {
            it.chatType == (if (isChan) ChatType.CHANNEL.name else ChatType.GROUP.name) &&
                (q.isBlank() || it.title.contains(q, ignoreCase = true) || it.channelHandle.contains(q, ignoreCase = true))
        }
        AlertDialog(
            onDismissRequest = {
                showGroupVerifyDialog = false
                showChannelVerifyDialog = false
            },
            containerColor = palette.surface1,
            title = { Text(if (isChan) "Verifikasi Channel (${rooms.size})" else "Verifikasi Grup (${rooms.size})", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DevBadgeTypeSelector(selected = activeBadge, onSelect = { activeBadge = it })
                    OutlinedTextField(
                        value = roomFilter,
                        onValueChange = { roomFilter = it },
                        label = { Text(if (isChan) "Cari nama atau @handle channel" else "Cari nama grup") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (rooms.isEmpty()) {
                            Text("Belum ada data yang cocok.", color = palette.textSecondary, fontSize = 12.sp)
                        } else {
                            rooms.forEach { room ->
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
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("${room.avatarEmoji} ${room.title}", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            IxztVerifiedAndRoleBadges(room.verified, room.verifiedBadgeType, compact = true)
                                        }
                                        val handleInfo = if (isChan && room.channelHandle.isNotBlank()) "@${room.channelHandle} • " else ""
                                        Text("$handleInfo${room.memberUids.size} anggota", color = palette.textSecondary, fontSize = 11.sp)
                                    }
                                    TextButton(onClick = {
                                        val nextVer = !room.verified
                                        val badge = if (nextVer) (activeBadge.takeIf { it != VerifiedBadgeType.NONE } ?: VerifiedBadgeType.BLUE) else VerifiedBadgeType.NONE
                                        onVerifyChat(room.id, nextVer, badge)
                                    }) {
                                        Text(if (room.verified) "Cabut" else "Verifikasi", color = if (room.verified) IosCrimson else IosEmerald, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroupVerifyDialog = false; showChannelVerifyDialog = false }) { Text("Tutup") }
            }
        )
    }
}

@Composable
internal fun DevCategoryBModeration(
    currentUserId: String,
    allUsers: List<UserPrivate>,
    allChats: List<ChatRoom>,
    allStories: List<StoryPost>,
    matchesQuery: (String) -> Boolean,
    onBanUser: (String, Boolean, String) -> Unit,
    onSuspendUser: (String, Long) -> Unit,
    onToggleShadowBan: (String, Boolean) -> Unit,
    onForceLogoutUser: (String) -> Unit,
    onDeleteChat: (String) -> Unit,
    onDeleteStory: (String) -> Unit
) {
    val palette = LocalIxztPalette.current
    var showBanDialog by remember { mutableStateOf(false) }
    var showUnbanDialog by remember { mutableStateOf(false) }
    var showSuspendDialog by remember { mutableStateOf(false) }
    var showShadowDialog by remember { mutableStateOf(false) }
    var showForceLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteContentDialog by remember { mutableStateOf(false) }
    var inspectedUser by remember { mutableStateOf<UserPrivate?>(null) }

    val nonDevUsers = remember(allUsers, currentUserId) { allUsers.filter { it.userId != currentUserId && !it.developer } }
    val bannedUsers = remember(nonDevUsers) { nonDevUsers.filter { it.banned } }

    val showAny = matchesQuery("ban unban suspend shadow mute force logout hapus grup channel story inspector user")
    if (!showAny) return

    IosGroupedSection(header = "B. Moderasi & Keamanan (7–13)") {
        if (matchesQuery("ban blokir permanen")) {
            IosNavRow(
                icon = Icons.Rounded.Block,
                iconBg = IosCrimson,
                title = "7. Permanent Ban User",
                subtitle = "Blokir akses akun target beserta alasan pelanggaran",
                onClick = { showBanDialog = true }
            )
            IosHairlineDivider()
        }
        if (matchesQuery("unban buka blokir")) {
            IosNavRow(
                icon = Icons.Rounded.Shield,
                iconBg = IosEmerald,
                title = "8. Unban Manager (${bannedUsers.size})",
                subtitle = "Kelola & pulihkan akun yang diblokir permanen",
                onClick = { showUnbanDialog = true }
            )
            IosHairlineDivider()
        }
        if (matchesQuery("suspend sementara jam hari")) {
            IosNavRow(
                icon = Icons.Rounded.Schedule,
                iconBg = IosAmber,
                title = "9. Temporary Suspend User",
                subtitle = "Batasi sementara 1 Jam, 24 Jam, atau 7 Hari",
                onClick = { showSuspendDialog = true }
            )
            IosHairlineDivider()
        }
        if (matchesQuery("shadow ban mute global")) {
            IosNavRow(
                icon = Icons.Rounded.VisibilityOff,
                iconBg = IosVioletNeon,
                title = "10. Shadow Ban / Mute Global",
                subtitle = "Target terlihat mengirim pesan namun diblokir diam-diam",
                onClick = { showShadowDialog = true }
            )
            IosHairlineDivider()
        }
        if (matchesQuery("force logout paksa keluar sesi")) {
            IosNavRow(
                icon = Icons.Rounded.Logout,
                iconBg = IosCrimson,
                title = "11. Force Logout User",
                subtitle = "Putuskan sesi perangkat target secara real-time",
                onClick = { showForceLogoutDialog = true }
            )
            IosHairlineDivider()
        }
        if (matchesQuery("hapus paksa grup channel story moderasi")) {
            IosNavRow(
                icon = Icons.Rounded.DeleteForever,
                iconBg = IosCrimson,
                title = "12. Hapus Paksa Grup / Channel / Story",
                subtitle = "${allChats.size} room & ${allStories.size} story aktif",
                onClick = { showDeleteContentDialog = true }
            )
            IosHairlineDivider()
        }
        if (matchesQuery("inspector user detail uid email id")) {
            IosNavRow(
                icon = Icons.Rounded.Info,
                iconBg = IosBlue,
                title = "13. User Inspector (${allUsers.size})",
                subtitle = "Periksa UID, email, XZT-ID, status ban, suspend, & VIP",
                onClick = { inspectedUser = allUsers.firstOrNull() }
            )
        }
    }

    if (showBanDialog) {
        var banReason by remember { mutableStateOf("Melanggar pedoman komunitas iXZT") }
        var userFilter by remember { mutableStateOf("") }
        val q = userFilter.trim().removePrefix("@")
        val filtered = nonDevUsers.filter {
            q.isBlank() || it.displayName.contains(q, ignoreCase = true) || it.username.contains(q, ignoreCase = true) || it.xztId.contains(q, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { showBanDialog = false },
            containerColor = palette.surface1,
            title = { Text("Permanent Ban User (${filtered.size})", color = IosCrimson) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = banReason,
                        onValueChange = { banReason = it },
                        label = { Text("Alasan Blokir") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = userFilter,
                        onValueChange = { userFilter = it },
                        label = { Text("Cari @username / nama / XZT-ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filtered.isEmpty()) {
                            Text("Belum ada pengguna target yang cocok.", color = palette.textSecondary, fontSize = 12.sp)
                        } else {
                            filtered.forEach { u ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surface2).padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text("@${u.username} • ${u.xztId}", color = palette.accent, fontSize = 11.sp)
                                    }
                                    TextButton(onClick = { onBanUser(u.userId, !u.banned, banReason) }) {
                                        Text(if (u.banned) "Unban" else "Ban", color = if (u.banned) IosEmerald else IosCrimson, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBanDialog = false }) { Text("Tutup") } }
        )
    }

    if (showUnbanDialog) {
        AlertDialog(
            onDismissRequest = { showUnbanDialog = false },
            containerColor = palette.surface1,
            title = { Text("Unban Manager (${bannedUsers.size})", color = palette.textPrimary) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (bannedUsers.isEmpty()) {
                        Text("Tidak ada akun yang sedang diblokir.", color = palette.textSecondary, fontSize = 13.sp)
                    } else {
                        bannedUsers.forEach { u ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surface2).padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${u.displayName} (@${u.username})", color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(u.banReason.ifBlank { "Diblokir Developer" }, color = IosCrimson, fontSize = 11.sp)
                                }
                                TextButton(onClick = { onBanUser(u.userId, false, "") }) {
                                    Text("Buka Blokir", color = IosEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showUnbanDialog = false }) { Text("Tutup") } }
        )
    }

    if (showSuspendDialog) {
        var userFilter by remember { mutableStateOf("") }
        val q = userFilter.trim().removePrefix("@")
        val filtered = nonDevUsers.filter {
            q.isBlank() || it.displayName.contains(q, ignoreCase = true) || it.username.contains(q, ignoreCase = true) || it.xztId.contains(q, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { showSuspendDialog = false },
            containerColor = palette.surface1,
            title = { Text("Temporary Suspend User (${filtered.size})", color = IosAmber) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = userFilter,
                        onValueChange = { userFilter = it },
                        label = { Text("Cari @username / nama / XZT-ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filtered.isEmpty()) {
                            Text("Belum ada pengguna target yang cocok.", color = palette.textSecondary, fontSize = 12.sp)
                        } else {
                            filtered.forEach { u ->
                                val isSuspended = u.suspendedUntilEpochMs > System.currentTimeMillis()
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surface2).padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("${u.displayName} (@${u.username})${if (isSuspended) " • SUSPENDED" else ""}", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(1L to "1j", 24L to "24j", 168L to "7h", 0L to "Cabut").forEach { (hrs, lbl) ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (hrs == 0L) IosEmerald.copy(alpha = 0.2f) else IosAmber.copy(alpha = 0.2f))
                                                    .clickable { onSuspendUser(u.userId, hrs) }
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(lbl, color = if (hrs == 0L) IosEmerald else IosAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSuspendDialog = false }) { Text("Tutup") } }
        )
    }

    if (showShadowDialog) {
        var userFilter by remember { mutableStateOf("") }
        val q = userFilter.trim().removePrefix("@")
        val filtered = nonDevUsers.filter {
            q.isBlank() || it.displayName.contains(q, ignoreCase = true) || it.username.contains(q, ignoreCase = true) || it.xztId.contains(q, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { showShadowDialog = false },
            containerColor = palette.surface1,
            title = { Text("Shadow Ban / Mute (${filtered.size})", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = userFilter,
                        onValueChange = { userFilter = it },
                        label = { Text("Cari @username / nama / XZT-ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filtered.isEmpty()) {
                            Text("Belum ada pengguna target yang cocok.", color = palette.textSecondary, fontSize = 12.sp)
                        } else {
                            filtered.forEach { u ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surface2).padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text("@${u.username} • ${u.xztId}", color = palette.accent, fontSize = 11.sp)
                                    }
                                    IosSwitch(checked = u.shadowBanned, onCheckedChange = { onToggleShadowBan(u.userId, it) })
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showShadowDialog = false }) { Text("Tutup") } }
        )
    }

    if (showForceLogoutDialog) {
        var userFilter by remember { mutableStateOf("") }
        val q = userFilter.trim().removePrefix("@")
        val filtered = nonDevUsers.filter {
            q.isBlank() || it.displayName.contains(q, ignoreCase = true) || it.username.contains(q, ignoreCase = true) || it.xztId.contains(q, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { showForceLogoutDialog = false },
            containerColor = palette.surface1,
            title = { Text("Force Logout (${filtered.size})", color = IosCrimson) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = userFilter,
                        onValueChange = { userFilter = it },
                        label = { Text("Cari @username / nama / XZT-ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filtered.isEmpty()) {
                            Text("Belum ada pengguna target yang cocok.", color = palette.textSecondary, fontSize = 12.sp)
                        } else {
                            filtered.forEach { u ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surface2).padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text("@${u.username} • ${u.xztId}", color = palette.accent, fontSize = 11.sp)
                                    }
                                    TextButton(onClick = { onForceLogoutUser(u.userId) }) {
                                        Text("Force Logout", color = IosCrimson, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showForceLogoutDialog = false }) { Text("Tutup") } }
        )
    }

    if (showDeleteContentDialog) {
        var contentFilter by remember { mutableStateOf("") }
        val q = contentFilter.trim().removePrefix("@")
        val filteredChats = allChats.filter {
            !it.systemGroup &&
                (q.isBlank() || it.title.contains(q, ignoreCase = true) || it.channelHandle.contains(q, ignoreCase = true))
        }
        val filteredStories = allStories.filter {
            q.isBlank() || it.authorName.contains(q, ignoreCase = true) || it.caption.contains(q, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { showDeleteContentDialog = false },
            containerColor = palette.surface1,
            title = { Text("Hapus Paksa Grup / Channel / Story", color = IosCrimson) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = contentFilter,
                        onValueChange = { contentFilter = it },
                        label = { Text("Cari grup, channel, @handle, atau story") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("GRUP, CHANNEL & CHAT (${filteredChats.size})", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        filteredChats.forEach { room ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surface2).padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${room.avatarEmoji} ${room.title} (${room.chatType})", color = palette.textPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                TextButton(onClick = { onDeleteChat(room.id) }) { Text("Hapus", color = IosCrimson, fontSize = 11.sp) }
                            }
                        }
                        Text("STORY AKTIF (${filteredStories.size})", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        filteredStories.forEach { st ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surface2).padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${st.authorName}: ${st.caption.ifBlank { "Foto" }}", color = palette.textPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                TextButton(onClick = { onDeleteStory(st.id) }) { Text("Hapus", color = IosCrimson, fontSize = 11.sp) }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDeleteContentDialog = false }) { Text("Tutup") } }
        )
    }

    inspectedUser?.let { u ->
        var inspectFilter by remember { mutableStateOf("") }
        val q = inspectFilter.trim().removePrefix("@")
        val filteredInspect = allUsers.filter {
            q.isBlank() || it.displayName.contains(q, ignoreCase = true) || it.username.contains(q, ignoreCase = true) || it.xztId.contains(q, ignoreCase = true) || it.email.contains(q, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { inspectedUser = null },
            containerColor = palette.surface1,
            title = { Text("User Inspector (${allUsers.size} total)", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inspectFilter,
                        onValueChange = { inspectFilter = it },
                        label = { Text("Cari @username / nama / email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        filteredInspect.forEach { itemUser ->
                            val selected = itemUser.userId == u.userId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) palette.accent else palette.surface2)
                                    .clickable { inspectedUser = itemUser }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text("@${itemUser.username}", color = Color.White, fontSize = 11.sp)
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.surface2).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Nama: ${u.displayName}", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Username: @${u.username}", color = palette.accent, fontSize = 12.sp)
                        Text("XZT-ID: ${u.xztId}", color = palette.textSecondary, fontSize = 12.sp)
                        Text("Email: ${u.email.ifBlank { "-" }}", color = palette.textSecondary, fontSize = 12.sp)
                        Text("UID: ${u.userId}", color = palette.textSecondary, fontSize = 11.sp)
                        Text("Role: ${u.role} • Badge: ${u.verifiedBadgeType}", color = IosCyan, fontSize = 12.sp)
                        Text("Status: Ban=${u.banned} • Shadow=${u.shadowBanned} • VIP=${u.vipGranted}", color = IosAmber, fontSize = 12.sp)
                        Text("Kontak tersimpan: ${u.contactUids.size}", color = palette.textSecondary, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { inspectedUser = null }) { Text("Tutup") } }
        )
    }
}

@Composable
internal fun DevCategoryCGlobalComms(
    appConfig: AppConfig,
    allChats: List<ChatRoom>,
    announcements: List<GlobalAnnouncement>,
    matchesQuery: (String) -> Boolean,
    onPublishAnnouncement: (String, String, String, String, String) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onSendIslandBroadcast: (String, String) -> Unit,
    onSendOfficialMessage: (ChatRoom, String) -> Unit,
    onForcePinChannel: (String, Boolean) -> Unit,
    onUpdateAppConfig: (Map<String, Any>, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalIxztPalette.current

    var showPopupPublisher by remember { mutableStateOf(false) }
    var showIslandDialog by remember { mutableStateOf(false) }
    var showOfficialMsgDialog by remember { mutableStateOf(false) }
    var showForcePinDialog by remember { mutableStateOf(false) }
    var showMaintenanceDialog by remember { mutableStateOf(false) }
    var showRemoteUpdateDialog by remember { mutableStateOf(false) }
    var showKeywordFilterDialog by remember { mutableStateOf(false) }

    val showAny = matchesQuery("popup info global dynamic island broadcast official system message pin channel maintenance remote update keyword anti spam")
    if (!showAny) return

    IosGroupedSection(header = "C. Komunikasi Global & Sistem (14–19)") {
        if (matchesQuery("popup info global pengumuman modal")) {
            IosNavRow(
                icon = Icons.Rounded.NotificationsActive,
                iconBg = IosVioletNeon,
                title = "14. Pop-Up Info Global (${announcements.size} aktif)",
                subtitle = "Kirim modal resmi ber-ikon DEV ke seluruh pengguna real-time",
                onClick = { showPopupPublisher = true }
            )
            IosHairlineDivider()
        }
        if (matchesQuery("dynamic island broadcast pengumuman bar")) {
            IosNavRow(
                icon = Icons.Rounded.Bolt,
                iconBg = IosCyan,
                title = "15. Dynamic Island Global Broadcast",
                subtitle = "Tampilkan banner melayang di Dynamic Island semua user online",
                onClick = { showIslandDialog = true }
            )
            IosHairlineDivider()
        }
        if (matchesQuery("official system message pesan resmi sistem")) {
            IosNavRow(
                icon = Icons.Rounded.Campaign,
                iconBg = IosBlue,
                title = "16. Official System Message",
                subtitle = "Kirim pesan atas nama 'iXZT Official' ke grup atau chat target",
                onClick = { showOfficialMsgDialog = true }
            )
            IosHairlineDivider()
        }
        if (matchesQuery("force pin channel resmi sematkan")) {
            IosNavRow(
                icon = Icons.Rounded.PushPin,
                iconBg = IosEmerald,
                title = "17. Force Pin Channel Resmi",
                subtitle = "Sematkan paksa channel di bagian paling atas Updates",
                onClick = { showForcePinDialog = true }
            )
            IosHairlineDivider()
        }
        if (matchesQuery("maintenance mode pemeliharaan sistem")) {
            IosToggleRow(
                icon = Icons.Rounded.Build,
                iconBg = IosAmber,
                title = "18. Global Maintenance Mode",
                subtitle = "Kunci akses user biasa sementara (Developer tetap bebas masuk)",
                checked = appConfig.maintenanceMode,
                onCheckedChange = { enabled ->
                    if (enabled) showMaintenanceDialog = true
                    else onUpdateAppConfig(mapOf("maintenanceMode" to false), "Maintenance Mode DIMATIKAN")
                }
            )
            IosHairlineDivider()
        }
        if (matchesQuery("remote app update versi force")) {
            IosNavRow(
                icon = Icons.Rounded.SystemUpdate,
                iconBg = IosBlue,
                title = "19a. Remote App Update Push",
                subtitle = "Versi min v${appConfig.minAppVersionCode} • Force=${appConfig.forceUpdateEnabled}",
                onClick = { showRemoteUpdateDialog = true }
            )
            IosHairlineDivider()
        }
        if (matchesQuery("keyword anti spam kata terlarang filter")) {
            IosNavRow(
                icon = Icons.Rounded.FilterAlt,
                iconBg = IosCrimson,
                title = "19b. Keyword & Anti-Spam Filter (${appConfig.blockedKeywords.size})",
                subtitle = "Blokir kata terlarang di pesan & status secara global",
                onClick = { showKeywordFilterDialog = true }
            )
        }
    }

    if (showPopupPublisher) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var actionLabel by remember { mutableStateOf("") }
        var actionLink by remember { mutableStateOf("") }
        var imageB64 by remember { mutableStateOf("") }
        val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch {
                    encodeImageUriForChat(context, uri, hdOriginal = false)?.let { imageB64 = it.base64 }
                }
            }
        }
        AlertDialog(
            onDismissRequest = { showPopupPublisher = false },
            containerColor = palette.surface1,
            title = { Text("Pop-Up Info Global", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Pengumuman") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Isi Pesan Resmi") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = actionLabel, onValueChange = { actionLabel = it }, label = { Text("Label Tombol (Opsional)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = actionLink, onValueChange = { actionLink = it }, label = { Text("Deep Link (ixzt.app/c/@...)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (imageB64.isBlank()) "Tambah Banner Gambar (Opsional)" else "Gambar Terpasang ✓")
                    }
                    if (announcements.isNotEmpty()) {
                        Text("PENGUMUMAN AKTIF:", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        announcements.take(3).forEach { ann ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(palette.surface2).padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ann.title, color = palette.textPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1)
                                TextButton(onClick = { onDeleteAnnouncement(ann.id) }) { Text("Hapus", color = IosCrimson, fontSize = 11.sp) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && body.isNotBlank()) {
                            onPublishAnnouncement(title, body, actionLabel, actionLink, imageB64)
                            showPopupPublisher = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Kirim Pop-Up Global") }
            },
            dismissButton = { TextButton(onClick = { showPopupPublisher = false }) { Text("Tutup") } }
        )
    }

    if (showIslandDialog) {
        var title by remember { mutableStateOf("iXZT Official") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showIslandDialog = false },
            containerColor = palette.surface1,
            title = { Text("Dynamic Island Broadcast", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Singkat") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Pesan Banner") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (body.isNotBlank()) {
                            onSendIslandBroadcast(title, body)
                            showIslandDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Broadcast") }
            },
            dismissButton = { TextButton(onClick = { showIslandDialog = false }) { Text("Batal") } }
        )
    }

    if (showOfficialMsgDialog) {
        var selectedRoom by remember { mutableStateOf(allChats.firstOrNull()) }
        var roomFilter by remember { mutableStateOf("") }
        var msgText by remember { mutableStateOf("") }
        val q = roomFilter.trim()
        val filteredRooms = allChats.filter {
            q.isBlank() || it.title.contains(q, ignoreCase = true) || it.channelHandle.contains(q, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { showOfficialMsgDialog = false },
            containerColor = palette.surface1,
            title = { Text("Official System Message", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = roomFilter,
                        onValueChange = { roomFilter = it },
                        label = { Text("Cari grup/channel/chat target") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        filteredRooms.forEach { room ->
                            val picked = selectedRoom?.id == room.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (picked) palette.accent else palette.surface2)
                                    .clickable { selectedRoom = room }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text("${room.avatarEmoji} ${room.title}", color = Color.White, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                    OutlinedTextField(value = msgText, onValueChange = { msgText = it }, label = { Text("Pesan Resmi iXZT Official") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = selectedRoom
                        if (target != null && msgText.isNotBlank()) {
                            onSendOfficialMessage(target, msgText)
                            showOfficialMsgDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Kirim") }
            },
            dismissButton = { TextButton(onClick = { showOfficialMsgDialog = false }) { Text("Batal") } }
        )
    }

    if (showForcePinDialog) {
        var chanFilter by remember { mutableStateOf("") }
        val q = chanFilter.trim().removePrefix("@")
        val channels = allChats.filter {
            it.chatType == ChatType.CHANNEL.name &&
                (q.isBlank() || it.title.contains(q, ignoreCase = true) || it.channelHandle.contains(q, ignoreCase = true))
        }
        AlertDialog(
            onDismissRequest = { showForcePinDialog = false },
            containerColor = palette.surface1,
            title = { Text("Force Pin Channel (${channels.size})", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = chanFilter,
                        onValueChange = { chanFilter = it },
                        label = { Text("Cari nama atau @handle channel") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (channels.isEmpty()) {
                            Text("Belum ada channel yang cocok.", color = palette.textSecondary, fontSize = 13.sp)
                        } else {
                            channels.forEach { ch ->
                                val pinned = ch.forcePinned || appConfig.officialPinnedChannelId == ch.id
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surface2).padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${ch.avatarEmoji} ${ch.title}", color = palette.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { onForcePinChannel(ch.id, !pinned) }) {
                                        Text(if (pinned) "Lepas Pin" else "Force Pin", color = if (pinned) IosCrimson else IosEmerald, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showForcePinDialog = false }) { Text("Tutup") } }
        )
    }

    if (showMaintenanceDialog) {
        var msg by remember { mutableStateOf(appConfig.maintenanceMessage) }
        AlertDialog(
            onDismissRequest = { showMaintenanceDialog = false },
            containerColor = palette.surface1,
            title = { Text("Aktifkan Maintenance Mode?", color = IosAmber) },
            text = {
                OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text("Pesan Pemeliharaan untuk User") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateAppConfig(mapOf("maintenanceMode" to true, "maintenanceMessage" to msg), "Global Maintenance Mode AKTIF")
                        showMaintenanceDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IosAmber)
                ) { Text("Aktifkan", color = Color.Black) }
            },
            dismissButton = { TextButton(onClick = { showMaintenanceDialog = false }) { Text("Batal") } }
        )
    }

    if (showRemoteUpdateDialog) {
        var versionStr by remember { mutableStateOf(appConfig.minAppVersionCode.toString()) }
        var uTitle by remember { mutableStateOf(appConfig.updateTitle) }
        var uNotes by remember { mutableStateOf(appConfig.updateNotes) }
        var forceUp by remember { mutableStateOf(appConfig.forceUpdateEnabled) }
        AlertDialog(
            onDismissRequest = { showRemoteUpdateDialog = false },
            containerColor = palette.surface1,
            title = { Text("Remote App Update Push", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = versionStr, onValueChange = { versionStr = it.filter(Char::isDigit) }, label = { Text("Target Version Code (mis. 2)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = uTitle, onValueChange = { uTitle = it }, label = { Text("Judul Update") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = uNotes, onValueChange = { uNotes = it }, label = { Text("Catatan Rilis") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Wajibkan Update (Force)", color = palette.textPrimary, fontSize = 13.sp)
                        IosSwitch(checked = forceUp, onCheckedChange = { forceUp = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateAppConfig(
                            mapOf(
                                "minAppVersionCode" to (versionStr.toLongOrNull() ?: 1L).coerceAtLeast(1L),
                                "updateTitle" to uTitle,
                                "updateNotes" to uNotes,
                                "forceUpdateEnabled" to forceUp
                            ),
                            "Remote App Update diterapkan!"
                        )
                        showRemoteUpdateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Push Update") }
            },
            dismissButton = { TextButton(onClick = { showRemoteUpdateDialog = false }) { Text("Batal") } }
        )
    }

    if (showKeywordFilterDialog) {
        var newWord by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showKeywordFilterDialog = false },
            containerColor = palette.surface1,
            title = { Text("Keyword & Anti-Spam Filter", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newWord,
                            onValueChange = { newWord = it },
                            label = { Text("Tambah kata blokir") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val clean = newWord.trim().lowercase()
                            if (clean.isNotBlank()) {
                                onUpdateAppConfig(
                                    mapOf("blockedKeywords" to (appConfig.blockedKeywords + clean).distinct().take(50)),
                                    "Kata '$clean' ditambahkan ke filter"
                                )
                                newWord = ""
                            }
                        }) { Text("+") }
                    }
                    appConfig.blockedKeywords.forEach { kw ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(palette.surface2).padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(kw, color = palette.textPrimary, fontSize = 13.sp)
                            TextButton(onClick = {
                                onUpdateAppConfig(
                                    mapOf("blockedKeywords" to (appConfig.blockedKeywords - kw)),
                                    "Kata '$kw' dihapus dari filter"
                                )
                            }) { Text("Hapus", color = IosCrimson, fontSize = 11.sp) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showKeywordFilterDialog = false }) { Text("Tutup") } }
        )
    }
}
