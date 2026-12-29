package com.jarvis.assistant.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

@Immutable
data class JarvisPalette(
    val background: Color,
    val primary: Color,
    val secondary: Color,
    val divider: Color,
    val accent: Color,
    val glow: Color,
    val gridLine: Color,
    val surface: Color,
    val isDark: Boolean
)

val DarkJarvisPalette = JarvisPalette(
    background = Color(0xFF000000),
    primary = Color(0xFFFFFFFF),
    secondary = Color(0xFF808080),
    divider = Color(0xFF262626),
    accent = Color(0xFFFFFFFF),
    glow = Color(0xFF55FFFF),
    gridLine = Color(0xFF141414),
    surface = Color(0xFF0A0A0A),
    isDark = true
)

val LightJarvisPalette = JarvisPalette(
    background = Color(0xFFFFFFFF),
    primary = Color(0xFF000000),
    secondary = Color(0xFF808080),
    divider = Color(0xFFD9D9D9),
    accent = Color(0xFF000000),
    glow = Color(0xFF00A8B5),
    gridLine = Color(0xFFF0F0F0),
    surface = Color(0xFFF7F7F7),
    isDark = false
)

val HudCyanPalette = JarvisPalette(
    background = Color(0xFF03080D),
    primary = Color(0xFFDCF9FF),
    secondary = Color(0xFF6C9BA8),
    divider = Color(0xFF15313C),
    accent = Color(0xFF7DF9FF),
    glow = Color(0xFF7DF9FF),
    gridLine = Color(0xFF0D212B),
    surface = Color(0xFF07131B),
    isDark = true
)

val LocalJarvisPalette = staticCompositionLocalOf { DarkJarvisPalette }

object JarvisTypography {
    val bodyLight = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 16.sp,
        lineHeight = 22.sp
    )

    val titleLight = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 20.sp,
        lineHeight = 26.sp
    )

    val statusMono = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        letterSpacing = 2.4.sp
    )

    val hudMono = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        letterSpacing = 2.0.sp
    )
}

@Composable
fun JarvisTheme(
    themeMode: String,
    content: @Composable () -> Unit
) {
    val palette = when (themeMode) {
        "white" -> LightJarvisPalette
        "hud" -> HudCyanPalette
        else -> DarkJarvisPalette
    }
    val isDark = palette.isDark
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            val bgArgb = palette.background.toArgb()
            window.statusBarColor = bgArgb
            window.navigationBarColor = bgArgb
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    val materialColors = if (isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.background,
            background = palette.background,
            onBackground = palette.primary,
            surface = palette.surface,
            onSurface = palette.primary,
            secondary = palette.secondary,
            outline = palette.divider
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.background,
            background = palette.background,
            onBackground = palette.primary,
            surface = palette.surface,
            onSurface = palette.primary,
            secondary = palette.secondary,
            outline = palette.divider
        )
    }

    CompositionLocalProvider(LocalJarvisPalette provides palette) {
        MaterialTheme(
            colorScheme = materialColors,
            content = content
        )
    }
}
