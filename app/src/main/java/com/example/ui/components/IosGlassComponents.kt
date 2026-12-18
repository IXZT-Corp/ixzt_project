package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.core.rememberCachedBase64Bitmap
import com.example.data.onGoogleSignInClicked
import com.example.model.VerifiedBadgeType
import com.example.ui.theme.IosAmber
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosCyan
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette
import com.example.ui.theme.LocalIxztStrings
import kotlin.math.abs

@Composable
fun IxztVerifiedAndRoleBadges(
    verified: Boolean,
    badgeType: String = "BLUE",
    isDevVisible: Boolean = false,
    showOwnerLabel: Boolean = false,
    compact: Boolean = false,
    vipGranted: Boolean = false,
    customFlair: String = ""
) {
    val resolvedType = VerifiedBadgeType.fromRaw(badgeType)
    val showVerifiedIcon = verified && resolvedType != VerifiedBadgeType.NONE
    val cleanFlair = customFlair.trim()
    if (!showVerifiedIcon && !isDevVisible && !vipGranted && cleanFlair.isEmpty()) return

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp)
    ) {
        if (showVerifiedIcon) {
            val (badgeIcon, badgeTint, badgeDesc) = when (resolvedType) {
                VerifiedBadgeType.GOLD -> Triple(Icons.Rounded.Verified, IosAmber, "Terverifikasi Emas")
                VerifiedBadgeType.CREATOR -> Triple(Icons.Rounded.AutoAwesome, IosVioletNeon, "Creator Terverifikasi")
                else -> Triple(Icons.Rounded.CheckCircle, Color(0xFF0A84FF), "Terverifikasi Biru")
            }
            Icon(
                imageVector = badgeIcon,
                contentDescription = badgeDesc,
                tint = badgeTint,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
        }
        if (vipGranted && !isDevVisible && resolvedType != VerifiedBadgeType.GOLD) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(IosAmber.copy(alpha = 0.20f))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = IosAmber, modifier = Modifier.size(10.dp))
                Text("VIP", color = IosAmber, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        if (cleanFlair.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(IosCyan.copy(alpha = 0.18f))
                    .border(0.5.dp, IosCyan.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .padding(horizontal = if (compact) 5.dp else 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = cleanFlair,
                    color = IosCyan,
                    fontSize = if (compact) 8.sp else 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        if (isDevVisible) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.horizontalGradient(listOf(IosVioletNeon, IosCyan)))
                    .padding(horizontal = if (compact) 5.dp else 7.dp, vertical = if (compact) 1.dp else 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(Icons.Rounded.Code, contentDescription = null, tint = Color.White, modifier = Modifier.size(if (compact) 9.dp else 11.dp))
                Text(
                    text = if (showOwnerLabel) "DEV • OWNER" else "DEV",
                    color = Color.White,
                    fontSize = if (compact) 8.sp else 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun GlobalTickerBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    val clean = text.trim()
    if (clean.isEmpty()) return
    val palette = LocalIxztPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        palette.accent.copy(alpha = 0.22f),
                        IosVioletNeon.copy(alpha = 0.18f)
                    )
                )
            )
            .border(0.6.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = "Info Ticker iXZT",
            tint = IosCyan,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = clean,
            color = palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2
        )
    }
}

enum class IxztTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CHATS(Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    CALLS(Icons.Rounded.Call, Icons.Outlined.Call),
    UPDATES(Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    SETTINGS(Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun Modifier.iosGlassSurface(cornerRadiusDp: Int = 20): Modifier {
    val palette = LocalIxztPalette.current
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    val topRim = if (palette.isDark) Color.White.copy(alpha = 0.19f) else Color.White.copy(alpha = 0.72f)
    val bottomRim = if (palette.isDark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.08f)
    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(
                    palette.glassSurface.copy(alpha = 0.94f),
                    palette.surface1.copy(alpha = 0.90f)
                )
            )
        )
        .border(
            width = 0.7.dp,
            brush = Brush.verticalGradient(listOf(topRim, bottomRim)),
            shape = shape
        )
}

@Composable
fun Modifier.iosCircularGlass(sizeDp: Dp = 42.dp): Modifier {
    val palette = LocalIxztPalette.current
    val topRim = if (palette.isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.8f)
    val bottomRim = if (palette.isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.10f)
    return this
        .size(sizeDp)
        .clip(CircleShape)
        .background(
            Brush.verticalGradient(
                listOf(
                    palette.surface2.copy(alpha = 0.85f),
                    palette.surface1.copy(alpha = 0.92f)
                )
            )
        )
        .border(
            width = 0.7.dp,
            brush = Brush.verticalGradient(listOf(topRim, bottomRim)),
            shape = CircleShape
        )
}

fun Modifier.iosPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "ios_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun IosBottomTabBar(
    selectedTab: IxztTab,
    onSelectTab: (IxztTab) -> Unit,
    unreadChatsCount: Int,
    missedCallsCount: Int,
    unreadUpdatesCount: Int,
    ghostMode: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalIxztPalette.current
    val strings = LocalIxztStrings.current
    val pillShape = RoundedCornerShape(32.dp)
    val topRim = if (palette.isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.85f)
    val bottomRim = if (palette.isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.10f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(pillShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.surface2.copy(alpha = 0.76f),
                            palette.surface1.copy(alpha = 0.92f)
                        )
                    )
                )
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(listOf(topRim, bottomRim)),
                    shape = pillShape
                )
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IxztTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val label = when (tab) {
                    IxztTab.CHATS -> strings.tabChats
                    IxztTab.CALLS -> strings.tabCalls
                    IxztTab.UPDATES -> strings.tabUpdates
                    IxztTab.SETTINGS -> strings.tabSettings
                }
                val tint by animateColorAsState(
                    targetValue = if (selected) palette.accent else palette.textSecondary,
                    label = "tab_tint"
                )
                val badgeCount = when (tab) {
                    IxztTab.CHATS -> unreadChatsCount
                    IxztTab.CALLS -> missedCallsCount
                    IxztTab.UPDATES -> unreadUpdatesCount
                    IxztTab.SETTINGS -> 0
                }
                val interactionSource = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_${tab.name.lowercase()}")
                        .minimumInteractiveComponentSize()
                        .semantics { this.selected = selected }
                        .iosPressScale(interactionSource, pressedScale = 0.94f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            if (selected) palette.accent.copy(alpha = 0.14f)
                            else Color.Transparent
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) { onSelectTab(tab) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                        if (badgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 7.dp, y = (-4).dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (tab == IxztTab.CALLS) IosCrimson else palette.accent)
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (badgeCount > 99) "99+" else "$badgeCount",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else if (tab == IxztTab.SETTINGS && ghostMode) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-2).dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        color = tint,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun IosNavigationRail(
    selectedTab: IxztTab,
    onSelectTab: (IxztTab) -> Unit,
    unreadChatsCount: Int,
    missedCallsCount: Int,
    unreadUpdatesCount: Int,
    ghostMode: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalIxztPalette.current
    val strings = LocalIxztStrings.current
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(82.dp)
            .background(palette.glassSurface.copy(alpha = 0.94f))
            .border(0.6.dp, palette.glassBorder)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 16.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IxztTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            val label = when (tab) {
                IxztTab.CHATS -> strings.tabChats
                IxztTab.CALLS -> strings.tabCalls
                IxztTab.UPDATES -> strings.tabUpdates
                IxztTab.SETTINGS -> strings.tabSettings
            }
            val tint by animateColorAsState(
                targetValue = if (isSelected) palette.accent else palette.textSecondary,
                label = "rail_tint"
            )
            val badgeCount = when (tab) {
                IxztTab.CHATS -> unreadChatsCount
                IxztTab.CALLS -> missedCallsCount
                IxztTab.UPDATES -> unreadUpdatesCount
                IxztTab.SETTINGS -> 0
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rail_${tab.name.lowercase()}")
                    .minimumInteractiveComponentSize()
                    .semantics { selected = isSelected }
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isSelected) palette.accent.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box {
                    Icon(
                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    if (badgeCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 7.dp, y = (-4).dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (tab == IxztTab.CALLS) IosCrimson else palette.accent)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (badgeCount > 99) "99+" else "$badgeCount",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (tab == IxztTab.SETTINGS && ghostMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-2).dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = label,
                    color = tint,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalIxztPalette.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) IosEmerald else palette.surface3,
        label = "switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "switch_thumb"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(width = 50.dp, height = 30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(trackColor)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun IxztAvatarView(
    avatarPhotoBase64: String,
    avatarEmoji: String,
    sizeDp: Dp = 54.dp,
    fontSizeSp: TextUnit = 24.sp,
    modifier: Modifier = Modifier
) {
    val palette = LocalIxztPalette.current
    val bmp = rememberCachedBase64Bitmap(avatarPhotoBase64)
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(palette.surface2),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "Foto Profil",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Text(avatarEmoji.ifBlank { "⚡" }, fontSize = fontSizeSp)
        }
    }
}

@Composable
fun XztQrCodeCard(
    xztId: String,
    username: String,
    displayName: String = "",
    avatarEmoji: String = "⚡",
    avatarPhotoBase64: String = "",
    bannerPhotoBase64: String = "",
    modifier: Modifier = Modifier
) {
    val palette = LocalIxztPalette.current
    val context = LocalContext.current
    val seedText = "$xztId:$username"
    val profileUrl = "https://ixzt.app/u/@$username"
    val bannerBmp = rememberCachedBase64Bitmap(bannerPhotoBase64)

    Column(
        modifier = modifier
            .iosGlassSurface(22)
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(102.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                palette.accent.copy(alpha = 0.72f),
                                palette.accentSecondary.copy(alpha = 0.72f)
                            )
                        )
                    )
            ) {
                if (bannerBmp != null) {
                    Image(
                        bitmap = bannerBmp,
                        contentDescription = "Banner Profil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(palette.surface1)
                    .padding(3.dp)
            ) {
                IxztAvatarView(
                    avatarPhotoBase64 = avatarPhotoBase64,
                    avatarEmoji = avatarEmoji,
                    sizeDp = 60.dp,
                    fontSizeSp = 28.sp
                )
            }
        }

        if (displayName.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = displayName,
                color = palette.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = "@$username • $xztId",
            color = palette.accent,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .size(156.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .padding(14.dp)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val grid = 15
                val cell = size.width / grid
                val hash = abs(seedText.hashCode())
                for (r in 0 until grid) {
                    for (c in 0 until grid) {
                        val isCornerFinder = (r < 4 && c < 4) || (r < 4 && c >= grid - 4) || (r >= grid - 4 && c < 4)
                        val finderBorder = isCornerFinder && (r == 0 || r == 3 || c == 0 || c == 3 || r == grid - 1 || r == grid - 4 || c == grid - 1 || c == grid - 4)
                        val finderCenter = (r in 1..2 && c in 1..2) || (r in 1..2 && c in (grid - 3)..(grid - 2)) || (r in (grid - 3)..(grid - 2) && c in 1..2)
                        val bit = ((hash xor (r * 31 + c * 17) xor (seedText.getOrNull((r + c) % seedText.length)?.code ?: 7)) and 1) == 0
                        if (finderBorder || finderCenter || (!isCornerFinder && bit)) {
                            drawRect(
                                color = Color(0xFF0A0A0E),
                                topLeft = Offset(c * cell, r * cell),
                                size = Size(cell * 0.88f, cell * 0.88f)
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "ixzt.app/u/@$username",
            color = palette.textSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface2)
                    .clickable {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("iXZT Profile", profileUrl))
                        Toast.makeText(context, "Link profil disalin: $profileUrl", Toast.LENGTH_SHORT).show()
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                Text("Salin Link", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accent)
                    .clickable {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Tambahkan ${displayName.ifBlank { "@$username" }} sebagai kontak di iXZT:\n$profileUrl"
                            )
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Bagikan Profil iXZT"))
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                Text("Bagikan Profil", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun GoogleSignInButton(
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Continue",
    onValidateBeforeSignIn: (() -> Boolean)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    Button(
        onClick = {
            if (onValidateBeforeSignIn != null && !onValidateBeforeSignIn()) return@Button
            isLoading = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    onAuthError(msg)
                },
                scope = scope,
                onAuthCancelled = { isLoading = false }
            )
        },
        enabled = !isLoading,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = Color.Black,
            disabledContainerColor = Color.White.copy(alpha = 0.7f),
            disabledContentColor = Color.Black.copy(alpha = 0.6f)
        ),
        modifier = modifier
            .testTag("google_sign_in_button")
            .height(54.dp)
            .fillMaxWidth()
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.Black,
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
