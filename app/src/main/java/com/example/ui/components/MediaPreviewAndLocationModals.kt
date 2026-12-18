package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ShareLocation
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.LocationSnapshot
import com.example.core.decodeBase64ToImageBitmap
import com.example.core.fetchCurrentLocationSnapshot
import com.example.core.readVideoThumbnailAndMetadata
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.LocalIxztPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun MediaPreviewSendModal(
    uri: Uri,
    isVideo: Boolean,
    initialHd: Boolean,
    initialViewOnce: Boolean,
    viewOnceEnabled: Boolean = true,
    onDismiss: () -> Unit,
    onConfirmSend: (hdOriginal: Boolean, viewOnce: Boolean, caption: String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalIxztPalette.current
    var hdOriginal by remember(uri) { mutableStateOf(initialHd) }
    var viewOnce by remember(uri, viewOnceEnabled) { mutableStateOf(initialViewOnce && viewOnceEnabled) }
    val effectiveViewOnce = viewOnce && viewOnceEnabled
    var caption by remember(uri) { mutableStateOf("") }
    var previewBitmap by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
    var videoMetaLabel by remember(uri) { mutableStateOf("") }

    LaunchedEffect(uri, isVideo) {
        if (isVideo) {
            val snap = readVideoThumbnailAndMetadata(context, uri)
            if (snap != null) {
                previewBitmap = decodeBase64ToImageBitmap(snap.thumbnailBase64)
                videoMetaLabel = "${snap.title} • ${snap.durationSec}s"
            }
        } else {
            previewBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap!!,
                    contentDescription = "Pratinjau Media",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 76.dp)
                )
            } else {
                Box(modifier = Modifier.align(Alignment.Center)) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }

            if (isVideo) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Video", tint = Color.White, modifier = Modifier.size(36.dp))
                }
            }

            // Top Toolbar with Close + HD Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Batal", tint = Color.White)
                }

                Row(
                    modifier = Modifier
                        .testTag("media_preview_hd_toggle")
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (hdOriginal) IosCyan.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.14f))
                        .border(
                            1.dp,
                            if (hdOriginal) IosCyan else Color.White.copy(alpha = 0.25f),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable { hdOriginal = !hdOriginal }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Hd, contentDescription = "HD", tint = if (hdOriginal) IosCyan else Color.White, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (hdOriginal) "HD Original" else "Standard",
                        color = if (hdOriginal) IosCyan else Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Bottom Caption Bar + (1) View Once Toggle + Send
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (videoMetaLabel.isNotBlank()) {
                    Text(videoMetaLabel, color = Color(0xFFA1A1AA), fontSize = 11.sp)
                }
                if (effectiveViewOnce) {
                    Text(
                        text = "Mode Sekali Lihat (1) aktif — penerima hanya dapat membuka 1x",
                        color = IosAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF1C1C1E))
                            .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicTextField(
                            value = caption,
                            onValueChange = { caption = it },
                            singleLine = true,
                            cursorBrush = SolidColor(palette.accent),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (caption.isEmpty()) {
                                        Text("Tambah keterangan...", color = Color(0xFF8E8E93), fontSize = 14.sp)
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        // (1) View Once Toggle right inside caption bar
                        if (viewOnceEnabled) {
                            Box(
                                modifier = Modifier
                                    .testTag("media_preview_view_once_toggle")
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (effectiveViewOnce) IosAmber else Color.Transparent)
                                    .border(1.5.dp, if (effectiveViewOnce) IosAmber else Color(0xFF8E8E93), CircleShape)
                                    .clickable { viewOnce = !viewOnce },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "1",
                                    color = if (effectiveViewOnce) Color.Black else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .testTag("media_preview_send_button")
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                            .clickable { onConfirmSend(hdOriginal, effectiveViewOnce, caption) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Kirim Media", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun LocationPickerModal(
    onDismiss: () -> Unit,
    onSendLocation: (lat: Double, lng: Double, label: String, liveMinutes: Int) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalIxztPalette.current
    var snapshot by remember { mutableStateOf<LocationSnapshot?>(null) }
    var isFetchingGps by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        snapshot = fetchCurrentLocationSnapshot(context)
        isFetchingGps = false
    }
    val lat = snapshot?.lat ?: -6.2088
    val lng = snapshot?.lng ?: 106.8456
    val addressLabel = when {
        snapshot != null -> snapshot!!.address
        isFetchingGps -> "Mengambil koordinat GPS..."
        else -> String.format(Locale.US, "Pin Lokasi Default • %.4f, %.4f", lat, lng)
    }
    var liveMinutes by remember { mutableIntStateOf(60) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .iosGlassSurface(26)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bagikan Lokasi",
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(addressLabel, color = palette.textSecondary, fontSize = 12.sp)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = palette.textSecondary)
                }
            }

            // Interactive Dark iOS Vector Map Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0A1424))
                    .border(0.6.dp, palette.glassBorder, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 36f
                    var x = 0f
                    while (x < size.width) {
                        drawLine(Color(0x1638B6FF), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(Color(0x1638B6FF), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }
                    // Diagonal avenues
                    drawLine(Color(0x28007AFF), Offset(0f, size.height * 0.7f), Offset(size.width, size.height * 0.25f), strokeWidth = 3f)
                    drawLine(Color(0x2234C759), Offset(size.width * 0.2f, 0f), Offset(size.width * 0.78f, size.height), strokeWidth = 2.5f)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0x44007AFF), Color.Transparent)),
                        radius = 84f,
                        center = Offset(size.width / 2f, size.height / 2f)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = palette.accent, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.4f, %.4f", lat, lng),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

                Button(
                    onClick = { onSendLocation(lat, lng, addressLabel, 0) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send Current Location", fontWeight = FontWeight.SemiBold)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surface2)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.ShareLocation, contentDescription = null, tint = IosEmerald, modifier = Modifier.size(18.dp))
                        Text("Share Live Location", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15 to "15 Menit", 60 to "1 Jam", 480 to "8 Jam").forEach { (mins, lbl) ->
                            val active = liveMinutes == mins
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) IosEmerald.copy(alpha = 0.24f) else palette.surface3)
                                    .border(if (active) 1.dp else 0.dp, if (active) IosEmerald else Color.Transparent, RoundedCornerShape(10.dp))
                                    .semantics { selected = active }
                                    .clickable { liveMinutes = mins }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, color = if (active) IosEmerald else palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                Button(
                    onClick = { onSendLocation(lat, lng, "Live Location (${liveMinutes}m) • $addressLabel", liveMinutes) },
                    colors = ButtonDefaults.buttonColors(containerColor = IosEmerald),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Bagikan Live Location ($liveMinutes Menit)", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
