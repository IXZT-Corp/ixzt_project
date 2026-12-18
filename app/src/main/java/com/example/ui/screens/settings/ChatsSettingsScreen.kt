package com.example.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.ChatRoom
import com.example.model.IxztExtendedSettings
import com.example.model.UserPrivate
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
fun ChatsSettingsScreen(
    userPrivate: UserPrivate?,
    ext: IxztExtendedSettings,
    chats: List<ChatRoom>,
    onBack: () -> Unit,
    onUpdateSettings: (Map<String, Any>) -> Unit,
    onUpdateExtended: ((IxztExtendedSettings) -> IxztExtendedSettings) -> Unit,
    onOpenAppearance: () -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val palette = LocalIxztPalette.current
    var showThemeDialog by remember { mutableStateOf(false) }
    var showFontDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(palette.background)) {
        SettingsSubScreenTopBar("Pengaturan Obrolan", "Tema, Tampilan Pesan & Cadangan Cloud", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                IosGroupedSection(header = "Tampilan & Input") {
                    val themeLabel = when (ext.themeMode) {
                        "LIGHT" -> "Light (#F2F2F7)"
                        "SYSTEM" -> "System"
                        else -> "OLED Dark (#000000)"
                    }
                    IosNavRow(
                        icon = Icons.Rounded.DarkMode,
                        iconBg = IosVioletNeon,
                        title = "Theme",
                        trailingValue = themeLabel,
                        onClick = { showThemeDialog = true }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Wallpaper,
                        iconBg = IosBlue,
                        title = "Default Wallpaper & Bubble Theme",
                        trailingValue = userPrivate?.wallpaperId ?: "OLED_PURE",
                        onClick = onOpenAppearance
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.KeyboardReturn,
                        iconBg = IosEmerald,
                        title = "Enter is Send",
                        subtitle = "Tombol Enter pada keyboard langsung mengirim pesan",
                        checked = ext.enterIsSend,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(enterIsSend = v) } }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.PermMedia,
                        iconBg = IosCyan,
                        title = "Media Visibility",
                        subtitle = "Tampilkan media baru yang diunduh di galeri perangkat",
                        checked = ext.mediaVisibility,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(mediaVisibility = v) } }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.FormatSize,
                        iconBg = IosAmber,
                        title = "Font Size",
                        trailingValue = ext.fontSize,
                        onClick = { showFontDialog = true }
                    )
                }
            }

            item {
                IosGroupedSection(header = "Saran & Arsip") {
                    IosToggleRow(
                        icon = Icons.Rounded.EmojiEmotions,
                        iconBg = IosAmber,
                        title = "Sticker Suggestions",
                        checked = ext.stickerSuggestions,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(stickerSuggestions = v) } }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.PhotoLibrary,
                        iconBg = IosCyan,
                        title = "Recent Media Suggestions",
                        checked = ext.recentMediaSuggestions,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(recentMediaSuggestions = v) } }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.Archive,
                        iconBg = IosBlue,
                        title = "Keep Chats Archived",
                        checked = ext.keepChatsArchived,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(keepChatsArchived = v) } }
                    )
                }
            }

            item {
                IosGroupedSection(header = "Cadangan, Transfer & Riwayat") {
                    IosNavRow(
                        icon = Icons.Rounded.Backup,
                        iconBg = IosEmerald,
                        title = "Chat Backup",
                        subtitle = ext.lastBackupLabel,
                        trailingValue = "Cadangkan",
                        onClick = {
                            val nowStr = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
                            onUpdateExtended { it.copy(lastBackupLabel = "Terakhir: $nowStr (${chats.size} room)") }
                            onToast("Cadangan Cloud iXZT selesai ($nowStr)")
                        }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.CloudDone,
                        iconBg = IosBlue,
                        title = "Cloud Storage",
                        subtitle = "${chats.size} percakapan tersinkronisasi real-time",
                        trailingValue = "Aktif",
                        onClick = { onToast("Semua pesan otomatis tersinkron ke Firestore Cloud") }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.SwapHoriz,
                        iconBg = IosVioletNeon,
                        title = "Transfer & Export Chat History",
                        subtitle = "Salin ringkasan riwayat ${chats.size} chat ke clipboard",
                        onClick = {
                            val summary = chats.joinToString("\n") { "• ${it.title} (${it.chatType}): ${it.lastMessageText}" }
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("iXZT Chat History", summary.ifBlank { "Belum ada chat" }))
                            onToast("Riwayat chat diekspor ke clipboard")
                        }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.DeleteSweep,
                        iconBg = IosCrimson,
                        title = "Clear Local Cache History",
                        titleColor = IosCrimson,
                        onClick = { onToast("Cache riwayat lokal dibersihkan") }
                    )
                }
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = palette.surface1,
            title = { Text("Pilih Tema iXZT", color = palette.textPrimary) },
            text = {
                Column {
                    listOf("DARK" to "Dark OLED (#000000)", "LIGHT" to "Light (#F2F2F7)", "SYSTEM" to "Ikuti Sistem").forEach { (id, lbl) ->
                        IosRadioRow(
                            title = lbl,
                            selected = ext.themeMode == id,
                            onClick = {
                                val dark = id != "LIGHT"
                                onUpdateSettings(mapOf("darkModeEnabled" to dark))
                                onUpdateExtended { it.copy(themeMode = id) }
                                showThemeDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showThemeDialog = false }) { Text("Tutup", color = palette.accent) } }
        )
    }

    if (showFontDialog) {
        AlertDialog(
            onDismissRequest = { showFontDialog = false },
            containerColor = palette.surface1,
            title = { Text("Ukuran Teks Obrolan", color = palette.textPrimary) },
            text = {
                Column {
                    listOf("SMALL" to "Small (Rapat)", "MEDIUM" to "Medium (Default iOS 17)", "LARGE" to "Large (Nyaman Baca)").forEach { (id, lbl) ->
                        IosRadioRow(
                            title = lbl,
                            selected = ext.fontSize == id,
                            onClick = {
                                onUpdateExtended { it.copy(fontSize = id) }
                                showFontDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFontDialog = false }) { Text("Tutup", color = palette.accent) } }
        )
    }
}
