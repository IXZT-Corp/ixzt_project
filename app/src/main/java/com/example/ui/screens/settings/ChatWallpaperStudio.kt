package com.example.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.loadCustomWallpaperBitmap
import com.example.core.saveCustomWallpaperUri
import com.example.model.IxztCatalog
import com.example.model.IxztExtendedSettings
import com.example.model.UserPrivate
import com.example.ui.theme.LocalIxztPalette
import kotlinx.coroutines.launch

@Composable
fun IxztDoodleWallpaperCanvas(
    wallpaperId: String,
    modifier: Modifier = Modifier
) {
    val bgTop: Color
    val bgBottom: Color
    val strokeColor: Color
    when (wallpaperId) {
        "DOODLE_SPACE" -> {
            bgTop = Color(0xFF040714)
            bgBottom = Color(0xFF0D1429)
            strokeColor = Color(0xFF38B6FF).copy(alpha = 0.22f)
        }
        "DOODLE_MATH" -> {
            bgTop = Color(0xFF080A0F)
            bgBottom = Color(0xFF101521)
            strokeColor = Color(0xFFA78BFA).copy(alpha = 0.20f)
        }
        "DOODLE_GAMING" -> {
            bgTop = Color(0xFF0E0717)
            bgBottom = Color(0xFF190C2B)
            strokeColor = Color(0xFFF472B6).copy(alpha = 0.22f)
        }
        else -> {
            bgTop = Color(0xFF04120C)
            bgBottom = Color(0xFF0B2118)
            strokeColor = Color(0xFF34D399).copy(alpha = 0.22f)
        }
    }

    Canvas(modifier = modifier) {
        drawRect(Brush.verticalGradient(listOf(bgTop, bgBottom)))
        val cols = 4
        val rows = 6
        val cellW = size.width / cols
        val cellH = size.height / rows
        val stroke = Stroke(width = 2.2f)

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cx = c * cellW + cellW * 0.5f
                val cy = r * cellH + cellH * 0.5f
                val idx = (r * cols + c) % 4
                when (wallpaperId) {
                    "DOODLE_SPACE" -> when (idx) {
                        0 -> { // Planet + ring
                            drawCircle(strokeColor, radius = 16f, center = Offset(cx, cy), style = stroke)
                            drawOval(
                                color = strokeColor,
                                topLeft = Offset(cx - 28f, cy - 8f),
                                size = Size(56f, 16f),
                                style = stroke
                            )
                        }
                        1 -> { // Star sparkle
                            drawLine(strokeColor, Offset(cx - 12f, cy), Offset(cx + 12f, cy), strokeWidth = 2f)
                            drawLine(strokeColor, Offset(cx, cy - 12f), Offset(cx, cy + 12f), strokeWidth = 2f)
                        }
                        2 -> { // Crescent moon
                            drawCircle(strokeColor, radius = 13f, center = Offset(cx, cy), style = stroke)
                            drawCircle(bgTop, radius = 10f, center = Offset(cx + 5f, cy - 3f))
                        }
                        else -> { // Orbit dots
                            drawCircle(strokeColor, radius = 20f, center = Offset(cx, cy), style = Stroke(1.5f))
                            drawCircle(strokeColor, radius = 4f, center = Offset(cx + 20f, cy))
                        }
                    }

                    "DOODLE_MATH" -> when (idx) {
                        0 -> { // Triangle
                            val p = Path().apply {
                                moveTo(cx, cy - 16f)
                                lineTo(cx + 16f, cy + 14f)
                                lineTo(cx - 16f, cy + 14f)
                                close()
                            }
                            drawPath(p, strokeColor, style = stroke)
                        }
                        1 -> { // Grid square
                            drawRect(strokeColor, topLeft = Offset(cx - 13f, cy - 13f), size = Size(26f, 26f), style = stroke)
                        }
                        2 -> { // Sine wave
                            val p = Path().apply {
                                moveTo(cx - 20f, cy)
                                quadraticTo(cx - 10f, cy - 14f, cx, cy)
                                quadraticTo(cx + 10f, cy + 14f, cx + 20f, cy)
                            }
                            drawPath(p, strokeColor, style = stroke)
                        }
                        else -> { // Theta circle
                            drawCircle(strokeColor, radius = 13f, center = Offset(cx, cy), style = stroke)
                            drawLine(strokeColor, Offset(cx - 13f, cy), Offset(cx + 13f, cy), strokeWidth = 2f)
                        }
                    }

                    "DOODLE_GAMING" -> when (idx) {
                        0 -> { // D-pad
                            drawLine(strokeColor, Offset(cx - 12f, cy), Offset(cx + 12f, cy), strokeWidth = 4f)
                            drawLine(strokeColor, Offset(cx, cy - 12f), Offset(cx, cy + 12f), strokeWidth = 4f)
                        }
                        1 -> { // PlayStation circle
                            drawCircle(strokeColor, radius = 13f, center = Offset(cx, cy), style = stroke)
                        }
                        2 -> { // Cross X
                            drawLine(strokeColor, Offset(cx - 11f, cy - 11f), Offset(cx + 11f, cy + 11f), strokeWidth = 2.4f)
                            drawLine(strokeColor, Offset(cx + 11f, cy - 11f), Offset(cx - 11f, cy + 11f), strokeWidth = 2.4f)
                        }
                        else -> { // Diamond
                            val p = Path().apply {
                                moveTo(cx, cy - 14f)
                                lineTo(cx + 14f, cy)
                                lineTo(cx, cy + 14f)
                                lineTo(cx - 14f, cy)
                                close()
                            }
                            drawPath(p, strokeColor, style = stroke)
                        }
                    }

                    else -> when (idx) {
                        0 -> { // Leaf
                            val p = Path().apply {
                                moveTo(cx - 14f, cy + 12f)
                                quadraticTo(cx - 14f, cy - 16f, cx + 14f, cy - 14f)
                                quadraticTo(cx + 14f, cy + 14f, cx - 14f, cy + 12f)
                            }
                            drawPath(p, strokeColor, style = stroke)
                        }
                        1 -> { // Ripple ring
                            drawCircle(strokeColor, radius = 15f, center = Offset(cx, cy), style = stroke)
                            drawCircle(strokeColor, radius = 6f, center = Offset(cx, cy), style = stroke)
                        }
                        2 -> { // Water wave
                            val p = Path().apply {
                                moveTo(cx - 18f, cy)
                                quadraticTo(cx - 9f, cy - 10f, cx, cy)
                                quadraticTo(cx + 9f, cy + 10f, cx + 18f, cy)
                            }
                            drawPath(p, strokeColor, style = stroke)
                        }
                        else -> { // Sprout dot
                            drawCircle(strokeColor, radius = 5f, center = Offset(cx, cy - 6f))
                            drawLine(strokeColor, Offset(cx, cy - 1f), Offset(cx, cy + 14f), strokeWidth = 2f)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatRoomWallpaperLayer(
    userPrivate: UserPrivate?,
    ext: IxztExtendedSettings,
    customPhotoTick: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val wallpaperId = userPrivate?.wallpaperId ?: "OLED_PURE"
    val blurModifier = if (ext.wallpaperBlur > 0.5f) Modifier.blur(ext.wallpaperBlur.dp) else Modifier

    Box(modifier = modifier) {
        when (wallpaperId) {
            "CUSTOM_PHOTO" -> {
                val bmp = remember(customPhotoTick, ext.wallpaperHasCustomPhoto) {
                    loadCustomWallpaperBitmap(context)
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Wallpaper Galeri",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().then(blurModifier)
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black))
                }
            }
            "CUSTOM_COLOR" -> {
                val c1 = remember(ext.customBgColorHex) {
                    runCatching { Color(android.graphics.Color.parseColor(ext.customBgColorHex)) }.getOrDefault(Color.Black)
                }
                val c2 = remember(ext.customBgColor2Hex) {
                    runCatching { Color(android.graphics.Color.parseColor(ext.customBgColor2Hex)) }.getOrDefault(Color(0xFF0A192F))
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier)
                        .background(Brush.verticalGradient(listOf(c1, c2)))
                )
            }
            "NEBULA_AURORA" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_nebula),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(0.86f).then(blurModifier)
                )
            }
            "DOODLE_SPACE", "DOODLE_MATH", "DOODLE_GAMING", "DOODLE_NATURE" -> {
                IxztDoodleWallpaperCanvas(
                    wallpaperId = wallpaperId,
                    modifier = Modifier.fillMaxSize().then(blurModifier)
                )
            }
            "SAPPHIRE_GRID" -> Box(
                modifier = Modifier.fillMaxSize().then(blurModifier).background(
                    Brush.verticalGradient(listOf(Color(0xFF040B1A), Color(0xFF000000), Color(0xFF07192E)))
                )
            )
            "VIOLET_MIST" -> Box(
                modifier = Modifier.fillMaxSize().then(blurModifier).background(
                    Brush.verticalGradient(listOf(Color(0xFF140B29), Color(0xFF000000), Color(0xFF1F0C33)))
                )
            )
            else -> {}
        }

        if (ext.wallpaperDim > 0.01f && wallpaperId != "OLED_PURE") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = ext.wallpaperDim.coerceIn(0f, 0.85f)))
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatWallpaperStudioSection(
    userPrivate: UserPrivate?,
    ext: IxztExtendedSettings,
    onUpdateSettings: (Map<String, Any>) -> Unit,
    onUpdateExtended: ((IxztExtendedSettings) -> IxztExtendedSettings) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalIxztPalette.current
    val scope = rememberCoroutineScope()
    var photoTick by remember { mutableIntStateOf(0) }
    val activeWallpaper = userPrivate?.wallpaperId ?: "OLED_PURE"

    val galleryWallpaperLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = saveCustomWallpaperUri(context, uri)
                if (ok) {
                    photoTick++
                    onUpdateSettings(mapOf("wallpaperId" to "CUSTOM_PHOTO"))
                    onUpdateExtended { it.copy(wallpaperHasCustomPhoto = true) }
                    onToast("Wallpaper galeri diterapkan")
                } else {
                    onToast("Gagal memuat gambar galeri")
                }
            }
        }
    }

    val bubbleAccentColor = remember(ext.customBubbleAccentHex, palette.accent) {
        if (ext.customBubbleAccentHex.isBlank()) palette.accent
        else runCatching { Color(android.graphics.Color.parseColor(ext.customBubbleAccentHex)) }.getOrDefault(palette.accent)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Chat Bubble Wallpaper Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black)
                .border(0.6.dp, palette.glassBorder, RoundedCornerShape(18.dp))
        ) {
            ChatRoomWallpaperLayer(
                userPrivate = userPrivate,
                ext = ext,
                customPhotoTick = photoTick,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.incomingBubble)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Wallpaper baru ini terlihat sangat tajam! ✨", color = palette.incomingBubbleText, fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .clip(RoundedCornerShape(16.dp))
                        .background(bubbleAccentColor)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Setuju! Blur & dimming-nya pas banget 💙", color = Color.White, fontSize = 12.sp)
                }
            }
        }

        // 1. Select from Gallery + Blur / Dimming Controls
        Button(
            onClick = {
                galleryWallpaperLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .testTag("select_gallery_wallpaper_button")
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Pilih Foto dari Galeri (Select from Gallery)", fontWeight = FontWeight.SemiBold)
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Blur Latar Belakang: ${ext.wallpaperBlur.toInt()}dp",
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Slider(
                value = ext.wallpaperBlur,
                onValueChange = { v -> onUpdateExtended { it.copy(wallpaperBlur = v) } },
                valueRange = 0f..24f,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
            )
            Text(
                text = "Dimming / Redupkan Latar: ${(ext.wallpaperDim * 100).toInt()}%",
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Slider(
                value = ext.wallpaperDim,
                onValueChange = { v -> onUpdateExtended { it.copy(wallpaperDim = v) } },
                valueRange = 0f..0.8f,
                colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
            )
        }

        // 2. Set a Color (Gradient & Solid Background Presets)
        Text("Set a Color (Warna / Gradien Latar)", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val colorPresets = listOf(
            "#000000" to "#0A192F",
            "#0D1B2A" to "#1B263B",
            "#1A0B2E" to "#2D1B4E",
            "#062019" to "#0D3B2E",
            "#1F0B16" to "#3B1122",
            "#18181B" to "#18181B"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            colorPresets.forEach { (hex1, hex2) ->
                val c1 = Color(android.graphics.Color.parseColor(hex1))
                val c2 = Color(android.graphics.Color.parseColor(hex2))
                val isSelected = activeWallpaper == "CUSTOM_COLOR" &&
                    ext.customBgColorHex == hex1 && ext.customBgColor2Hex == hex2
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(c1, c2)))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) palette.accent else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                        .clickable {
                            onUpdateSettings(mapOf("wallpaperId" to "CUSTOM_COLOR"))
                            onUpdateExtended { it.copy(customBgColorHex = hex1, customBgColor2Hex = hex2) }
                        }
                )
            }
        }

        // Chat Bubble Accent Color Override
        Text("Chat Bubble Accent", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val bubbleAccents = listOf(
            "" to palette.accent,
            "#007AFF" to Color(0xFF007AFF),
            "#BF5AF2" to Color(0xFFBF5AF2),
            "#34C759" to Color(0xFF34C759),
            "#FF375F" to Color(0xFFFF375F),
            "#FF9F0A" to Color(0xFFFF9F0A),
            "#00B4D8" to Color(0xFF00B4D8)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            bubbleAccents.forEach { (hex, col) ->
                val active = ext.customBubbleAccentHex == hex
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(col)
                        .border(
                            width = if (active) 2.5.dp else 0.8.dp,
                            color = if (active) Color.White else Color.White.copy(alpha = 0.2f),
                            shape = CircleShape
                        )
                        .clickable {
                            onUpdateExtended { it.copy(customBubbleAccentHex = hex) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (hex.isEmpty()) {
                        Text("A", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Built-in Collection Grid (Doodle Vector & Aesthetic Presets)
        Text("Koleksi Bawaan (Doodle & Galaksi)", color = palette.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 2
        ) {
            IxztCatalog.wallpapers.forEach { (id, title) ->
                val selected = activeWallpaper == id
                Box(
                    modifier = Modifier
                        .testTag("wallpaper_preset_$id")
                        .fillMaxWidth(0.48f)
                        .height(92.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = if (selected) 2.dp else 0.6.dp,
                            color = if (selected) palette.accent else palette.glassBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onUpdateSettings(mapOf("wallpaperId" to id)) }
                ) {
                    ChatRoomWallpaperLayer(
                        userPrivate = (userPrivate ?: UserPrivate()).copy(wallpaperId = id),
                        ext = ext.copy(wallpaperBlur = 0f, wallpaperDim = 0.15f),
                        modifier = Modifier.fillMaxSize()
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Aktif",
                            tint = palette.accent,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.58f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
