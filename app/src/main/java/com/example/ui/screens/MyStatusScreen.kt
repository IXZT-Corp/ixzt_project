package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.decodeBase64ToImageBitmap
import com.example.model.IxztExtendedSettings
import com.example.model.PublicProfile
import com.example.model.StoryPost
import com.example.model.UserPrivate
import com.example.ui.components.iosGlassSurface
import com.example.ui.components.updates.storyFontFamily
import com.example.ui.components.updates.storyPresetBrush
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.LocalIxztPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MyStatusScreen(
    currentUserId: String,
    userPrivate: UserPrivate?,
    myStories: List<StoryPost>,
    directory: List<PublicProfile>,
    onBack: () -> Unit,
    onViewStory: (StoryPost) -> Unit,
    onBoostStory: (StoryPost) -> Unit,
    onDeleteStory: (String) -> Unit,
    onCreateTextStatus: () -> Unit,
    onCreatePhotoStatus: () -> Unit
) {
    BackHandler { onBack() }

    val palette = LocalIxztPalette.current
    val ext = remember(userPrivate?.settingsBlobJson) {
        IxztExtendedSettings.fromJson(userPrivate?.settingsBlobJson)
    }
    val privacyLabel = remember(ext.statusPrivacy) {
        when (ext.statusPrivacy) {
            "EXCEPT" -> "Kontak saya kecuali..."
            "ONLY_SHARE" -> "Hanya dibagikan ke..."
            else -> "Semua kontak"
        }
    }

    var viewersTarget by remember { mutableStateOf<StoryPost?>(null) }
    var deleteConfirmTarget by remember { mutableStateOf<StoryPost?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar matching Screenshot 1 ("<- Status Saya")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("my_status_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        tint = palette.textPrimary
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Status Saya",
                    color = palette.textPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.glassBorder.copy(alpha = 0.7f))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 140.dp)
            ) {
                if (myStories.isEmpty()) {
                    item(key = "empty_my_status") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                                .iosGlassSurface(20)
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Belum ada status aktif",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Bagikan pembaruan teks, foto, atau musik yang hilang otomatis setelah 24 jam.",
                                color = palette.textSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onCreateTextStatus,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.surface2, contentColor = palette.textPrimary),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Tulis Teks")
                                }
                                Button(
                                    onClick = onCreatePhotoStatus,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Upload Foto")
                                }
                            }
                        }
                    }
                } else {
                    items(myStories, key = { it.id }) { story ->
                        var menuExpanded by remember { mutableStateOf(false) }
                        val bmp = remember(story.imageBase64) { decodeBase64ToImageBitmap(story.imageBase64) }
                        val timeText = remember(story.createdAt) {
                            formatRelativeStatusTime(story.createdAt?.toDate())
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onViewStory(story) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                // Circular Thumbnail Preview
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(storyPresetBrush(story.backgroundPreset)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = story.caption,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = story.caption.ifBlank { "✨" },
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = storyFontFamily(story.fontStyle),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 5.dp)
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { viewersTarget = story }
                                    ) {
                                        Text(
                                            text = "${story.viewerUids.size} tayangan",
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp
                                        )
                                        if (story.boosted) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(IosAmber.copy(alpha = 0.18f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = IosAmber, modifier = Modifier.size(11.dp))
                                                Text("Boost", color = IosAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Text(
                                        text = "$timeText • $privacyLabel",
                                        color = palette.textSecondary,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = { menuExpanded = true },
                                    modifier = Modifier.testTag("my_status_menu_${story.id}")
                                ) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Opsi Status", tint = palette.textSecondary)
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                    containerColor = palette.surface1
                                ) {
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null, tint = palette.textPrimary) },
                                        text = { Text("Lihat Status", color = palette.textPrimary) },
                                        onClick = {
                                            menuExpanded = false
                                            onViewStory(story)
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null, tint = palette.accent) },
                                        text = { Text("Lihat Penonton (${story.viewerUids.size})", color = palette.textPrimary) },
                                        onClick = {
                                            menuExpanded = false
                                            viewersTarget = story
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Rounded.Bolt, contentDescription = null, tint = IosAmber) },
                                        text = { Text(if (story.boosted) "Matikan Boost" else "Boost Status", color = palette.textPrimary) },
                                        onClick = {
                                            menuExpanded = false
                                            onBoostStory(story)
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = IosCrimson) },
                                        text = { Text("Hapus Status", color = IosCrimson) },
                                        onClick = {
                                            menuExpanded = false
                                            deleteConfirmTarget = story
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Encryption & 24h notice matching Screenshot 1
                item(key = "encryption_notice") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 22.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = buildAnnotatedString {
                                append("Status Anda ")
                                withStyle(SpanStyle(color = IosEmerald, fontWeight = FontWeight.Medium)) {
                                    append("terenkripsi end-to-end")
                                }
                                append(". Akan hilang setelah 24 jam.")
                            },
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Stacked Pencil + Camera FABs (bottom-right)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SmallFloatingActionButton(
                onClick = onCreateTextStatus,
                containerColor = palette.surface2,
                contentColor = palette.textPrimary,
                shape = CircleShape,
                modifier = Modifier.testTag("my_status_fab_text")
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Buat Status Teks", modifier = Modifier.size(20.dp))
            }
            FloatingActionButton(
                onClick = onCreatePhotoStatus,
                containerColor = IosEmerald,
                contentColor = Color.Black,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("my_status_fab_camera")
            ) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = "Buat Status Foto")
            }
        }
    }

    viewersTarget?.let { story ->
        AlertDialog(
            onDismissRequest = { viewersTarget = null },
            containerColor = palette.surface1,
            title = { Text("Dilihat oleh (${story.viewerUids.size})", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (story.viewerUids.isEmpty()) {
                        Text("Belum ada yang melihat status ini.", color = palette.textSecondary, fontSize = 13.sp)
                    } else {
                        story.viewerUids.forEach { uid ->
                            val profile = directory.firstOrNull { it.userId == uid }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.surface2)
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(profile?.avatarEmoji?.ifBlank { "⚡" } ?: "👀", fontSize = 18.sp)
                                Column {
                                    Text(
                                        text = if (uid == currentUserId) "Anda" else (profile?.displayName ?: "Pengguna ${uid.take(6)}"),
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    if (profile != null) {
                                        Text("@${profile.username}", color = palette.accent, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewersTarget = null }) { Text("Tutup", color = palette.accent) }
            }
        )
    }

    deleteConfirmTarget?.let { story ->
        AlertDialog(
            onDismissRequest = { deleteConfirmTarget = null },
            containerColor = palette.surface1,
            title = { Text("Hapus status ini?", color = IosCrimson) },
            text = {
                Text(
                    text = "Status ini akan dihapus permanen untuk semua kontak.",
                    color = palette.textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStory(story.id)
                        deleteConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IosCrimson)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmTarget = null }) {
                    Text("Batal", color = palette.textSecondary)
                }
            }
        )
    }
}

private fun formatRelativeStatusTime(date: Date?): String {
    if (date == null) return "Baru saja"
    val diffMs = (System.currentTimeMillis() - date.time).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    return when {
        mins < 2L -> "Baru saja"
        mins < 60L -> "$mins mnt lalu"
        mins < 1440L -> "${mins / 60L} jam lalu"
        else -> SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(date)
    }
}
