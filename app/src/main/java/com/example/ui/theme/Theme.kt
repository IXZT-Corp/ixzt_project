package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.AccentTheme

data class IxztPalette(
    val isDark: Boolean,
    val accent: Color,
    val accentSecondary: Color,
    val background: Color,
    val surface1: Color,
    val surface2: Color,
    val surface3: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val incomingBubble: Color,
    val incomingBubbleText: Color
)

val LocalIxztPalette = staticCompositionLocalOf {
    IxztPalette(
        isDark = true,
        accent = IosBlue,
        accentSecondary = IosVioletNeon,
        background = OledBlack,
        surface1 = IosDarkSurface1,
        surface2 = IosDarkSurface2,
        surface3 = IosDarkSurface3,
        glassSurface = IosDarkGlass,
        glassBorder = Color(0x1FFFFFFF),
        textPrimary = IosTextPrimaryDark,
        textSecondary = IosTextSecondaryDark,
        incomingBubble = IosDarkSurface2,
        incomingBubbleText = Color.White
    )
}

@Composable
fun IxztTheme(
    darkTheme: Boolean = true,
    accentTheme: AccentTheme = AccentTheme.IOS_BLUE,
    languageCode: String = "id",
    content: @Composable () -> Unit
) {
    val (accent, accentSecondary) = when (accentTheme) {
        AccentTheme.IOS_BLUE -> IosBlue to IosCyan
        AccentTheme.VIOLET_NEON -> IosVioletNeon to IosPink
        AccentTheme.EMERALD -> IosEmerald to IosCyan
        AccentTheme.CRIMSON -> IosCrimson to IosAmber
        AccentTheme.MONOCHROME -> (if (darkTheme) Color(0xFFE5E5EA) else Color(0xFF1C1C1E)) to Color(0xFF8E8E93)
    }

    val palette = if (darkTheme) {
        IxztPalette(
            isDark = true,
            accent = accent,
            accentSecondary = accentSecondary,
            background = OledBlack,
            surface1 = IosDarkSurface1,
            surface2 = IosDarkSurface2,
            surface3 = IosDarkSurface3,
            glassSurface = IosDarkGlass,
            glassBorder = Color(0x1FFFFFFF),
            textPrimary = IosTextPrimaryDark,
            textSecondary = IosTextSecondaryDark,
            incomingBubble = IosDarkSurface2,
            incomingBubbleText = Color.White
        )
    } else {
        IxztPalette(
            isDark = false,
            accent = accent,
            accentSecondary = accentSecondary,
            background = IosLightBg,
            surface1 = IosLightSurface1,
            surface2 = IosLightSurface2,
            surface3 = Color(0xFFD1D1D6),
            glassSurface = IosLightGlass,
            glassBorder = Color(0x1A000000),
            textPrimary = IosTextPrimaryLight,
            textSecondary = IosTextSecondaryLight,
            incomingBubble = IosLightSurface2,
            incomingBubbleText = Color.Black
        )
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accent,
            secondary = accentSecondary,
            tertiary = IosVioletNeon,
            background = OledBlack,
            surface = IosDarkSurface1,
            surfaceVariant = IosDarkSurface2,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = IosTextPrimaryDark,
            onSurface = IosTextPrimaryDark,
            onSurfaceVariant = IosTextSecondaryDark,
            error = IosCrimson
        )
    } else {
        lightColorScheme(
            primary = accent,
            secondary = accentSecondary,
            tertiary = IosVioletDeep,
            background = IosLightBg,
            surface = IosLightSurface1,
            surfaceVariant = IosLightSurface2,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = IosTextPrimaryLight,
            onSurface = IosTextPrimaryLight,
            onSurfaceVariant = IosTextSecondaryLight,
            error = IosCrimson
        )
    }

    val langPack = IxztLocalization.forCode(languageCode)
    CompositionLocalProvider(
        LocalIxztPalette provides palette,
        LocalIxztStrings provides langPack
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IxztTypography,
            content = content
        )
    }
}
