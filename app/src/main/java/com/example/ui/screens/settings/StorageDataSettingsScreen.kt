package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChatRoom
import com.example.model.IxztExtendedSettings
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette

@Composable
fun StorageDataSettingsScreen(
    ext: IxztExtendedSettings,
    chats: List<ChatRoom>,
    onBack: () -> Unit,
    onUpdateExtended: ((IxztExtendedSettings) -> IxztExtendedSettings) -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalIxztPalette.current
    var pickerMode by remember { mutableStateOf<String?>(null) }
    var showProxyDialog by remember { mutableStateOf(false) }

    val mediaMb = remember(chats.size) { (chats.size * 4.2f + 12.5f) }
    val cacheMb = if (ext.cacheClearedAt > 0L) 1.2f else 18.4f
    val totalMb = mediaMb + cacheMb

    Column(modifier = Modifier.fillMaxSize().background(palette.background)) {
        SettingsSubScreenTopBar("Penyimpanan & Data", "Ruang Penyimpanan, Jaringan & Kualitas Media", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                IosGroupedSection(header = "Manage Storage") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Terpakai di iXZT", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("${"%.1f".format(totalMb)} MB", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(palette.surface2),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(modifier = Modifier.weight(mediaMb / totalMb).fillMaxHeight().background(IosBlue))
                            Box(modifier = Modifier.weight(cacheMb / totalMb).fillMaxHeight().background(IosAmber))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("● Media & Chat: ${"%.1f".format(mediaMb)} MB", color = IosBlue, fontSize = 11.sp)
                            Text("● Cache: ${"%.1f".format(cacheMb)} MB", color = IosAmber, fontSize = 11.sp)
                        }
                    }
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.DeleteSweep,
                        iconBg = IosAmber,
                        title = "Bersihkan Cache Media",
                        trailingValue = "${"%.1f".format(cacheMb)} MB",
                        onClick = {
                            onUpdateExtended { it.copy(cacheClearedAt = System.currentTimeMillis()) }
                            onToast("Cache berhasil dibersihkan!")
                        }
                    )
                }
            }

            item {
                IosGroupedSection(header = "Network & Calls") {
                    IosNavRow(
                        icon = Icons.Rounded.DataUsage,
                        iconBg = IosEmerald,
                        title = "Network Usage",
                        subtitle = "Terkirim: ${(chats.size * 3 + 18)} MB • Diterima: ${(chats.size * 5 + 31)} MB",
                        onClick = { onToast("Statistik penggunaan jaringan iXZT Real-Time") }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.CellTower,
                        iconBg = IosBlue,
                        title = "Use Less Data for Calls",
                        checked = ext.useLessDataForCalls,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(useLessDataForCalls = v) } }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Public,
                        iconBg = IosVioletNeon,
                        title = "Proxy Settings",
                        subtitle = if (ext.proxyEnabled && ext.proxyHost.isNotBlank()) ext.proxyHost else "Nonaktif",
                        trailingValue = if (ext.proxyEnabled) "Aktif" else "Off",
                        onClick = { showProxyDialog = true }
                    )
                }
            }

            item {
                IosGroupedSection(header = "Media Quality & Auto-Download") {
                    IosNavRow(
                        icon = Icons.Rounded.HighQuality,
                        iconBg = IosCyan,
                        title = "Media Upload Quality",
                        trailingValue = if (ext.mediaUploadQuality == "HD") "HD Original" else "Standard",
                        onClick = {
                            val next = if (ext.mediaUploadQuality == "HD") "STANDARD" else "HD"
                            onUpdateExtended { it.copy(mediaUploadQuality = next) }
                        }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.CloudDownload,
                        iconBg = IosBlue,
                        title = "Auto-Download Quality",
                        trailingValue = if (ext.autoDownloadQuality == "HD") "HD Original" else "Standard",
                        onClick = {
                            val next = if (ext.autoDownloadQuality == "HD") "STANDARD" else "HD"
                            onUpdateExtended { it.copy(autoDownloadQuality = next) }
                        }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.SignalCellularAlt,
                        iconBg = IosEmerald,
                        title = "When Using Mobile Data",
                        trailingValue = ext.autoDownloadMobile,
                        onClick = { pickerMode = "MOBILE" }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Wifi,
                        iconBg = IosBlue,
                        title = "When Connected on Wi-Fi",
                        trailingValue = ext.autoDownloadWifi,
                        onClick = { pickerMode = "WIFI" }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Public,
                        iconBg = IosCrimson,
                        title = "When Roaming",
                        trailingValue = ext.autoDownloadRoaming,
                        onClick = { pickerMode = "ROAMING" }
                    )
                }
            }
        }
    }

    if (pickerMode != null) {
        val current = when (pickerMode) {
            "MOBILE" -> ext.autoDownloadMobile
            "WIFI" -> ext.autoDownloadWifi
            else -> ext.autoDownloadRoaming
        }
        val options = listOf("None", "Photos", "Photos & Audio", "All Media")
        AlertDialog(
            onDismissRequest = { pickerMode = null },
            containerColor = palette.surface1,
            title = { Text("Unduh Otomatis Media", color = palette.textPrimary) },
            text = {
                Column {
                    options.forEach { opt ->
                        IosRadioRow(
                            title = opt,
                            selected = current == opt,
                            onClick = {
                                when (pickerMode) {
                                    "MOBILE" -> onUpdateExtended { it.copy(autoDownloadMobile = opt) }
                                    "WIFI" -> onUpdateExtended { it.copy(autoDownloadWifi = opt) }
                                    else -> onUpdateExtended { it.copy(autoDownloadRoaming = opt) }
                                }
                                pickerMode = null
                            }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickerMode = null }) { Text("Tutup", color = palette.accent) } }
        )
    }

    if (showProxyDialog) {
        var enabled by remember { mutableStateOf(ext.proxyEnabled) }
        var host by remember { mutableStateOf(ext.proxyHost) }
        AlertDialog(
            onDismissRequest = { showProxyDialog = false },
            containerColor = palette.surface1,
            title = { Text("Pengaturan Proxy iXZT", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    IosToggleRow(
                        icon = Icons.Rounded.Public,
                        iconBg = IosVioletNeon,
                        title = "Gunakan Proxy",
                        checked = enabled,
                        onCheckedChange = { enabled = it }
                    )
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("Host:Port (contoh: proxy.ixzt.app:443)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateExtended { it.copy(proxyEnabled = enabled, proxyHost = host.trim()) }
                        showProxyDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showProxyDialog = false }) { Text("Batal") } }
        )
    }
}
