package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SecureStorage
import com.example.model.DeletedVaultItem
import com.example.model.DirectChatPermission
import com.example.model.IxztExtendedSettings
import com.example.model.PrivacyLevel
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.ui.components.ChatLockPinDialog
import com.example.ui.components.IosPermissionManagerModal
import com.example.ui.components.SecureSurfaceEffect
import com.example.ui.components.rememberDevicePermissions
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette

@Composable
fun PrivacySettingsScreen(
    userPrivate: UserPrivate?,
    ext: IxztExtendedSettings,
    vaultState: UiState<List<DeletedVaultItem>>,
    onBack: () -> Unit,
    onUpdateSettings: (Map<String, Any>) -> Unit,
    onUpdateExtended: ((IxztExtendedSettings) -> IxztExtendedSettings) -> Unit,
    onUnblockUser: (String) -> Unit,
    onPinConfigured: () -> Unit = {},
    onSensitiveSurfaceChange: (Boolean) -> Unit = {}
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val palette = LocalIxztPalette.current
    val (perms, _) = rememberDevicePermissions()
    var showPinDialog by remember { mutableStateOf(false) }
    var showDisappearDialog by remember { mutableStateOf(false) }
    var showVaultDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showPermissionManager by remember { mutableStateOf(false) }
    val hasPinConfigured = remember(userPrivate?.userId, userPrivate?.chatLockPin, showPinDialog) {
        SecureStorage.hasPinConfigured(context, userPrivate?.userId.orEmpty()) ||
            userPrivate?.chatLockPin == "CONFIGURED"
    }

    val vaultItems = (vaultState as? UiState.Success)?.data ?: emptyList()
    val blocked = userPrivate?.blockedUserIds ?: emptyList()

    fun cyclePrivacy(key: String, current: String) {
        val list = PrivacyLevel.entries
        val cur = PrivacyLevel.fromRaw(current)
        val next = list[(list.indexOf(cur) + 1) % list.size]
        onUpdateSettings(mapOf(key to next.name))
    }

    Column(modifier = Modifier.fillMaxSize().background(palette.background)) {
        SettingsSubScreenTopBar("Privasi & Ghost Mode", "Kontrol Ghost, Anti-Delete & Privasi Granular", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                IosGroupedSection(header = "Mode Hantu & Anti-Delete") {
                    IosToggleRow(
                        icon = Icons.Rounded.VisibilityOff,
                        iconBg = IosVioletNeon,
                        title = "Ghost Mode",
                        subtitle = "Baca pesan & lihat Status tanpa centang biru / status online",
                        checked = userPrivate?.ghostMode == true,
                        onCheckedChange = { onUpdateSettings(mapOf("ghostMode" to it)) }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.DeleteSweep,
                        iconBg = IosAmber,
                        title = "Anti-Delete Vault",
                        subtitle = "Simpan otomatis pesan yang ditarik pengirim",
                        checked = userPrivate?.antiDeleteEnabled == true,
                        onCheckedChange = { onUpdateSettings(mapOf("antiDeleteEnabled" to it)) }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Security,
                        iconBg = IosCyan,
                        title = "Buka Anti-Delete Vault",
                        trailingValue = "${vaultItems.size} item",
                        onClick = { showVaultDialog = true }
                    )
                }
            }

            item {
                IosGroupedSection(header = "Siapa Dapat Melihat Saya") {
                    IosNavRow(
                        icon = Icons.Rounded.Visibility,
                        iconBg = IosBlue,
                        title = "Last Seen & Online",
                        trailingValue = PrivacyLevel.fromRaw(userPrivate?.lastSeenVisibility).label,
                        onClick = { cyclePrivacy("lastSeenVisibility", userPrivate?.lastSeenVisibility ?: "EVERYONE") }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.AccountCircle,
                        iconBg = IosEmerald,
                        title = "Profile Picture Privacy",
                        trailingValue = PrivacyLevel.fromRaw(userPrivate?.avatarVisibility).label,
                        onClick = { cyclePrivacy("avatarVisibility", userPrivate?.avatarVisibility ?: "EVERYONE") }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Info,
                        iconBg = IosCyan,
                        title = "About / Bio Privacy",
                        trailingValue = PrivacyLevel.fromRaw(userPrivate?.bioVisibility).label,
                        onClick = { cyclePrivacy("bioVisibility", userPrivate?.bioVisibility ?: "EVERYONE") }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.AutoAwesome,
                        iconBg = IosVioletNeon,
                        title = "Status Privacy",
                        trailingValue = PrivacyLevel.fromRaw(ext.statusPrivacy).label,
                        onClick = {
                            val list = PrivacyLevel.entries
                            val cur = PrivacyLevel.fromRaw(ext.statusPrivacy)
                            val next = list[(list.indexOf(cur) + 1) % list.size]
                            onUpdateExtended { it.copy(statusPrivacy = next.name) }
                        }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.DoneAll,
                        iconBg = IosBlue,
                        title = "Read Receipts (Centang Biru)",
                        subtitle = "Jika mati, Anda juga tidak melihat tanda baca orang lain",
                        checked = userPrivate?.readReceiptsEnabled != false,
                        onCheckedChange = { onUpdateSettings(mapOf("readReceiptsEnabled" to it)) }
                    )
                }
            }

            item {
                IosGroupedSection(header = "Pesan Hilang, Grup & Panggilan") {
                    val timerLabel = when (ext.defaultDisappearSeconds) {
                        86400L -> "24 jam"
                        604800L -> "7 hari"
                        7776000L -> "90 hari"
                        else -> "Off"
                    }
                    IosNavRow(
                        icon = Icons.Rounded.Timer,
                        iconBg = IosAmber,
                        title = "Default Disappearing Message Timer",
                        trailingValue = timerLabel,
                        onClick = { showDisappearDialog = true }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.GroupAdd,
                        iconBg = IosEmerald,
                        title = "Who Can Add Me to Groups",
                        trailingValue = PrivacyLevel.fromRaw(userPrivate?.groupAddPermission).label,
                        onClick = { cyclePrivacy("groupAddPermission", userPrivate?.groupAddPermission ?: "EVERYONE") }
                    )
                    IosHairlineDivider()
                    val directPerm = DirectChatPermission.fromRaw(userPrivate?.directChatPermission)
                    IosNavRow(
                        icon = Icons.Rounded.ChatBubble,
                        iconBg = IosBlue,
                        title = "Direct Chat Permission (@username)",
                        trailingValue = directPerm.label,
                        onClick = {
                            val next = if (directPerm == DirectChatPermission.EVERYONE) "APPROVAL" else "EVERYONE"
                            onUpdateSettings(mapOf("directChatPermission" to next))
                        }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.LocationOn,
                        iconBg = IosEmerald,
                        title = "Live Location Sharing",
                        checked = ext.liveLocationSharing,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(liveLocationSharing = v) } }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.PhoneDisabled,
                        iconBg = IosCrimson,
                        title = "Silence Unknown Callers",
                        checked = ext.silenceUnknownCallers,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(silenceUnknownCallers = v) } }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Block,
                        iconBg = IosCrimson,
                        title = "Blocked Accounts",
                        trailingValue = "${blocked.size}",
                        onClick = { showBlockedDialog = true }
                    )
                }
            }

            item {
                IosGroupedSection(header = "Kunci Aplikasi & Privasi Lanjutan") {
                    IosToggleRow(
                        icon = Icons.Rounded.Lock,
                        iconBg = IosBlue,
                        title = "App Lock (PIN / Biometrik)",
                        subtitle = "Kunci seluruh akses aplikasi iXZT",
                        checked = ext.appLockEnabled,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(appLockEnabled = v) } }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Lock,
                        iconBg = IosVioletNeon,
                        title = "Chat Lock PIN (Folder Tersembunyi)",
                        trailingValue = if (hasPinConfigured) "Terenkripsi (SHA-256)" else "Belum Diatur",
                        onClick = { showPinDialog = true }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.VpnLock,
                        iconBg = IosCyan,
                        title = "Protect IP Address in Calls",
                        subtitle = "Relai panggilan lewat server aman iXZT",
                        checked = ext.hideCallIp,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(hideCallIp = v) } }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.LinkOff,
                        iconBg = IosAmber,
                        title = "Disable Link Previews",
                        subtitle = "Cegah pengambilan metadata URL otomatis",
                        checked = ext.disableLinkPreviews,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(disableLinkPreviews = v) } }
                    )
                }
            }

            item {
                val allowedCount = listOf(
                    perms.notificationsGranted,
                    perms.locationGranted,
                    perms.micGranted,
                    perms.cameraGranted,
                    perms.galleryReady
                ).count { it }
                IosGroupedSection(header = "Izin Perangkat iOS 17 ($allowedCount/5 Aktif)") {
                    IosNavRow(
                        icon = Icons.Rounded.Security,
                        iconBg = if (perms.allGranted) IosEmerald else IosAmber,
                        title = "Kelola Izin Perangkat",
                        subtitle = "Notif: ${if (perms.notificationsGranted) "Allowed" else "Denied"} • Lokasi: ${if (perms.locationGranted) "Allowed" else "Denied"} • Mic/Cam: ${if (perms.micGranted && perms.cameraGranted) "Allowed" else "Perlu Izin"}",
                        trailingValue = if (perms.allGranted) "Lengkap" else "Atur",
                        onClick = { showPermissionManager = true }
                    )
                }
            }
        }
    }

    if (showPermissionManager) {
        IosPermissionManagerModal(onDismiss = { showPermissionManager = false })
    }

    if (showPinDialog) {
        ChatLockPinDialog(
            uid = userPrivate?.userId.orEmpty(),
            forceSetupMode = true,
            onSensitiveSurfaceChange = onSensitiveSurfaceChange,
            onSuccess = { showPinDialog = false },
            onPinConfigured = {
                onUpdateSettings(mapOf("chatLockPin" to "CONFIGURED"))
                onPinConfigured()
            },
            onDismiss = { showPinDialog = false }
        )
    }

    if (showDisappearDialog) {
        val options = listOf(0L to "Off", 86400L to "24 jam", 604800L to "7 hari", 7776000L to "90 hari")
        AlertDialog(
            onDismissRequest = { showDisappearDialog = false },
            containerColor = palette.surface1,
            title = { Text("Default Disappearing Timer", color = palette.textPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    options.forEach { (sec, label) ->
                        IosRadioRow(
                            title = label,
                            selected = ext.defaultDisappearSeconds == sec,
                            onClick = {
                                onUpdateExtended { it.copy(defaultDisappearSeconds = sec) }
                                showDisappearDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDisappearDialog = false }) { Text("Tutup", color = palette.accent) } }
        )
    }

    if (showVaultDialog) {
        AlertDialog(
            onDismissRequest = { showVaultDialog = false },
            containerColor = palette.surface1,
            title = { Text("Anti-Delete Vault (${vaultItems.size})", color = palette.textPrimary) },
            text = {
                SecureSurfaceEffect(enabled = true, onSensitiveSurfaceChange = onSensitiveSurfaceChange)
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (vaultItems.isEmpty()) {
                        Text("Belum ada pesan yang ditarik oleh lawan bicara.", color = palette.textSecondary, fontSize = 13.sp)
                    } else {
                        vaultItems.take(10).forEach { v ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.surface2)
                                    .padding(10.dp)
                            ) {
                                Text("${v.originalSender} • ${v.chatTitle}", color = IosAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(v.originalText, color = palette.textPrimary, fontSize = 13.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showVaultDialog = false }) { Text("Tutup", color = palette.accent) } }
        )
    }

    if (showBlockedDialog) {
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            containerColor = palette.surface1,
            title = { Text("Akun Diblokir (${blocked.size})", color = palette.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (blocked.isEmpty()) {
                        Text("Tidak ada akun yang diblokir.", color = palette.textSecondary, fontSize = 13.sp)
                    } else {
                        blocked.forEach { uid ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(uid.take(18), color = palette.textPrimary, fontSize = 13.sp)
                                TextButton(onClick = { onUnblockUser(uid) }) { Text("Buka Blokir", color = palette.accent) }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBlockedDialog = false }) { Text("Tutup", color = palette.accent) } }
        )
    }
}
