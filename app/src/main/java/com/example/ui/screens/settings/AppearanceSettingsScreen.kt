package com.example.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccentTheme
import com.example.model.AppConfig
import com.example.model.BubbleStyle
import com.example.model.IxztExtendedSettings
import com.example.model.UserPrivate
import com.example.ui.components.icons.AppIconSelectorSection
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosCrimson
import com.example.ui.theme.IosEmerald
import com.example.ui.theme.IosVioletNeon
import com.example.ui.theme.LocalIxztPalette

@Composable
fun AppearanceSettingsScreen(
    userPrivate: UserPrivate?,
    ext: IxztExtendedSettings,
    appConfig: AppConfig = AppConfig(),
    onBack: () -> Unit,
    onUpdateSettings: (Map<String, Any>) -> Unit,
    onUpdateExtended: ((IxztExtendedSettings) -> IxztExtendedSettings) -> Unit,
    onToast: (String) -> Unit = {}
) {
    BackHandler { onBack() }
    val palette = LocalIxztPalette.current
    val currentAccent = AccentTheme.fromRaw(userPrivate?.accentTheme)
    val currentStyle = BubbleStyle.fromRaw(userPrivate?.bubbleStyle)
    val currentRadius = (userPrivate?.bubbleCornerRadius ?: 18L).toInt()
    val darkMode = userPrivate?.darkModeEnabled ?: true

    Column(modifier = Modifier.fillMaxSize().background(palette.background)) {
        SettingsSubScreenTopBar("Studio Tampilan iOS 17", "Wallpaper Studio, App Icon & Accent", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Bubble Preview
            item {
                IosGroupedSection(header = "Chat Theme Studio (Live Preview)") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(currentRadius.dp))
                                .background(palette.incomingBubble)
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text("Halo! Bagaimana tampilan iXZT baruku?", color = palette.incomingBubbleText, fontSize = 14.sp)
                        }
                        val myBrush = when (currentStyle) {
                            BubbleStyle.GRADIENT -> Brush.linearGradient(listOf(palette.accent, palette.accentSecondary))
                            BubbleStyle.GLASS -> Brush.verticalGradient(listOf(palette.accent.copy(alpha = 0.75f), palette.accent.copy(alpha = 0.52f)))
                            BubbleStyle.SOLID -> Brush.linearGradient(listOf(palette.accent, palette.accent))
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.End)
                                .clip(RoundedCornerShape(currentRadius.dp))
                                .background(myBrush)
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            val textColor = if (currentAccent == AccentTheme.MONOCHROME && darkMode) Color.Black else Color.White
                            Text("Halus & responsif ala iOS 17! ✨", color = textColor, fontSize = 14.sp)
                        }

                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BubbleStyle.entries.forEach { style ->
                                val active = currentStyle == style
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) palette.accent else palette.surface2)
                                        .clickable { onUpdateSettings(mapOf("bubbleStyle" to style.name)) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val txtColor = if (active && currentAccent == AccentTheme.MONOCHROME && darkMode) Color.Black else if (active) Color.White else palette.textPrimary
                                    Text(style.label, color = txtColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Text("Kelengkungan Sudut Bubble: ${currentRadius}dp", color = palette.textPrimary, fontSize = 13.sp)
                        Slider(
                            value = currentRadius.toFloat(),
                            onValueChange = { onUpdateSettings(mapOf("bubbleCornerRadius" to it.toLong().coerceIn(8L, 28L))) },
                            valueRange = 8f..28f,
                            colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                        )
                    }
                }
            }

            // Accent Color Theme (5 options including Monochrome)
            item {
                val vipThemesFree = appConfig.vipAllThemesFree || userPrivate?.vipGranted == true || userPrivate?.developer == true
                IosGroupedSection(
                    header = "Accent Color Theme",
                    footer = if (vipThemesFree) "Event VIP Aktif • Semua tema & wallpaper studio terbuka gratis." else null
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf(
                            AccentTheme.IOS_BLUE to IosBlue,
                            AccentTheme.VIOLET_NEON to IosVioletNeon,
                            AccentTheme.EMERALD to IosEmerald,
                            AccentTheme.CRIMSON to IosCrimson,
                            AccentTheme.MONOCHROME to Color(0xFFD1D1D6)
                        ).forEach { (theme, color) ->
                            val selected = currentAccent == theme
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onUpdateSettings(mapOf("accentTheme" to theme.name)) }
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(if (selected) 2.5.dp else 0.dp, Color.White, CircleShape)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(theme.label, color = if (selected) palette.accent else palette.textSecondary, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            // 7 Custom iOS 17 Squircle App Icons + Home Screen Preview
            item {
                val vipIconsUnlocked = appConfig.vipAllIconsFree || userPrivate?.vipGranted == true || userPrivate?.developer == true
                IosGroupedSection(header = "Ikon Aplikasi Kustom (7 Desain iOS 17)") {
                    AppIconSelectorSection(
                        selectedIconId = ext.customAppIcon,
                        vipIconsUnlocked = vipIconsUnlocked,
                        onSelectIcon = { newIcon ->
                            onUpdateExtended { it.copy(customAppIcon = newIcon) }
                            onToast("Ikon iXZT diubah ke $newIcon")
                        }
                    )
                }
            }

            // Full Chat Wallpaper & Theme Studio (Gallery + Blur/Dim + Colors + Vector Doodles)
            item {
                IosGroupedSection(header = "Chat Wallpaper Studio (Galeri, Warna & Doodle)") {
                    IosToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        iconBg = IosVioletNeon,
                        title = "Wallpaper Animasi Aurora",
                        subtitle = "Efek gradien halus di belakang gelembung pesan",
                        checked = ext.animatedWallpaper,
                        onCheckedChange = { v -> onUpdateExtended { it.copy(animatedWallpaper = v) } }
                    )
                    IosHairlineDivider()
                    ChatWallpaperStudioSection(
                        userPrivate = userPrivate,
                        ext = ext,
                        onUpdateSettings = onUpdateSettings,
                        onUpdateExtended = onUpdateExtended,
                        onToast = onToast
                    )
                }
            }
        }
    }
}
