package com.example.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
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
import com.example.model.AppConfig
import com.example.model.ChatRoom
import com.example.model.ChatType
import com.example.model.DeveloperAuditLog
import com.example.model.DeveloperReport
import com.example.model.StoryPost
import com.example.model.UserPrivate
import com.example.ui.components.IosSwitch
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun DevCategoryDFeatureControls(
    appConfig: AppConfig,
    allUsers: List<UserPrivate>,
    allChats: List<ChatRoom>,
    matchesQuery: (String) -> Boolean,
    onUpdateAppConfig: (Map<String, Any>, String) -> Unit,
    onGrantVip: (String, Boolean) -> Unit,
    onBoostChannel: (String, Long) -> Unit,
    onForceRenameUser: (String, String, String?) -> Unit
) {
    val palette = LocalIxztPalette.current
    var showVipDialog by remember { mutableStateOf(false) }
    var showBoostDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val showAny = matchesQuery("kill switch video voice call view once channel upload limit vip themes icons grant boost trending rename username")
    if (!showAny) return

    IosGroupedSection(header = "D. Kontrol Fitur, Limit & Monetisasi (20–25)") {
        if (matchesQuery("kill switch video voice call view once buat channel")) {
            IosToggleRow(
                icon = Icons.Rounded.Videocam,
                iconBg = IosBlue,
                title = "20a. Fitur Video Call Global",
                subtitle = "Matikan/nyalakan fitur Video Call untuk user biasa",
                checked = appConfig.videoCallEnabled,
                onCheckedChange = { onUpdateAppConfig(mapOf("videoCallEnabled" to it), "Video Call Global: ${if (it) "ON" else "OFF"}") }
            )
            IosHairlineDivider()
            IosToggleRow(
                icon = Icons.Rounded.Call,
                iconBg = IosEmerald,
                title = "20b. Fitur Voice Call Global",
                subtitle = "Matikan/nyalakan panggilan suara FaceTime",
                checked = appConfig.voiceCallEnabled,
                onCheckedChange = { onUpdateAppConfig(mapOf("voiceCallEnabled" to it), "Voice Call Global: ${if (it) "ON" else "OFF"}") }
            )
            IosHairlineDivider()
            IosToggleRow(
                icon = Icons.Rounded.VisibilityOff,
                iconBg = IosVioletNeon,
                title = "20c. Fitur View Once Global",
                subtitle = "Media foto/video sekali lihat",
                checked = appConfig.viewOnceEnabled,
                onCheckedChange = { onUpdateAppConfig(mapOf("viewOnceEnabled" to it), "View Once Global: ${if (it) "ON" else "OFF"}") }
            )
            IosHairlineDivider()
            IosToggleRow(
                icon = Icons.Rounded.Campaign,
                iconBg = IosCyan,
                title = "20d. Izin Buat Channel Baru (User)",
                subtitle = "Developer selalu bisa membuat channel kapan saja",
                checked = appConfig.channelCreateEnabled,
                onCheckedChange = { onUpdateAppConfig(mapOf("channelCreateEnabled" to it), "Buat Channel Global: ${if (it) "ON" else "OFF"}") }
            )
            IosHairlineDivider()
        }

        if (matchesQuery("upload size limit batas mb dokumen media")) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("21. Batas Ukuran Upload User (${appConfig.maxUploadMbUser} MB • Dev Unlimited)", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(10L, 25L, 50L, 100L, 250L).forEach { mb ->
                        val active = appConfig.maxUploadMbUser == mb
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) palette.accent else palette.surface2)
                                .clickable { onUpdateAppConfig(mapOf("maxUploadMbUser" to mb), "Batas upload user diset ke $mb MB") }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("$mb MB", color = if (active) Color.White else palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            IosHairlineDivider()
        }

        if (matchesQuery("unlock vip themes icons gratis tema ikon")) {
            IosToggleRow(
                icon = Icons.Rounded.Palette,
                iconBg = IosAmber,
                title = "22a. Unlock Semua Tema VIP Gratis",
                subtitle = "Buka semua tema iOS 17 gratis untuk seluruh user",
                checked = appConfig.vipAllThemesFree,
                onCheckedChange = { onUpdateAppConfig(mapOf("vipAllThemesFree" to it), "Unlock VIP Themes Free: ${if (it) "ON" else "OFF"}") }
            )
            IosHairlineDivider()
            IosToggleRow(
                icon = Icons.Rounded.AutoAwesome,
                iconBg = IosVioletNeon,
                title = "22b. Unlock Semua Ikon VIP Gratis",
                subtitle = "Buka seluruh 7 ikon iXZT kustom gratis",
                checked = appConfig.vipAllIconsFree,
                onCheckedChange = { onUpdateAppConfig(mapOf("vipAllIconsFree" to it), "Unlock VIP Icons Free: ${if (it) "ON" else "OFF"}") }
            )
            IosHairlineDivider()
        }

        if (matchesQuery("grant vip status lencana emas")) {
            IosNavRow(
                icon = Icons.Rounded.Star,
                iconBg = IosAmber,
                title = "23. Grant VIP Status ke User",
                subtitle = "Berikan status VIP + lencana Emas eksklusif",
                onClick = { showVipDialog = true }
            )
            IosHairlineDivider()
        }

        if (matchesQuery("boost channel followers ranking trending")) {
            IosNavRow(
                icon = Icons.Rounded.Bolt,
                iconBg = IosEmerald,
                title = "24. Boost Channel Ranking",
                subtitle = "Dorong channel ke urutan teratas daftar Jelajahi",
                onClick = { showBoostDialog = true }
            )
            IosHairlineDivider()
        }

        if (matchesQuery("force rename username display name ganti nama paksa")) {
            IosNavRow(
                icon = Icons.Rounded.Edit,
                iconBg = IosBlue,
                title = "25. Force Rename User (@username)",
                subtitle = "Ubah @username dan displayName akun target secara paksa",
                onClick = { showRenameDialog = true }
            )
        }
    }

    if (showVipDialog) {
        var userFilter by remember { mutableStateOf("") }
        val q = userFilter.trim().removePrefix("@")
        val filtered = allUsers.filter {
            q.isBlank() || it.displayName.contains(q, ignoreCase = true) || it.username.contains(q, ignoreCase = true) || it.xztId.contains(q, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { showVipDialog = false },
            containerColor = palette.surface1,
            title = { Text("Grant VIP Status (${filtered.size})", color = IosAmber) },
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
                            Text("Tidak ada pengguna yang cocok.", color = palette.textSecondary, fontSize = 12.sp)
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
                                    IosSwitch(checked = u.vipGranted, onCheckedChange = { onGrantVip(u.userId, it) })
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showVipDialog = false }) { Text("Tutup") } }
        )
    }

    if (showBoostDialog) {
        var chanFilter by remember { mutableStateOf("") }
        val q = chanFilter.trim().removePrefix("@")
        val channels = allChats.filter {
            it.chatType == ChatType.CHANNEL.name &&
                (q.isBlank() || it.title.contains(q, ignoreCase = true) || it.channelHandle.contains(q, ignoreCase = true))
        }
        AlertDialog(
            onDismissRequest = { showBoostDialog = false },
            containerColor = palette.surface1,
            title = { Text("Boost Channel Ranking (${channels.size})", color = palette.textPrimary) },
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
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (channels.isEmpty()) {
                            Text("Belum ada channel yang cocok.", color = palette.textSecondary, fontSize = 13.sp)
                        } else {
                            channels.forEach { ch ->
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surface2).padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("${ch.avatarEmoji} ${ch.title} (Skor: ${ch.boostScore})", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(100L to "+100", 500L to "+500", 0L to "Reset").forEach { (score, lbl) ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (score == 0L) IosCrimson.copy(alpha = 0.2f) else IosEmerald.copy(alpha = 0.2f))
                                                    .clickable { onBoostChannel(ch.id, if (score == 0L) 0L else ch.boostScore + score) }
                                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Text(lbl, color = if (score == 0L) IosCrimson else IosEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBoostDialog = false }) { Text("Tutup") } }
        )
    }

    if (showRenameDialog) {
        var targetUser by remember { mutableStateOf(allUsers.firstOrNull()) }
        var userFilter by remember { mutableStateOf("") }
        var newUsername by remember(targetUser?.userId) { mutableStateOf(targetUser?.username.orEmpty()) }
        var newDisplay by remember(targetUser?.userId) { mutableStateOf(targetUser?.displayName.orEmpty()) }
        val q = userFilter.trim().removePrefix("@")
        val filteredUsers = allUsers.filter {
            q.isBlank() || it.displayName.contains(q, ignoreCase = true) || it.username.contains(q, ignoreCase = true) || it.xztId.contains(q, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = palette.surface1,
            title = { Text("Force Rename User", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = userFilter,
                        onValueChange = { userFilter = it },
                        label = { Text("Cari @username / nama") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        filteredUsers.forEach { u ->
                            val picked = targetUser?.userId == u.userId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (picked) palette.accent else palette.surface2)
                                    .clickable { targetUser = u }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text("@${u.username}", color = Color.White, fontSize = 11.sp)
                            }
                        }
                    }
                    OutlinedTextField(value = newDisplay, onValueChange = { newDisplay = it }, label = { Text("Display Name Baru") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newUsername, onValueChange = { newUsername = it }, label = { Text("@username Baru") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val u = targetUser
                        if (u != null && newUsername.isNotBlank()) {
                            onForceRenameUser(u.userId, newUsername, newDisplay.ifBlank { null })
                            showRenameDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Terapkan") }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Batal") } }
        )
    }
}

@Composable
internal fun DevCategoryEAnalyticsServer(
    allUsers: List<UserPrivate>,
    allChats: List<ChatRoom>,
    allStories: List<StoryPost>,
    reports: List<DeveloperReport>,
    auditLogs: List<DeveloperAuditLog>,
    matchesQuery: (String) -> Boolean,
    onPurgeExpiredMedia: () -> Unit,
    onResolveReport: (String, String) -> Unit,
    onExportBackupJson: ((String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalIxztPalette.current
    var showReportsDialog by remember { mutableStateOf(false) }
    var showAuditDialog by remember { mutableStateOf(false) }
    var exportedJson by remember { mutableStateOf<String?>(null) }

    val showAny = matchesQuery("analitik server statistik counter cleaner cache story report inbox feedback audit log export json backup")
    if (!showAny) return

    val channelCount = allChats.count { it.chatType == ChatType.CHANNEL.name }
    val groupCount = allChats.count { it.chatType == ChatType.GROUP.name }
    val openReportCount = reports.count { it.status == "OPEN" }
    val mediaFootprintKb = remember(allUsers, allStories) {
        (allUsers.sumOf { it.avatarPhotoBase64.length + it.bannerPhotoBase64.length } +
            allStories.sumOf { it.imageBase64.length }) / 1024
    }

    IosGroupedSection(header = "E. Analitik & Server (26–30)") {
        if (matchesQuery("analitik statistik live counter user chat story media")) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("26. Live Telemetri Server iXZT", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniCard("Users", "${allUsers.size}", IosCyan, Modifier.weight(1f))
                    StatMiniCard("Grup / Chat", "${allChats.size} ($groupCount g)", IosBlue, Modifier.weight(1f))
                    StatMiniCard("Channel", "$channelCount", IosVioletNeon, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniCard("Story Aktif", "${allStories.size}", IosEmerald, Modifier.weight(1f))
                    StatMiniCard("Laporan Open", "$openReportCount", IosAmber, Modifier.weight(1f))
                    StatMiniCard("Media Cache", "$mediaFootprintKb KB", palette.accent, Modifier.weight(1f))
                }
            }
            IosHairlineDivider()
        }

        if (matchesQuery("cleaner bersihkan media story kadaluwarsa")) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPurgeExpiredMedia() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(IosEmerald),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("27. Media & Expired Story Cleaner", color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text("Hapus status yang sudah melewati batas 24 jam dari server", color = palette.textSecondary, fontSize = 12.sp)
                }
                Text("Bersihkan", color = IosEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            IosHairlineDivider()
        }

        if (matchesQuery("report feedback inbox laporan bug user")) {
            IosNavRow(
                icon = Icons.Rounded.Report,
                iconBg = IosCrimson,
                title = "28. Report & Feedback Inbox ($openReportCount baru)",
                subtitle = "Baca laporan channel, bug, & masukan dari pengguna",
                onClick = { showReportsDialog = true }
            )
            IosHairlineDivider()
        }

        if (matchesQuery("audit log riwayat developer immutable")) {
            IosNavRow(
                icon = Icons.Rounded.History,
                iconBg = IosVioletNeon,
                title = "29. Immutable Developer Audit Log (${auditLogs.size})",
                subtitle = "Riwayat permanen seluruh tindakan Owner/Developer",
                onClick = { showAuditDialog = true }
            )
            IosHairlineDivider()
        }

        if (matchesQuery("export backup database json")) {
            IosNavRow(
                icon = Icons.Rounded.CloudDownload,
                iconBg = IosBlue,
                title = "30. Export Full Database JSON Backup",
                subtitle = "Unduh & bagikan snapshot JSON users, chats, config & laporan",
                onClick = { onExportBackupJson { exportedJson = it } }
            )
        }
    }

    if (showReportsDialog) {
        AlertDialog(
            onDismissRequest = { showReportsDialog = false },
            containerColor = palette.surface1,
            title = { Text("Report & Feedback Inbox (${reports.size})", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (reports.isEmpty()) {
                        Text("Belum ada laporan atau masukan masuk.", color = palette.textSecondary, fontSize = 13.sp)
                    } else {
                        reports.take(10).forEach { rep ->
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surface2).padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${rep.targetType} • ${rep.reporterName}", color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(rep.status, color = if (rep.status == "RESOLVED") IosEmerald else IosAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(rep.reason, color = palette.textPrimary, fontSize = 13.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onResolveReport(rep.id, "REVIEWED") }) { Text("Reviewed", fontSize = 11.sp) }
                                    TextButton(onClick = { onResolveReport(rep.id, "RESOLVED") }) { Text("Resolved", color = IosEmerald, fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showReportsDialog = false }) { Text("Tutup") } }
        )
    }

    if (showAuditDialog) {
        AlertDialog(
            onDismissRequest = { showAuditDialog = false },
            containerColor = palette.surface1,
            title = { Text("Developer Audit Log", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (auditLogs.isEmpty()) {
                        Text("Belum ada catatan audit.", color = palette.textSecondary, fontSize = 13.sp)
                    } else {
                        auditLogs.take(12).forEach { log ->
                            val ts = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(log.createdAt?.toDate() ?: Date())
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surface2).padding(9.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(log.action, color = IosCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(ts, color = palette.textSecondary, fontSize = 10.sp)
                                }
                                if (log.detail.isNotBlank()) {
                                    Text(log.detail, color = palette.textPrimary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAuditDialog = false }) { Text("Tutup") } }
        )
    }

    exportedJson?.let { json ->
        AlertDialog(
            onDismissRequest = { exportedJson = null },
            containerColor = palette.surface1,
            title = { Text("JSON Database Backup Siap", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ukuran snapshot: ${json.length} karakter.", color = IosEmerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(json.take(450) + if (json.length > 450) "..." else "", color = palette.textSecondary, fontSize = 11.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Bagikan Backup JSON iXZT"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Bagikan File") }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("iXZT Backup JSON", json))
                    exportedJson = null
                }) { Text("Salin JSON") }
            }
        )
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalIxztPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface2)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(value, color = accent, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, color = palette.textSecondary, fontSize = 10.sp, maxLines = 1)
    }
}
