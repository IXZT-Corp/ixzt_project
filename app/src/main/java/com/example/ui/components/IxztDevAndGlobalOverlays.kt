package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.rememberCachedBase64Bitmap
import com.example.model.AppConfig
import com.example.model.GlobalAnnouncement
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette
import com.example.ui.theme.OledBlack

@Composable
fun IxztSplashOverlay(visible: Boolean) {
    var playAnim by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) playAnim = true
    }

    val logoScale by animateFloatAsState(
        targetValue = if (playAnim) 1f else 0.84f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "splash_logo_scale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (playAnim) 1f else 0f,
        animationSpec = tween(260),
        label = "splash_alpha"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(260))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OledBlack),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(280.dp)
                    .alpha(contentAlpha * 0.65f)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                IosVioletNeon.copy(alpha = 0.24f),
                                IosCyan.copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .scale(logoScale)
                    .alpha(contentAlpha)
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.36f),
                                    IosVioletNeon.copy(alpha = 0.45f),
                                    IosCyan.copy(alpha = 0.28f)
                                )
                            ),
                            shape = RoundedCornerShape(26.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ixzt_app_icon),
                        contentDescription = "iXZT Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "iXZT",
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "Minimalist • Encrypted • Fast",
                        color = Color(0xFF9CA3AF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }
    }
}

@Composable
fun GlobalAnnouncementModal(
    announcement: GlobalAnnouncement,
    onOpenDeepLink: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalIxztPalette.current
    val bannerBmp = rememberCachedBase64Bitmap(announcement.imageBase64)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .padding(22.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .iosGlassSurface(26)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                androidx.compose.foundation.layout.Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(IosVioletNeon, IosCyan))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "iXZT Official",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            IxztVerifiedAndRoleBadges(
                                verified = true,
                                badgeType = "BLUE",
                                isDevVisible = true,
                                showOwnerLabel = false,
                                compact = true
                            )
                        }
                        Text(
                            text = "Pengumuman Global Real-Time",
                            color = palette.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                if (bannerBmp != null) {
                    Image(
                        bitmap = bannerBmp,
                        contentDescription = announcement.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                Text(
                    text = announcement.title.ifBlank { "Informasi Resmi iXZT" },
                    color = palette.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = announcement.body,
                    color = palette.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (announcement.actionDeepLink.isNotBlank()) {
                        Button(
                            onClick = {
                                onOpenDeepLink(announcement.actionDeepLink)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = announcement.actionLabel.ifBlank { "Buka Tautan" },
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Mengerti", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun RemoteAppUpdateDialog(
    appConfig: AppConfig,
    onDismiss: () -> Unit
) {
    val palette = LocalIxztPalette.current
    AlertDialog(
        onDismissRequest = { if (!appConfig.forceUpdateEnabled) onDismiss() },
        containerColor = palette.surface1,
        icon = {
            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = palette.accent, modifier = Modifier.size(34.dp))
        },
        title = {
            Text(
                text = appConfig.updateTitle.ifBlank { "Pembaruan iXZT v${appConfig.minAppVersionCode}" },
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = appConfig.updateNotes.ifBlank { "Versi terbaru iXZT telah dirilis oleh Developer dengan peningkatan performa & fitur baru." },
                    color = palette.textSecondary,
                    fontSize = 13.sp
                )
                if (appConfig.forceUpdateEnabled) {
                    Text(
                        text = "Pembaruan wajib diaktifkan oleh Developer iXZT.",
                        color = IosAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            if (!appConfig.forceUpdateEnabled) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text("Mengerti")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Tutup Notifikasi", color = IosAmber)
                }
            }
        }
    )
}

@Composable
fun AccountRestrictedFullScreen(
    mode: String, // "BANNED", "SUSPENDED", "MAINTENANCE", "REGISTRATION_LOCKED"
    title: String,
    subtitle: String,
    reason: String = "",
    showSignOut: Boolean = true,
    onSignOut: () -> Unit = {}
) {
    val palette = LocalIxztPalette.current
    val icon = when (mode) {
        "BANNED" -> Icons.Rounded.Block
        "SUSPENDED" -> Icons.Rounded.Schedule
        "REGISTRATION_LOCKED" -> Icons.Rounded.Lock
        else -> Icons.Rounded.Build
    }
    val tint = when (mode) {
        "BANNED" -> IosCrimson
        "SUSPENDED", "REGISTRATION_LOCKED" -> IosAmber
        else -> IosCyan
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .iosGlassSurface(26)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(34.dp))
            }
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                color = palette.textSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            if (reason.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface2)
                        .padding(12.dp)
                ) {
                    Text(
                        text = reason,
                        color = tint,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (showSignOut) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = IosCrimson.copy(alpha = 0.2f), contentColor = IosCrimson),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Keluar Akun Google", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun DeveloperWarningModal(
    message: String,
    onDismiss: () -> Unit
) {
    val palette = LocalIxztPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface1,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = "Peringatan Resmi iXZT",
                tint = IosAmber,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "Peringatan Resmi iXZT",
                color = IosAmber,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = message,
                color = palette.textPrimary,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = IosAmber),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Saya Mengerti", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    )
}
