package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddIcCall
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatDayMonthTime
import com.example.model.CallSession
import com.example.model.ChatRoom
import com.example.model.ChatType
import com.example.model.PublicProfile
import com.example.model.UiState
import com.example.ui.components.iosCircularGlass
import com.example.ui.components.iosGlassSurface
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.LocalIxztPalette
import com.example.ui.theme.LocalIxztStrings

@Composable
fun CallsScreen(
    currentUserId: String,
    callHistoryState: UiState<List<CallSession>>,
    chats: List<ChatRoom>,
    directory: List<PublicProfile>,
    voiceCallEnabled: Boolean = true,
    videoCallEnabled: Boolean = true,
    onStartCallWithRoom: (ChatRoom, String) -> Unit,
    onStartCallWithPeer: (PublicProfile, String) -> Unit
) {
    val palette = LocalIxztPalette.current
    val strings = LocalIxztStrings.current
    var filterMissed by remember { mutableStateOf(false) }
    var showNewCallDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val allCalls = (callHistoryState as? UiState.Success)?.data ?: emptyList()
    val visibleCalls = remember(allCalls, filterMissed) {
        if (filterMissed) allCalls.filter { it.status == "DECLINED" } else allCalls
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = strings.callsTitle,
                    color = palette.textPrimary,
                    style = MaterialTheme.typography.displayLarge,
                    modifier = Modifier.semantics { heading() }
                )
                Text("FaceTime Voice & Video HD • Terenkripsi", color = palette.textSecondary, fontSize = 12.sp)
            }
            IconButton(
                onClick = { showNewCallDialog = true },
                modifier = Modifier
                    .testTag("new_call_button")
                    .minimumInteractiveComponentSize()
                    .iosCircularGlass(44.dp)
            ) {
                Icon(Icons.Rounded.AddIcCall, contentDescription = "Panggilan Baru", tint = palette.accent)
            }
        }

        // Segmented Filter (Semua / Tak Terjawab)
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .iosGlassSurface(14)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(false to "Semua", true to "Tak Terjawab").forEach { (missedOnly, label) ->
                val active = filterMissed == missedOnly
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .semantics { selected = active }
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) palette.surface3 else Color.Transparent)
                        .clickable { filterMissed = missedOnly }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (active) palette.textPrimary else palette.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }

        if (visibleCalls.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .iosGlassSurface(24)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, tint = palette.accent, modifier = Modifier.size(30.dp))
                    }
                    Text(
                        text = if (filterMissed) "Tidak ada panggilan tak terjawab" else "Belum ada riwayat panggilan",
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Mulai panggilan suara atau video iXZT berkualitas HD langsung dari tombol + di kanan atas.",
                        color = palette.textSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = visibleCalls,
                    key = { it.id },
                    contentType = { "call" }
                ) { call ->
                    val isOutgoing = call.callerUid == currentUserId
                    val isMissed = call.status == "DECLINED"
                    val isVideo = call.callType == "VIDEO"
                    val room = chats.firstOrNull { it.id == call.chatId }
                    val title = room?.title ?: call.callerName.ifBlank { "Panggilan iXZT" }
                    val timeText = remember(call.createdAt) {
                        formatDayMonthTime(call.createdAt?.toDate())
                    }

                    val isCallableRoom = room != null && room.chatType != ChatType.CHANNEL.name
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .iosGlassSurface(18)
                            .clickable {
                                if (isCallableRoom && room != null) onStartCallWithRoom(room, call.callType)
                            }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(palette.surface2),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(room?.avatarEmoji ?: "📞", fontSize = 20.sp)
                            }
                            Column {
                                Text(
                                    text = title,
                                    color = if (isMissed) IosCrimson else palette.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isMissed -> Icons.Rounded.CallMissed
                                            isOutgoing -> Icons.Rounded.CallMade
                                            else -> Icons.Rounded.CallReceived
                                        },
                                        contentDescription = null,
                                        tint = if (isMissed) IosCrimson else IosEmerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${if (isVideo) "Video" else "Suara"} • ${if (call.status == "ACTIVE") "Berlangsung" else if (isMissed) "Tak Terjawab" else "Selesai"} • $timeText",
                                        color = palette.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        if (isCallableRoom && room != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (voiceCallEnabled) {
                                    IconButton(
                                        onClick = { onStartCallWithRoom(room, "VOICE") },
                                        modifier = Modifier.minimumInteractiveComponentSize().size(42.dp).clip(CircleShape).background(palette.surface2)
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = "Panggil Suara", tint = palette.accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (videoCallEnabled) {
                                    IconButton(
                                        onClick = { onStartCallWithRoom(room, "VIDEO") },
                                        modifier = Modifier.minimumInteractiveComponentSize().size(42.dp).clip(CircleShape).background(palette.surface2)
                                    ) {
                                        Icon(Icons.Rounded.Videocam, contentDescription = "Panggil Video", tint = palette.accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewCallDialog) {
        val callableRooms = chats.filter { it.chatType == ChatType.DIRECT.name || it.chatType == ChatType.GROUP.name }
        val peers = directory.filter { it.userId != currentUserId }
        AlertDialog(
            onDismissRequest = { showNewCallDialog = false },
            containerColor = palette.surface1,
            title = { Text("Mulai Panggilan Baru", color = palette.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Cari kontak (nama, username, nomor telepon)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.size(12.dp))

                    val filteredQuery = searchQuery.lowercase()
                    val filteredRooms by remember(callableRooms, searchQuery) {
                        callableRooms.filter {
                            it.title.lowercase().contains(filteredQuery)
                        }
                    }
                    val filteredPeers by remember(peers, searchQuery) {
                        peers.filter { peer ->
                            peer.displayName.lowercase().contains(filteredQuery)
                                || peer.username.lowercase().contains(filteredQuery)
                                || peer.phoneNumber.contains(filteredQuery)
                        }
                    }

                    if (filteredRooms.isEmpty() && filteredPeers.isEmpty()) {
                        if (searchQuery.isNotBlank()) {
                            Text(
                                "Tidak ditemukan kontak yang cocok.",
                                color = palette.textSecondary,
                                fontSize = 13.sp
                            )
                        } else if (callableRooms.isEmpty() && peers.isEmpty()) {
                            Text(
                                "Belum ada kontak atau obrolan. Cari @username di tab Chats terlebih dahulu.",
                                color = palette.textSecondary,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        if (filteredRooms.isNotEmpty()) {
                            Text(
                                text = "Obrolan",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            filteredRooms.forEach { room ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.surface2)
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                        Text(room.avatarEmoji.ifBlank { "💬" }, fontSize = 18.sp)
                                        Text(room.title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (voiceCallEnabled) {
                                            IconButton(
                                                onClick = {
                                                    onStartCallWithRoom(room, "VOICE")
                                                    showNewCallDialog = false
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape).background(palette.surface3)
                                            ) {
                                                Icon(Icons.Rounded.Call, contentDescription = "Voice", tint = IosEmerald, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        if (videoCallEnabled) {
                                            IconButton(
                                                onClick = {
                                                    onStartCallWithRoom(room, "VIDEO")
                                                    showNewCallDialog = false
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape).background(palette.surface3)
                                            ) {
                                                Icon(Icons.Rounded.Videocam, contentDescription = "Video", tint = palette.accent, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (filteredPeers.isNotEmpty()) {
                            Text(
                                text = "Kontak",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            filteredPeers.forEach { peer ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.surface2)
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(peer.displayName, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text("@${peer.username}", color = palette.accent, fontSize = 11.sp)
                                        if (peer.phoneNumber.isNotBlank()) {
                                            Text(peer.phoneNumber, color = palette.textSecondary, fontSize = 11.sp)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (voiceCallEnabled) {
                                            IconButton(
                                                onClick = {
                                                    onStartCallWithPeer(peer, "VOICE")
                                                    showNewCallDialog = false
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape).background(palette.surface3)
                                            ) {
                                                Icon(Icons.Rounded.Call, contentDescription = "Voice", tint = IosEmerald, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        if (videoCallEnabled) {
                                            IconButton(
                                                onClick = {
                                                    onStartCallWithPeer(peer, "VIDEO")
                                                    showNewCallDialog = false
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape).background(palette.surface3)
                                            ) {
                                                Icon(Icons.Rounded.Videocam, contentDescription = "Video", tint = palette.accent, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNewCallDialog = false }) { Text("Tutup", color = palette.accent) }
            }
        )
    }
}
