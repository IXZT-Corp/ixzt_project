package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette

data class DevicePermissionsSnapshot(
    val notificationsGranted: Boolean,
    val locationGranted: Boolean,
    val micGranted: Boolean,
    val cameraGranted: Boolean,
    val galleryReady: Boolean = true
) {
    val allGranted: Boolean
        get() = notificationsGranted && locationGranted && micGranted && cameraGranted
}

fun readDevicePermissions(context: Context): DevicePermissionsSnapshot {
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val fineLocGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarseLocGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val locGranted = fineLocGranted || coarseLocGranted
    val micGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
    val camGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    return DevicePermissionsSnapshot(
        notificationsGranted = notifGranted,
        locationGranted = locGranted,
        micGranted = micGranted,
        cameraGranted = camGranted
    )
}

@Composable
fun rememberDevicePermissions(): Pair<DevicePermissionsSnapshot, () -> Unit> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var tick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                tick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val snapshot = remember(tick) { readDevicePermissions(context) }
    return snapshot to { tick++ }
}

fun openAppPermissionSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    runCatching { context.startActivity(intent) }
}

@Composable
fun IosPermissionManagerModal(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalIxztPalette.current
    val (perms, refresh) = rememberDevicePermissions()

    val multiLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refresh()
    }
    val singleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refresh()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .iosGlassSurface(28)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Izin Perangkat iXZT",
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Aktifkan izin agar chat real-time, Voice Note, panggilan HD & peta berjalan mulus.",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            PermissionItemCard(
                icon = Icons.Rounded.NotificationsActive,
                iconBg = IosCrimson,
                title = "Notifikasi Real-Time",
                description = "Pesan baru, balasan cepat Dynamic Island, panggilan masuk & update channel.",
                granted = perms.notificationsGranted,
                onRequest = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        singleLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openAppPermissionSettings(context)
                    }
                },
                onOpenSettings = { openAppPermissionSettings(context) }
            )

            PermissionItemCard(
                icon = Icons.Rounded.LocationOn,
                iconBg = IosEmerald,
                title = "Lokasi & Live Location",
                description = "Kirim titik koordinat GPS akurat & Live Location 15m/1j/8j di obrolan.",
                granted = perms.locationGranted,
                onRequest = {
                    multiLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                onOpenSettings = { openAppPermissionSettings(context) }
            )

            PermissionItemCard(
                icon = Icons.Rounded.Mic,
                iconBg = IosBlue,
                title = "Mikrofon (Voice Note & Call)",
                description = "Merekam pesan suara dengan gelombang audio & panggilan suara jernih.",
                granted = perms.micGranted,
                onRequest = { singleLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                onOpenSettings = { openAppPermissionSettings(context) }
            )

            PermissionItemCard(
                icon = Icons.Rounded.CameraAlt,
                iconBg = IosVioletNeon,
                title = "Kamera (Video Call & Foto)",
                description = "Video Call FaceTime HD serta foto/video langsung dalam obrolan.",
                granted = perms.cameraGranted,
                onRequest = { singleLauncher.launch(Manifest.permission.CAMERA) },
                onOpenSettings = { openAppPermissionSettings(context) }
            )

            PermissionItemCard(
                icon = Icons.Rounded.PhotoLibrary,
                iconBg = IosCyan,
                title = "Galeri & Media HD",
                description = "Photo Picker Android aman: unggah foto HD, video, dokumen & wallpaper tanpa izin penuh.",
                granted = perms.galleryReady,
                onRequest = {},
                onOpenSettings = { openAppPermissionSettings(context) }
            )

            if (!perms.allGranted) {
                Button(
                    onClick = {
                        val list = mutableListOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.RECORD_AUDIO,
                            Manifest.permission.CAMERA
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            list.add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        multiLauncher.launch(list.toTypedArray())
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .testTag("allow_all_permissions_button")
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Izinkan Semua Sekarang", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { openAppPermissionSettings(context) }) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pengaturan Sistem", color = palette.textSecondary, fontSize = 12.sp)
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surface2),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (perms.allGranted) "Selesai" else "Nanti Saja", color = palette.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun PermissionItemCard(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    description: String,
    granted: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalIxztPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface2.copy(alpha = 0.72f))
            .border(0.5.dp, palette.glassBorder, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = palette.textSecondary, fontSize = 11.sp)
        }
        if (granted) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(IosEmerald.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Diizinkan", tint = IosEmerald, modifier = Modifier.size(14.dp))
                Text("Allowed", color = IosEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accent)
                        .clickable { onRequest() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Izinkan", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onOpenSettings() }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = IosAmber, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("Denied • Panduan", color = IosCrimson, fontSize = 10.sp)
                }
            }
        }
    }
}
