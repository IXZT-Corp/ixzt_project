package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RingVolume
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.IxztExtendedSettings
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette

@Composable
fun NotificationsSettingsScreen(
    ext: IxztExtendedSettings,
    onBack: () -> Unit,
    onUpdateExtended: ((IxztExtendedSettings) -> IxztExtendedSettings) -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalIxztPalette.current
    var pickerTarget by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(palette.background)) {
        SettingsSubScreenTopBar("Notifikasi Granular", "Pesan, Grup & Panggilan iOS 17", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                IosGroupedSection(header = "Umum") {
                    IosToggleRow(
                        icon = Icons.Rounded.VolumeUp,
                        iconBg = IosBlue,
                        title = "Conversation Tones",
                        subtitle = "Suara lembut saat mengirim & menerima pesan di dalam chat",
                        checked = ext.conversationTones,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(conversationTones = v) } }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.Alarm,
                        iconBg = IosAmber,
                        title = "Unread Reminders",
                        subtitle = "Pengingat berkala di Dynamic Island untuk pesan belum dibaca",
                        checked = ext.unreadReminders,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(unreadReminders = v) } }
                    )
                }
            }

            item {
                IosGroupedSection(header = "Messages (Obrolan Pribadi)") {
                    IosNavRow(
                        icon = Icons.Rounded.MusicNote,
                        iconBg = IosBlue,
                        title = "Notification Tone",
                        trailingValue = ext.msgTone,
                        onClick = { pickerTarget = "MSG_TONE" }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Vibration,
                        iconBg = IosCyan,
                        title = "Vibrate Pattern",
                        trailingValue = ext.msgVibrate,
                        onClick = { pickerTarget = "MSG_VIB" }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconBg = IosCrimson,
                        title = "High Priority Banner Preview",
                        checked = ext.msgHighPriority,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(msgHighPriority = v) } }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.EmojiEmotions,
                        iconBg = IosAmber,
                        title = "Reaction Notifications",
                        checked = ext.msgReactions,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(msgReactions = v) } }
                    )
                }
            }

            item {
                IosGroupedSection(header = "Groups (Obrolan Grup)") {
                    IosNavRow(
                        icon = Icons.Rounded.MusicNote,
                        iconBg = IosVioletNeon,
                        title = "Notification Tone",
                        trailingValue = ext.groupTone,
                        onClick = { pickerTarget = "GRP_TONE" }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Vibration,
                        iconBg = IosCyan,
                        title = "Vibrate Pattern",
                        trailingValue = ext.groupVibrate,
                        onClick = { pickerTarget = "GRP_VIB" }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconBg = IosCrimson,
                        title = "High Priority Banner Preview",
                        checked = ext.groupHighPriority,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(groupHighPriority = v) } }
                    )
                    IosHairlineDivider()
                    IosToggleRow(
                        icon = Icons.Rounded.EmojiEmotions,
                        iconBg = IosAmber,
                        title = "Reaction Notifications",
                        checked = ext.groupReactions,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(groupReactions = v) } }
                    )
                }
            }

            item {
                IosGroupedSection(header = "Calls (Panggilan Suara & Video)") {
                    IosNavRow(
                        icon = Icons.Rounded.RingVolume,
                        iconBg = IosEmerald,
                        title = "Ringtone",
                        trailingValue = ext.callRingtone,
                        onClick = { pickerTarget = "CALL_RING" }
                    )
                    IosHairlineDivider()
                    IosNavRow(
                        icon = Icons.Rounded.Vibration,
                        iconBg = IosCyan,
                        title = "Vibrate Pattern",
                        trailingValue = ext.callVibrate,
                        onClick = { pickerTarget = "CALL_VIB" }
                    )
                }
            }
        }
    }

    if (pickerTarget != null) {
        val (title, options, current) = when (pickerTarget) {
            "MSG_TONE" -> Triple("Nada Pesan Pribadi", listOf("Tri-tone iOS", "Aurora", "Chime", "Glass", "Silent"), ext.msgTone)
            "GRP_TONE" -> Triple("Nada Pesan Grup", listOf("Note", "Tri-tone iOS", "Bamboo", "Pulse", "Silent"), ext.groupTone)
            "CALL_RING" -> Triple("Nada Dering Panggilan", listOf("Reflection (iOS 17)", "Radial", "Apex", "Silk", "Cosmic"), ext.callRingtone)
            "MSG_VIB" -> Triple("Pola Getar Pesan", listOf("Default", "Short", "Heartbeat", "Off"), ext.msgVibrate)
            "GRP_VIB" -> Triple("Pola Getar Grup", listOf("Short", "Default", "Double Tap", "Off"), ext.groupVibrate)
            else -> Triple("Pola Getar Panggilan", listOf("Synchronized", "Heartbeat", "Rapid", "Off"), ext.callVibrate)
        }
        AlertDialog(
            onDismissRequest = { pickerTarget = null },
            containerColor = palette.surface1,
            title = { Text(title, color = palette.textPrimary) },
            text = {
                Column {
                    options.forEach { opt ->
                        IosRadioRow(
                            title = opt,
                            selected = current == opt,
                            onClick = {
                                when (pickerTarget) {
                                    "MSG_TONE" -> onUpdateExtended { it.copy(msgTone = opt) }
                                    "GRP_TONE" -> onUpdateExtended { it.copy(groupTone = opt) }
                                    "CALL_RING" -> onUpdateExtended { it.copy(callRingtone = opt) }
                                    "MSG_VIB" -> onUpdateExtended { it.copy(msgVibrate = opt) }
                                    "GRP_VIB" -> onUpdateExtended { it.copy(groupVibrate = opt) }
                                    else -> onUpdateExtended { it.copy(callVibrate = opt) }
                                }
                                pickerTarget = null
                            }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickerTarget = null }) { Text("Tutup", color = palette.accent) } }
        )
    }
}
