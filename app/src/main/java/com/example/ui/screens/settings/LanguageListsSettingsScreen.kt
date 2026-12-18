package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.UserPrivate
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IxztLocalization
import com.example.ui.theme.LocalIxztPalette

@Composable
fun LanguageListsSettingsScreen(
    userPrivate: UserPrivate?,
    onBack: () -> Unit,
    onSelectLanguage: (String) -> Unit,
    onUpdateCustomLists: (List<String>) -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalIxztPalette.current
    var langQuery by remember { mutableStateOf("") }
    var showAddListDialog by remember { mutableStateOf(false) }

    val activeLang = userPrivate?.appLanguage ?: "id"
    val filteredLanguages = remember(langQuery) {
        if (langQuery.isBlank()) IxztLocalization.languages
        else IxztLocalization.languages.filter {
            it.nativeName.contains(langQuery, ignoreCase = true) ||
                it.englishName.contains(langQuery, ignoreCase = true)
        }
    }
    val customLists = userPrivate?.customLists ?: emptyList()

    Column(modifier = Modifier.fillMaxSize().background(palette.background)) {
        SettingsSubScreenTopBar("Bahasa & Daftar Kustom", "Bahasa Aplikasi Real-Time & Folder Filter Chat", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                IosGroupedSection(
                    header = "App Language",
                    footer = "Memilih bahasa langsung mengubah label tab, filter, dan menu iXZT secara dinamis."
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface2)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        BasicTextField(
                            value = langQuery,
                            onValueChange = { langQuery = it },
                            singleLine = true,
                            cursorBrush = SolidColor(palette.accent),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (langQuery.isEmpty()) {
                                        Text("Cari bahasa (Indonesia, English, Arabic, 日本語...)", color = palette.textSecondary, fontSize = 12.sp)
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    filteredLanguages.forEach { lang ->
                        IosHairlineDivider()
                        IosRadioRow(
                            title = "${lang.flagEmoji} ${lang.nativeName}",
                            subtitle = lang.englishName,
                            selected = activeLang == lang.code,
                            onClick = { onSelectLanguage(lang.code) }
                        )
                    }
                }
            }

            item {
                IosGroupedSection(
                    header = "Lists / Custom Chat Folders (${customLists.size})",
                    footer = "Daftar kustom langsung muncul sebagai tab filter di halaman Chats."
                ) {
                    customLists.forEachIndexed { idx, raw ->
                        val parts = raw.split("|")
                        val name = parts.getOrNull(0).orEmpty()
                        val kind = parts.getOrNull(1).orEmpty()
                        val emoji = parts.getOrNull(2).orEmpty().ifBlank { "📁" }
                        if (idx > 0) IosHairlineDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(emoji, fontSize = 20.sp)
                                Column {
                                    Text(name, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("Kategori: $kind", color = palette.textSecondary, fontSize = 11.sp)
                                }
                            }
                            IconButton(
                                onClick = { onUpdateCustomLists(customLists.filterIndexed { i, _ -> i != idx }) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = IosCrimson, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    IosHairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAddListDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accent)
                        Text("Buat Daftar / Folder Chat Baru", color = palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    if (showAddListDialog) {
        var name by remember { mutableStateOf("") }
        var emoji by remember { mutableStateOf("⭐") }
        var kind by remember { mutableStateOf("FRIENDS") }
        AlertDialog(
            onDismissRequest = { showAddListDialog = false },
            containerColor = palette.surface1,
            title = { Text("Folder Filter Chat Baru", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("⭐", "👥", "💼", "🎮", "📢", "💜").forEach { em ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (emoji == em) palette.accent.copy(alpha = 0.25f) else palette.surface2)
                                    .clickable { emoji = em }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) { Text(em, fontSize = 16.sp) }
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Folder (mis. Teman, Kerja, VIP)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("FRIENDS" to "Pribadi", "WORK" to "Grup", "CHANNELS" to "Channel").forEach { (k, lbl) ->
                            val active = kind == k
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) palette.accent else palette.surface2)
                                    .clickable { kind = k }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(lbl, color = if (active) Color.White else palette.textPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = name.trim().replace("|", "")
                        if (clean.isNotBlank()) {
                            onUpdateCustomLists((customLists + "$clean|$kind|$emoji").take(20))
                            showAddListDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) { Text("Tambah") }
            },
            dismissButton = { TextButton(onClick = { showAddListDialog = false }) { Text("Batal") } }
        )
    }
}
