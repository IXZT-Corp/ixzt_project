package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChatRoom
import com.example.model.GameType
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette
import kotlinx.coroutines.delay

@Composable
fun WatchPartyBannerPanel(
    chat: ChatRoom,
    expanded: Boolean,
    onSyncUpdate: (url: String, title: String, playing: Boolean, posMs: Long) -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalIxztPalette.current
    AnimatedVisibility(visible = expanded || chat.watchPartyUrl.isNotBlank()) {
        var customUrl by remember(chat.watchPartyUrl) {
            mutableStateOf(chat.watchPartyUrl.ifBlank { "https://ixzt.stream/cosmos-4k.mp4" })
        }
        var customTitle by remember(chat.watchPartyTitle) {
            mutableStateOf(chat.watchPartyTitle.ifBlank { "iXZT Cinema • Cosmic Horizon" })
        }
        var localPosMs by remember(chat.watchPartyPositionMs) { mutableLongStateOf(chat.watchPartyPositionMs) }

        LaunchedEffect(chat.watchPartyPlaying, chat.watchPartyPositionMs) {
            localPosMs = chat.watchPartyPositionMs
            while (chat.watchPartyPlaying) {
                delay(1000L)
                localPosMs = (localPosMs + 1000L) % 180_000L
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .iosGlassSurface(18)
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.LiveTv, contentDescription = "Watch Party", tint = IosCyan, modifier = Modifier.size(18.dp))
                    Column {
                        Text(
                            text = customTitle,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (chat.watchPartyPlaying) "Sedang Sinkronisasi • Live" else "Dijeda bersama",
                            color = if (chat.watchPartyPlaying) IosEmerald else palette.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            onSyncUpdate(customUrl, customTitle, !chat.watchPartyPlaying, localPosMs)
                        }
                    ) {
                        Icon(
                            imageVector = if (chat.watchPartyPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause Watch Party",
                            tint = palette.accent
                        )
                    }
                    IconButton(onClick = {
                        onSyncUpdate("", "", false, 0L)
                        onClose()
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup Watch Party", tint = palette.textSecondary)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF0E1B3A), Color(0xFF28164A), Color(0xFF0A243B))
                        )
                    )
                    .padding(10.dp)
            ) {
                Text(
                    text = if (chat.watchPartyPlaying) "▶ Memutar sinkron (${localPosMs / 1000}s / 180s)" else "⏸ Watch Party Siap",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                LinearProgressIndicator(
                    progress = { (localPosMs / 180_000f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = IosCyan,
                    trackColor = Color.White.copy(alpha = 0.2f)
                )
            }

            if (expanded) {
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it },
                        singleLine = true,
                        label = { Text("Link Video / Stream", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onSyncUpdate(customUrl, customTitle, true, 0L) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Sync", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun MiniGamesPanel(
    chat: ChatRoom,
    currentUserId: String,
    expanded: Boolean,
    onUpdateGame: (GameType, state: String, nextTurnUid: String, scoreSummary: String) -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalIxztPalette.current
    val activeType = GameType.fromRaw(chat.activeGameType)
    AnimatedVisibility(visible = expanded || activeType != GameType.NONE) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .iosGlassSurface(18)
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.SportsEsports, contentDescription = "Mini Games", tint = IosVioletNeon, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (activeType == GameType.NONE) "Mini-Games Dalam Chat" else activeType.label,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
                Row {
                    if (activeType != GameType.NONE) {
                        IconButton(onClick = {
                            onUpdateGame(GameType.NONE, "", "", "")
                            onClose()
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Tutup game", tint = palette.textSecondary)
                        }
                    } else {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = palette.textSecondary)
                        }
                    }
                }
            }

            if (activeType == GameType.NONE) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GameChoiceChip("Tic-Tac-Toe", Modifier.weight(1f)) {
                        onUpdateGame(GameType.TICTACTOE, "_________", currentUserId, "Giliran X")
                    }
                    GameChoiceChip("Suit / RPS", Modifier.weight(1f)) {
                        onUpdateGame(GameType.RPS, "READY:0:0", currentUserId, "Skor 0 - 0")
                    }
                    GameChoiceChip("Tebak Kata", Modifier.weight(1f)) {
                        onUpdateGame(GameType.WORDGUESS, "CLOUD|", currentUserId, "Clue: Penyimpanan daring iXZT")
                    }
                }
            } else {
                if (chat.activeGameScoreSummary.isNotBlank()) {
                    Text(
                        text = chat.activeGameScoreSummary,
                        color = IosAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(8.dp))
                }
                when (activeType) {
                    GameType.TICTACTOE -> {
                        val board = chat.activeGameState.padEnd(9, '_').take(9)
                        val xCount = board.count { it == 'X' }
                        val oCount = board.count { it == 'O' }
                        val nextMark = if (xCount <= oCount) 'X' else 'O'
                        val winner = checkTttWinner(board)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (r in 0..2) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    for (c in 0..2) {
                                        val idx = r * 3 + c
                                        val ch = board[idx]
                                        Box(
                                            modifier = Modifier
                                                .padding(vertical = 3.dp)
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.surface2)
                                                .border(0.6.dp, palette.glassBorder, RoundedCornerShape(12.dp))
                                                .clickable(enabled = ch == '_' && winner == null) {
                                                    val nextBoard = board.toCharArray().also { it[idx] = nextMark }.concatToString()
                                                    val w = checkTttWinner(nextBoard)
                                                    val summary = when {
                                                        w != null -> "Pemenang: $w! 🎉"
                                                        !nextBoard.contains('_') -> "Seri!"
                                                        else -> "Giliran ${if (nextMark == 'X') 'O' else 'X'}"
                                                    }
                                                    onUpdateGame(GameType.TICTACTOE, nextBoard, currentUserId, summary)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (ch == '_') "" else ch.toString(),
                                                color = if (ch == 'X') palette.accent else IosVioletNeon,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onUpdateGame(GameType.TICTACTOE, "_________", currentUserId, "Giliran X")
                                    }
                                    .padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Main Lagi", color = palette.textSecondary, fontSize = 12.sp)
                            }
                        }
                    }

                    GameType.RPS -> {
                        val parts = chat.activeGameState.split(":")
                        val myScore = parts.getOrNull(1)?.toIntOrNull() ?: 0
                        val botScore = parts.getOrNull(2)?.toIntOrNull() ?: 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            listOf("✊" to "Batu", "✌️" to "Gunting", "✋" to "Kertas").forEach { (emoji, name) ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.surface2)
                                        .clickable {
                                            val opp = listOf("Batu", "Gunting", "Kertas").random()
                                            val win = (name == "Batu" && opp == "Gunting") ||
                                                (name == "Gunting" && opp == "Kertas") ||
                                                (name == "Kertas" && opp == "Batu")
                                            val nextMy = if (win) myScore + 1 else myScore
                                            val nextOpp = if (!win && name != opp) botScore + 1 else botScore
                                            val msg = if (name == opp) "Seri ($name)" else if (win) "Menang! $name vs $opp" else "Kalah ($name vs $opp)"
                                            onUpdateGame(GameType.RPS, "$name:$nextMy:$nextOpp", currentUserId, "$msg • Skor $nextMy - $nextOpp")
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(emoji, fontSize = 24.sp)
                                    Text(name, color = palette.textPrimary, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    GameType.WORDGUESS -> {
                        val word = chat.activeGameState.substringBefore("|").ifBlank { "CLOUD" }
                        val guessed = chat.activeGameState.substringAfter("|", "")
                        var input by remember { mutableStateOf("") }
                        Column {
                            Text(
                                text = word.map { if (guessed.contains(it) || guessed == word) it else '_' }.joinToString(" "),
                                color = palette.textPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = input,
                                    onValueChange = { input = it.uppercase().take(12) },
                                    singleLine = true,
                                    placeholder = { Text("Tebak kata...", fontSize = 12.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (input == word) {
                                            onUpdateGame(GameType.WORDGUESS, "$word|$word", currentUserId, "Benar! Kata adalah $word 🎉")
                                        } else {
                                            val merged = (guessed + input).toList().distinct().joinToString("")
                                            onUpdateGame(GameType.WORDGUESS, "$word|$merged", currentUserId, "Coba lagi! Petunjuk: Penyimpanan daring")
                                        }
                                        input = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                                ) {
                                    Text("Cek")
                                }
                            }
                        }
                    }

                    GameType.NONE -> {}
                }
            }
        }
    }
}

@Composable
private fun GameChoiceChip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalIxztPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface2)
            .border(0.6.dp, palette.glassBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun checkTttWinner(b: String): Char? {
    val lines = listOf(
        Triple(0, 1, 2), Triple(3, 4, 5), Triple(6, 7, 8),
        Triple(0, 3, 6), Triple(1, 4, 7), Triple(2, 5, 8),
        Triple(0, 4, 8), Triple(2, 4, 6)
    )
    for ((i, j, k) in lines) {
        if (b[i] != '_' && b[i] == b[j] && b[j] == b[k]) return b[i]
    }
    return null
}
