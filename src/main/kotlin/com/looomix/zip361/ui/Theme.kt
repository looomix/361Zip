package com.looomix.zip361.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.looomix.zip361.core.FileKind

data class AppColors(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val surfaceElevated: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val primary: Color,
    val primaryDeep: Color,
    val primarySoft: Color,
    val accent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val purple: Color,
    val teal: Color,
    val selection: Color,
    val selectionEnd: Color,
    val hover: Color,
    val sidebar: Color,
    val inputBg: Color,
    val headerStart: Color,
    val headerMid: Color,
    val headerEnd: Color,
    val scrim: Color
)

val LightColors = AppColors(
    background = Color(0xFFF1F5FB),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFF7FAFF),
    surfaceElevated = Color(0xFFFFFFFF),
    border = Color(0xFFDEE8F5),
    borderStrong = Color(0xFFC7D8EE),
    textPrimary = Color(0xFF15213A),
    textSecondary = Color(0xFF5B6B85),
    textMuted = Color(0xFF8A99B0),
    primary = Color(0xFF1677FF),
    primaryDeep = Color(0xFF0B4FD8),
    primarySoft = Color(0xFFE8F2FF),
    accent = Color(0xFFFF7A1A),
    success = Color(0xFF16A673),
    warning = Color(0xFFF59E0B),
    danger = Color(0xFFE5484D),
    purple = Color(0xFF7C4DFF),
    teal = Color(0xFF0EA5A5),
    selection = Color(0xFFD9EAFF),
    selectionEnd = Color(0xFFF2F8FF),
    hover = Color(0xFFF1F7FF),
    sidebar = Color(0xFFFFFFFF),
    inputBg = Color(0xFFF3F7FD),
    headerStart = Color(0xFF082F7A),
    headerMid = Color(0xFF125CE0),
    headerEnd = Color(0xFF2F94FF),
    scrim = Color(0x8C0B1424)
)

val DarkColors = AppColors(
    background = Color(0xFF0D1524),
    surface = Color(0xFF151F33),
    surfaceAlt = Color(0xFF1A2740),
    surfaceElevated = Color(0xFF1C2A45),
    border = Color(0xFF263553),
    borderStrong = Color(0xFF33466C),
    textPrimary = Color(0xFFEAF1FF),
    textSecondary = Color(0xFFA9B8D0),
    textMuted = Color(0xFF7587A3),
    primary = Color(0xFF4C9BFF),
    primaryDeep = Color(0xFF2F7EF0),
    primarySoft = Color(0xFF1B3357),
    accent = Color(0xFFFF8A2B),
    success = Color(0xFF2BC48A),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFFF6B6F),
    purple = Color(0xFF9B78FF),
    teal = Color(0xFF22C7C7),
    selection = Color(0xFF1F3C68),
    selectionEnd = Color(0xFF182A47),
    hover = Color(0xFF1A2B48),
    sidebar = Color(0xFF121B2D),
    inputBg = Color(0xFF0F1829),
    headerStart = Color(0xFF061B47),
    headerMid = Color(0xFF0D3C99),
    headerEnd = Color(0xFF1B6AE0),
    scrim = Color(0xB3070C16)
)

val LocalAppColors = staticCompositionLocalOf { LightColors }

@Composable
fun AppTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = Color.White,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceAlt,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            error = colors.danger
        )
    } else {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = Color.White,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceAlt,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            error = colors.danger
        )
    }
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

fun kindGradient(kind: FileKind): Pair<Color, Color> = when (kind) {
    FileKind.FOLDER -> Color(0xFFFFC64D) to Color(0xFFFF981F)
    FileKind.ARCHIVE -> Color(0xFF3FA2FF) to Color(0xFF1466E8)
    FileKind.IMAGE -> Color(0xFF2FD6A3) to Color(0xFF0EA87A)
    FileKind.VIDEO -> Color(0xFFFF7FA0) to Color(0xFFE94B6F)
    FileKind.AUDIO -> Color(0xFFB688FF) to Color(0xFF7C4DFF)
    FileKind.DOCUMENT -> Color(0xFF4CB9FF) to Color(0xFF1D8FE8)
    FileKind.CODE -> Color(0xFF2CD4C8) to Color(0xFF0FA5A5)
    FileKind.EXECUTABLE -> Color(0xFF95A5BC) to Color(0xFF5B6B85)
    FileKind.DISK -> Color(0xFF7F90FF) to Color(0xFF4B5FE8)
    FileKind.GENERIC -> Color(0xFFA0AFC4) to Color(0xFF72829B)
}