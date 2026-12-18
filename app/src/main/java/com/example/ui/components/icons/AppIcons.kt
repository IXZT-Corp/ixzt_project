package com.example.ui.components.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.LocalIxztPalette

enum class IxztAppIconOption(
    val id: String,
    val label: String,
    val subtitle: String
) {
    DEFAULT("DEFAULT", "Default", "iOS 17 Biru Klasik"),
    OLED_DARK("OLED_DARK", "OLED Dark", "Hitam Pekat Elegan"),
    CYBER_XZT("CYBER_XZT", "Cyber XZT", "Neon Ungu & Sian"),
    CHRISTMAS("CHRISTMAS", "Christmas", "Topi Natal & Salju"),
    ROYAL_GOLD("ROYAL_GOLD", "Royal Gold", "Emas Mewah Metalik"),
    AURORA_GLASS("AURORA_GLASS", "Aurora Glass", "Kaca Cahaya Utara"),
    SUNSET_CORAL("SUNSET_CORAL", "Sunset Coral", "Gradien Senja Hangat");

    companion object {
        fun fromId(raw: String?): IxztAppIconOption = when (raw) {
            "IXZT_CLASSIC" -> DEFAULT
            "OLED_STEALTH" -> OLED_DARK
            "NEON_GLASS" -> CYBER_XZT
            "EMERALD_PRO" -> AURORA_GLASS
            else -> entries.firstOrNull { it.id == raw } ?: DEFAULT
        }
    }
}

@Composable
fun IxztAppIconSquircleCanvas(
    iconId: String,
    modifier: Modifier = Modifier
) {
    val option = IxztAppIconOption.fromId(iconId)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(percent = 22)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cr = CornerRadius(w * 0.22f, h * 0.22f)

            val bgBrush = when (option) {
                IxztAppIconOption.DEFAULT -> Brush.linearGradient(
                    colors = listOf(Color(0xFF38B6FF), Color(0xFF0066FF)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
                IxztAppIconOption.OLED_DARK -> Brush.verticalGradient(
                    colors = listOf(Color(0xFF161618), Color(0xFF020203))
                )
                IxztAppIconOption.CYBER_XZT -> Brush.linearGradient(
                    colors = listOf(Color(0xFF280B47), Color(0xFF0B0A17), Color(0xFF062C42))
                )
                IxztAppIconOption.CHRISTMAS -> Brush.linearGradient(
                    colors = listOf(Color(0xFF0D4D33), Color(0xFF0A2E22), Color(0xFF7A121C))
                )
                IxztAppIconOption.ROYAL_GOLD -> Brush.linearGradient(
                    colors = listOf(Color(0xFF2B210B), Color(0xFF0D0A04))
                )
                IxztAppIconOption.AURORA_GLASS -> Brush.linearGradient(
                    colors = listOf(Color(0xFF093640), Color(0xFF16214D), Color(0xFF36144A))
                )
                IxztAppIconOption.SUNSET_CORAL -> Brush.linearGradient(
                    colors = listOf(Color(0xFFFF5E62), Color(0xFFFF9966))
                )
            }

            drawRoundRect(brush = bgBrush, cornerRadius = cr)

            // Extra ambient glow for Aurora / Cyber / Gold
            when (option) {
                IxztAppIconOption.AURORA_GLASS -> {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0x6634C759), Color.Transparent)),
                        radius = w * 0.55f,
                        center = Offset(w * 0.2f, h * 0.25f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0x5538B6FF), Color.Transparent)),
                        radius = w * 0.5f,
                        center = Offset(w * 0.85f, h * 0.8f)
                    )
                }
                IxztAppIconOption.CYBER_XZT -> {
                    drawRoundRect(
                        color = Color(0xFFBF5AF2),
                        topLeft = Offset(w * 0.04f, h * 0.04f),
                        size = Size(w * 0.92f, h * 0.92f),
                        cornerRadius = CornerRadius(w * 0.19f, h * 0.19f),
                        style = Stroke(width = w * 0.035f)
                    )
                }
                IxztAppIconOption.ROYAL_GOLD -> {
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Color(0xFFFDE047), Color(0xFFD97706))),
                        topLeft = Offset(w * 0.04f, h * 0.04f),
                        size = Size(w * 0.92f, h * 0.92f),
                        cornerRadius = CornerRadius(w * 0.19f, h * 0.19f),
                        style = Stroke(width = w * 0.03f)
                    )
                }
                IxztAppIconOption.CHRISTMAS -> {
                    // Crisp falling snowflakes
                    val flakes = listOf(
                        Offset(w * 0.78f, h * 0.2f),
                        Offset(w * 0.86f, h * 0.36f),
                        Offset(w * 0.2f, h * 0.78f),
                        Offset(w * 0.74f, h * 0.82f),
                        Offset(w * 0.5f, h * 0.15f)
                    )
                    flakes.forEachIndexed { idx, pt ->
                        drawCircle(Color.White.copy(alpha = 0.72f), radius = w * (if (idx % 2 == 0) 0.025f else 0.018f), center = pt)
                    }
                }
                else -> {}
            }

            // Crisp iMessage-style speech bubble backdrop inside icon
            val bubbleLeft = w * 0.16f
            val bubbleTop = h * 0.23f
            val bubbleW = w * 0.68f
            val bubbleH = h * 0.52f
            val bubbleColor = when (option) {
                IxztAppIconOption.OLED_DARK -> Color(0xFF1E1E24)
                IxztAppIconOption.CYBER_XZT -> Color(0xFF141129)
                IxztAppIconOption.ROYAL_GOLD -> Color(0xFF231B08)
                IxztAppIconOption.AURORA_GLASS -> Color.White.copy(alpha = 0.22f)
                else -> Color.White.copy(alpha = 0.95f)
            }
            val bubblePath = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = bubbleLeft,
                        top = bubbleTop,
                        right = bubbleLeft + bubbleW,
                        bottom = bubbleTop + bubbleH,
                        radiusX = w * 0.16f,
                        radiusY = h * 0.16f
                    )
                )
                // Tail bottom-left
                moveTo(bubbleLeft + w * 0.14f, bubbleTop + bubbleH - h * 0.04f)
                lineTo(bubbleLeft + w * 0.03f, bubbleTop + bubbleH + h * 0.09f)
                lineTo(bubbleLeft + w * 0.28f, bubbleTop + bubbleH - h * 0.01f)
                close()
            }
            drawPath(bubblePath, color = bubbleColor)

            if (option == IxztAppIconOption.OLED_DARK) {
                drawRoundRect(
                    color = Color(0xFF0A84FF),
                    topLeft = Offset(bubbleLeft, bubbleTop),
                    size = Size(bubbleW, bubbleH),
                    cornerRadius = CornerRadius(w * 0.16f, h * 0.16f),
                    style = Stroke(width = w * 0.025f)
                )
            }

            // Santa hat on top-left corner of bubble for Christmas
            if (option == IxztAppIconOption.CHRISTMAS) {
                val hatPath = Path().apply {
                    moveTo(w * 0.16f, h * 0.27f)
                    lineTo(w * 0.30f, h * 0.09f)
                    lineTo(w * 0.44f, h * 0.25f)
                    close()
                }
                drawPath(hatPath, color = Color(0xFFFF3B30))
                // White fluffy trim
                drawLine(
                    color = Color.White,
                    start = Offset(w * 0.15f, h * 0.27f),
                    end = Offset(w * 0.44f, h * 0.25f),
                    strokeWidth = w * 0.055f,
                    cap = StrokeCap.Round
                )
                // Pom-pom
                drawCircle(Color.White, radius = w * 0.045f, center = Offset(w * 0.30f, h * 0.09f))
            }

            // Glass hairline border
            drawRoundRect(
                color = Color.White.copy(alpha = 0.24f),
                cornerRadius = cr,
                style = Stroke(width = w * 0.015f)
            )
        }

        val textColor = when (option) {
            IxztAppIconOption.DEFAULT -> Color(0xFF0066FF)
            IxztAppIconOption.OLED_DARK -> Color(0xFF38B6FF)
            IxztAppIconOption.CYBER_XZT -> Color(0xFF38B6FF)
            IxztAppIconOption.CHRISTMAS -> Color(0xFFB91C1C)
            IxztAppIconOption.ROYAL_GOLD -> Color(0xFFFACC15)
            IxztAppIconOption.AURORA_GLASS -> Color.White
            IxztAppIconOption.SUNSET_CORAL -> Color(0xFFFF5E62)
        }
        Text(
            text = "iXZT",
            color = textColor,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            letterSpacing = 0.3.sp
        )
    }
}

@Composable
fun IosHomeScreenIconPreview(
    activeIconId: String,
    modifier: Modifier = Modifier
) {
    val activeOption = IxztAppIconOption.fromId(activeIconId)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
                )
            )
            .border(0.6.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("09:41", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Pratinjau Home Screen iOS 17", color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp)
                Text("5G 100%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            // App Row on iOS Home Screen
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IxztAppIconSquircleCanvas(iconId = activeOption.id, modifier = Modifier.size(52.dp))
                    Spacer(Modifier.height(4.dp))
                    Text("iXZT", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                HomeMockIcon(Icons.Rounded.CameraAlt, Color(0xFF3A3A3C), "Kamera")
                HomeMockIcon(Icons.Rounded.Explore, IosBlue, "Safari")
                HomeMockIcon(Icons.Rounded.MusicNote, IosCrimson, "Musik")
            }

            // Frosted Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(IosEmerald),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Phone, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                IxztAppIconSquircleCanvas(iconId = activeOption.id, modifier = Modifier.size(38.dp))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(IosBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun HomeMockIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(percent = 22))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppIconSelectorSection(
    selectedIconId: String,
    vipIconsUnlocked: Boolean = false,
    onSelectIcon: (String) -> Unit
) {
    val palette = LocalIxztPalette.current
    val activeOption = IxztAppIconOption.fromId(selectedIconId)
    var pendingConfirmOption by remember { mutableStateOf<IxztAppIconOption?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (vipIconsUnlocked) {
            Text(
                text = "★ Semua Ikon Kustom VIP Terbuka Gratis",
                color = Color(0xFFFFD60A),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        IosHomeScreenIconPreview(activeIconId = activeOption.id)

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            maxItemsInEachRow = 4
        ) {
            IxztAppIconOption.entries.forEach { option ->
                val selected = activeOption == option
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .testTag("app_icon_option_${option.id}")
                        .width(74.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) palette.accent.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable {
                            if (option != activeOption) {
                                pendingConfirmOption = option
                            }
                        }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        IxztAppIconSquircleCanvas(
                            iconId = option.id,
                            modifier = Modifier
                                .size(56.dp)
                                .border(
                                    width = if (selected) 2.2.dp else 0.dp,
                                    color = if (selected) palette.accent else Color.Transparent,
                                    shape = RoundedCornerShape(percent = 22)
                                )
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Dipilih",
                                tint = palette.accent,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black)
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = option.label,
                        color = if (selected) palette.accent else palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }

    pendingConfirmOption?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingConfirmOption = null },
            containerColor = palette.surface1,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IxztAppIconSquircleCanvas(iconId = target.id, modifier = Modifier.size(44.dp))
                    Column {
                        Text("Ubah Ikon Aplikasi?", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(target.label, color = palette.accent, fontSize = 12.sp)
                    }
                }
            },
            text = {
                Text(
                    text = "Anda telah mengubah ikon iXZT ke \"${target.label}\" (${target.subtitle}). Pratinjau ikon di layar utama akan diperbarui.",
                    color = palette.textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSelectIcon(target.id)
                        pendingConfirmOption = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text("Gunakan Ikon", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmOption = null }) {
                    Text("Batal", color = palette.textSecondary)
                }
            }
        )
    }
}
