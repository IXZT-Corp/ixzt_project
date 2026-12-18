package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.LockPerson
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccentTheme
import com.example.model.AppConfig
import com.example.model.ChatRoom
import com.example.model.ChatType
import com.example.model.IxztOwnerPrivilege
import com.example.model.UserPrivate
import com.example.ui.components.IosSwitch
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette

@Composable
internal fun DevCategoryGAdvancedGlobalControls(
    appConfig: AppConfig,
    allUsers: List<UserPrivate>,
    allChats: List<ChatRoom>,
    matchesQuery: (String) -> Boolean,
    onUpdateAppConfig: (Map<String, Any>, String) -> Unit,
    onSetCustomFlair: (String, String) -> Unit,
    onForceAddMember: (String, String) -> Unit,
    onForceKickMember: (String, String) -> Unit,
    onSendWarning: (String, String) -> Unit,
    onToggleAutoJoinChat: (String) -> Unit
) {
    val palette = LocalIxztPalette.current

    var showTickerDialog by remember { mutableStateOf(false) }
    var showRegLockDialog by remember { mutableStateOf(false) }
    var showFlairDialog by remember { mutableStateOf(false) }
    var showAutoJoinForceAddDialog by remember { mutableStateOf(false) }
    var showForceKickDialog by remember { mutableStateOf(false) }
    var showWarnDialog by remember { mutableStateOf(false) }

    val showTicker = matchesQuery("ticker banner teks berjalan global atas chat")
    val showSlowMode = matchesQuery("slow mode jeda pelan kirim pesan detik")
    val showToggles = matchesQuery("story ai translate media upload screenshot flag_secure lock pendaftaran verified komunitas")
    val showTheme = matchesQuery("tema aksen global override forced accent theme")
    val showFlair = matchesQuery("custom flair badge label title user")
    val showMembership = matchesQuery("auto join gabung otomatis force add kick keluarkan paksa anggota room")
    val showWarn = matchesQuery("warning peringatan popup resmi user")

    if (!showTicker && !showSlowMode && !showToggles && !showTheme && !showFlair && !showMembership && !showWarn) {
        return
    }

    IosGroupedSection(header = "G. Kontrol Lanjutan v0.0.1.2 (31–43)") {
        if (showTicker) {
            IosNavRow(
                icon = Icons.Rounded.ViewCarousel,
                iconBg = IosCyan,
                title = "31. Global Ticker Banner",
                subtitle = appConfig.globalTickerText.ifBlank { "Tidak aktif • Ketuk untuk pasang banner info atas Chats & Updates" },
                trailingValue = if (appConfig.globalTickerText.isNotBlank()) "AKTIF" else "OFF",
                onClick = { showTickerDialog = true }
            )
            IosHairlineDivider()
        }

        if (showSlowMode) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = IosAmber)
                    Column {
                        Text("32. Global Slow Mode (${appConfig.globalSlowModeSeconds}s)", color = palette.textPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text("Batasi jeda pengiriman pesan antar user biasa di semua room", color = palette.textSecondary, fontSize = 11.sp)
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0L to "Mati", 5L to "5d", 15L to "15d", 30L to "30d", 60L to "60d").forEach { (sec, label) ->
                        val active = appConfig.globalSlowModeSeconds == sec
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) palette.accent else palette.surface2)
                                .clickable {
                                    onUpdateAppConfig(
                                        mapOf("globalSlowModeSeconds" to sec),
                                        if (sec == 0L) "Matikan Global Slow Mode" else "Set Global Slow Mode ${sec} detik"
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(label, color = if (active) Color.White else palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            IosHairlineDivider()
        }

        if (showToggles) {
            IosToggleRow(
                icon = Icons.Rounded.AutoStories,
                iconBg = IosVioletNeon,
                title = "33. Izinkan Buat Story / Status",
                subtitle = "Matikan untuk mengunci pembuatan Status baru secara global",
                checked = appConfig.storyCreateEnabled,
                onCheckedChange = {
                    onUpdateAppConfig(mapOf("storyCreateEnabled" to it), "Story Create ${if (it) "ON" else "OFF"}")
                }
            )
            IosHairlineDivider()
            IosToggleRow(
                icon = Icons.Rounded.AutoAwesome,
                iconBg = IosCyan,
                title = "34. Asisten @ai & Terjemahan",
                subtitle = "Aktif/nonaktifkan Gemini @ai & AI translate bagi user",
                checked = appConfig.aiAssistantEnabled,
                onCheckedChange = {
                    onUpdateAppConfig(mapOf("aiAssistantEnabled" to it), "@ai Assistant ${if (it) "ON" else "OFF"}")
                }
            )
            IosHairlineDivider()
            IosToggleRow(
                icon = Icons.Rounded.CloudUpload,
                iconBg = IosBlue,
                title = "35. Izinkan Upload Media & File",
                subtitle = "Kunci sementara upload foto, video & dokumen user",
                checked = appConfig.mediaUploadEnabled,
                onCheckedChange = {
                    onUpdateAppConfig(mapOf("mediaUploadEnabled" to it), "Media Upload ${if (it) "ON" else "OFF"}")
                }
            )
            IosHairlineDivider()
            IosToggleRow(
                icon = Icons.Rounded.Screenshot,
                iconBg = IosCrimson,
                title = "36. Anti-Screenshot Global",
                subtitle = "Pasang FLAG_SECURE layar penuh untuk semua akun non-developer",
                checked = appConfig.globalScreenshotBlocked,
                onCheckedChange = {
                    onUpdateAppConfig(mapOf("globalScreenshotBlocked" to it), "Global Screenshot Block ${if (it) "ON" else "OFF"}")
                }
            )
            IosHairlineDivider()
            IosNavRow(
                icon = Icons.Rounded.LockPerson,
                iconBg = IosAmber,
                title = "37. Kunci Pendaftaran Akun Baru",
                subtitle = if (appConfig.registrationLocked) appConfig.registrationLockedMessage.ifBlank { "Pendaftaran akun baru dikunci" } else "Terbuka untuk pengguna Google baru",
                trailingValue = if (appConfig.registrationLocked) "LOCKED" else "OPEN",
                onClick = { showRegLockDialog = true }
            )
            IosHairlineDivider()
            IosToggleRow(
                icon = Icons.Rounded.VerifiedUser,
                iconBg = IosEmerald,
                title = "39. Komunitas Resmi Khusus Verified",
                subtitle = "Hanya akun centang biru yang boleh chat di iXZT komunitas",
                checked = appConfig.onlyVerifiedCanPostCommunity,
                onCheckedChange = {
                    onUpdateAppConfig(
                        mapOf("onlyVerifiedCanPostCommunity" to it),
                        "Verified-Only Community Chat ${if (it) "ON" else "OFF"}"
                    )
                }
            )
            IosHairlineDivider()
        }

        if (showTheme) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = IosVioletNeon)
                    Column {
                        Text("38. Paksa Tema Aksen Global", color = palette.textPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text("Override warna aksen seluruh pengguna biasa secara real-time", color = palette.textSecondary, fontSize = 11.sp)
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val options = listOf("NONE" to "Pilihan User") + AccentTheme.entries.map { it.name to it.label }
                    options.forEach { (key, label) ->
                        val active = appConfig.forcedAccentTheme == key
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) palette.accent else palette.surface2)
                                .clickable {
                                    onUpdateAppConfig(mapOf("forcedAccentTheme" to key), "Forced Accent Theme: $label")
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(label, color = if (active) Color.White else palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            IosHairlineDivider()
        }

        if (showFlair) {
            IosNavRow(
                icon = Icons.Rounded.Badge,
                iconBg = IosCyan,
                title = "40. Pasang Custom Flair User",
                subtitle = "Berikan label khusus (mis. Mod, Partner, Core) di samping nama user",
                onClick = { showFlairDialog = true }
            )
            IosHairlineDivider()
        }

        if (showMembership) {
            IosNavRow(
                icon = Icons.Rounded.GroupAdd,
                iconBg = IosEmerald,
                title = "41. Auto-Join Global & Force Add Member",
                subtitle = "${appConfig.autoJoinChatIds.size} room ekstra auto-join + masukkan user paksa",
                onClick = { showAutoJoinForceAddDialog = true }
            )
            IosHairlineDivider()
            IosNavRow(
                icon = Icons.Rounded.PersonRemove,
                iconBg = IosCrimson,
                title = "42. Keluarkan Paksa Anggota (Force Kick)",
                subtitle = "Keluarkan anggota tertentu dari grup atau channel mana pun",
                onClick = { showForceKickDialog = true }
            )
            IosHairlineDivider()
        }

        if (showWarn) {
            IosNavRow(
                icon = Icons.Rounded.WarningAmber,
                iconBg = IosAmber,
                title = "43. Kirim Peringatan Pop-Up Resmi",
                subtitle = "Tampilkan modal peringatan langsung di layar user target",
                onClick = { showWarnDialog = true }
            )
        }
    }

    if (showTickerDialog) {
        var tickerDraft by remember(appConfig.globalTickerText) { mutableStateOf(appConfig.globalTickerText) }
        AlertDialog(
            onDismissRequest = { showTickerDialog = false },
            containerColor = palette.surface1,
            title = { Text("Global Ticker Banner", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = tickerDraft,
                    onValueChange = { tickerDraft = it },
                    label = { Text("Teks ticker (kosongkan untuk menonaktifkan)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateAppConfig(
                            mapOf("globalTickerText" to tickerDraft.trim()),
                            if (tickerDraft.isBlank()) "Hapus Global Ticker" else "Update Global Ticker: ${tickerDraft.trim()}"
                        )
                        showTickerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showTickerDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showRegLockDialog) {
        var lockEnabled by remember(appConfig.registrationLocked) { mutableStateOf(appConfig.registrationLocked) }
        var lockMessage by remember(appConfig.registrationLockedMessage) {
            mutableStateOf(appConfig.registrationLockedMessage.ifBlank { "Pendaftaran akun baru iXZT sedang ditutup sementara oleh Developer." })
        }
        AlertDialog(
            onDismissRequest = { showRegLockDialog = false },
            containerColor = palette.surface1,
            title = { Text("Kunci Pendaftaran Akun Baru", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Kunci Pendaftaran Baru", color = palette.textPrimary, fontSize = 13.sp)
                        IosSwitch(checked = lockEnabled, onCheckedChange = { lockEnabled = it })
                    }
                    OutlinedTextField(
                        value = lockMessage,
                        onValueChange = { lockMessage = it },
                        label = { Text("Pesan untuk pengguna baru") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateAppConfig(
                            mapOf(
                                "registrationLocked" to lockEnabled,
                                "registrationLockedMessage" to lockMessage.trim()
                            ),
                            "Registration Lock: ${if (lockEnabled) "LOCKED" else "OPEN"}"
                        )
                        showRegLockDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Terapkan") }
            },
            dismissButton = {
                TextButton(onClick = { showRegLockDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showFlairDialog) {
        var selectedUid by remember { mutableStateOf("") }
        var flairText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFlairDialog = false },
            containerColor = palette.surface1,
            title = { Text("Pasang Custom Flair User", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = flairText,
                        onValueChange = { flairText = it.take(24) },
                        label = { Text("Teks Flair (kosongkan untuk hapus)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allUsers.forEach { u ->
                            val picked = selectedUid == u.userId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (picked) palette.accent.copy(alpha = 0.22f) else palette.surface2)
                                    .border(0.6.dp, if (picked) palette.accent else Color.Transparent, RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedUid = u.userId
                                        flairText = u.customFlair
                                    }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("@${u.username}", color = palette.accent, fontSize = 11.sp)
                                }
                                if (u.customFlair.isNotBlank()) {
                                    Text(u.customFlair, color = IosCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedUid.isNotBlank(),
                    onClick = {
                        onSetCustomFlair(selectedUid, flairText.trim())
                        showFlairDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Pasang Flair") }
            },
            dismissButton = {
                TextButton(onClick = { showFlairDialog = false }) { Text("Tutup") }
            }
        )
    }

    if (showAutoJoinForceAddDialog) {
        val rooms = allChats.filter { it.chatType == ChatType.GROUP.name || it.chatType == ChatType.CHANNEL.name }
        var selectedChat by remember { mutableStateOf<ChatRoom?>(null) }
        AlertDialog(
            onDismissRequest = { showAutoJoinForceAddDialog = false },
            containerColor = palette.surface1,
            title = {
                Text(
                    text = selectedChat?.let { "Masukkan User ke ${it.title}" } ?: "Auto-Join & Force Add Member",
                    color = palette.textPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedChat == null) {
                        Text(
                            text = "Saluran resmi & komunitas otomatis bergabung untuk semua user. Pilih room untuk Auto-Join ekstra atau masukkan user paksa:",
                            color = palette.textSecondary,
                            fontSize = 11.sp
                        )
                        rooms.forEach { room ->
                            val isCoreOfficial = room.id == IxztOwnerPrivilege.OFFICIAL_COMMUNITY_ID ||
                                room.id == IxztOwnerPrivilege.OFFICIAL_CHANNEL_ID
                            val isAuto = isCoreOfficial || appConfig.autoJoinChatIds.contains(room.id)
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
                                    Text(room.title, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${room.chatType} • ${room.memberUids.size} anggota", color = palette.textSecondary, fontSize = 11.sp)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (!isCoreOfficial) {
                                        TextButton(onClick = { onToggleAutoJoinChat(room.id) }) {
                                            Text(if (isAuto) "Auto ON" else "Auto OFF", color = if (isAuto) IosEmerald else palette.textSecondary, fontSize = 11.sp)
                                        }
                                    }
                                    TextButton(onClick = { selectedChat = room }) {
                                        Text("+ User", color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        val room = selectedChat!!
                        val nonMembers = allUsers.filter { !room.memberUids.contains(it.userId) }
                        if (nonMembers.isEmpty()) {
                            Text("Semua user terdaftar sudah tergabung di room ini.", color = IosEmerald, fontSize = 12.sp)
                        } else {
                            nonMembers.forEach { u ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.surface2)
                                        .clickable {
                                            onForceAddMember(room.id, u.userId)
                                            showAutoJoinForceAddDialog = false
                                        }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("@${u.username}", color = palette.accent, fontSize = 11.sp)
                                    }
                                    Text("Masukkan", color = IosEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (selectedChat != null) selectedChat = null else showAutoJoinForceAddDialog = false
                }) { Text(if (selectedChat != null) "Kembali" else "Tutup", color = palette.accent) }
            }
        )
    }

    if (showForceKickDialog) {
        val rooms = allChats.filter { it.chatType == ChatType.GROUP.name || it.chatType == ChatType.CHANNEL.name }
        var selectedChat by remember { mutableStateOf<ChatRoom?>(null) }
        AlertDialog(
            onDismissRequest = { showForceKickDialog = false },
            containerColor = palette.surface1,
            title = {
                Text(
                    text = selectedChat?.let { "Keluarkan dari ${it.title}" } ?: "Pilih Grup / Channel",
                    color = palette.textPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedChat == null) {
                        rooms.forEach { room ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.surface2)
                                    .clickable { selectedChat = room }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(room.title, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text("${room.memberUids.size} anggota", color = palette.textSecondary, fontSize = 11.sp)
                            }
                        }
                    } else {
                        val room = selectedChat!!
                        val kickables = room.memberUids.filter { it != room.ownerId }
                        if (kickables.isEmpty()) {
                            Text("Tidak ada anggota non-owner untuk dikeluarkan.", color = palette.textSecondary, fontSize = 12.sp)
                        } else {
                            kickables.forEach { uid ->
                                val prof = allUsers.firstOrNull { it.userId == uid }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.surface2)
                                        .clickable {
                                            onForceKickMember(room.id, uid)
                                            showForceKickDialog = false
                                        }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(prof?.displayName ?: uid.take(10), color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        if (prof != null) Text("@${prof.username}", color = palette.accent, fontSize = 11.sp)
                                    }
                                    Text("Keluarkan", color = IosCrimson, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (selectedChat != null) selectedChat = null else showForceKickDialog = false
                }) { Text(if (selectedChat != null) "Kembali" else "Tutup", color = palette.accent) }
            }
        )
    }

    if (showWarnDialog) {
        var targetUid by remember { mutableStateOf("") }
        var warnMessage by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWarnDialog = false },
            containerColor = palette.surface1,
            title = { Text("Kirim Peringatan Pop-Up Resmi", color = IosAmber) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = warnMessage,
                        onValueChange = { warnMessage = it },
                        label = { Text("Isi peringatan untuk pengguna") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allUsers.filter { !IxztOwnerPrivilege.isOwnerEmail(it.email) }.forEach { u ->
                            val picked = targetUid == u.userId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (picked) IosAmber.copy(alpha = 0.2f) else palette.surface2)
                                    .border(0.6.dp, if (picked) IosAmber else Color.Transparent, RoundedCornerShape(10.dp))
                                    .clickable { targetUid = u.userId }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${u.displayName} (@${u.username})", color = palette.textPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = targetUid.isNotBlank() && warnMessage.isNotBlank(),
                    onClick = {
                        onSendWarning(targetUid, warnMessage.trim())
                        showWarnDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IosAmber)
                ) { Text("Kirim Peringatan", color = Color.Black) }
            },
            dismissButton = {
                TextButton(onClick = { showWarnDialog = false }) { Text("Batal") }
            }
        )
    }
}
