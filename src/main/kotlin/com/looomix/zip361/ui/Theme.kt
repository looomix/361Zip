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
    background = Color(0xFFF2F8F4),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFF7FCF9),
    surfaceElevated = Color(0xFFFFFFFF),
    border = Color(0xFFD9EAE1),
    borderStrong = Color(0xFFBEDDCD),
    textPrimary = Color(0xFF112A1F),
    textSecondary = Color(0xFF4F6B5D),
    textMuted = Color(0xFF80998B),
    primary = Color(0xFF0FA36B),
    primaryDeep = Color(0xFF08744B),
    primarySoft = Color(0xFFE2F7ED),
    accent = Color(0xFFF2A51F),
    success = Color(0xFF16A673),
    warning = Color(0xFFF59E0B),
    danger = Color(0xFFE5484D),
    purple = Color(0xFF7C4DFF),
    teal = Color(0xFF0EA5A5),
    selection = Color(0xFFD5F3E4),
    selectionEnd = Color(0xFFEEFAF4),
    hover = Color(0xFFEDF9F2),
    sidebar = Color(0xFFFFFFFF),
    inputBg = Color(0xFFF1F9F4),
    headerStart = Color(0xFF064E3B),
    headerMid = Color(0xFF0A8A5C),
    headerEnd = Color(0xFF19B37A),
    scrim = Color(0x8C071B12)
)

val DarkColors = AppColors(
    background = Color(0xFF0A1A12),
    surface = Color(0xFF11261C),
    surfaceAlt = Color(0xFF162F23),
    surfaceElevated = Color(0xFF19352A),
    border = Color(0xFF234433),
    borderStrong = Color(0xFF2F5C45),
    textPrimary = Color(0xFFEAFBF2),
    textSecondary = Color(0xFFA6CBB9),
    textMuted = Color(0xFF719683),
    primary = Color(0xFF3DD598),
    primaryDeep = Color(0xFF149968),
    primarySoft = Color(0xFF153B2C),
    accent = Color(0xFFFBBF3C),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFFF6B6F),
    purple = Color(0xFF9B78FF),
    teal = Color(0xFF2DD4BF),
    selection = Color(0xFF1A4935),
    selectionEnd = Color(0xFF143526),
    hover = Color(0xFF163B2B),
    sidebar = Color(0xFF0E2017),
    inputBg = Color(0xFF0C2117),
    headerStart = Color(0xFF032B1F),
    headerMid = Color(0xFF07563D),
    headerEnd = Color(0xFF0D855C),
    scrim = Color(0xB3030F0A)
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
    FileKind.ARCHIVE -> Color(0xFF34D399) to Color(0xFF087A4E)
    FileKind.IMAGE -> Color(0xFF2DD4BF) to Color(0xFF0E9488)
    FileKind.VIDEO -> Color(0xFFFF7FA0) to Color(0xFFE94B6F)
    FileKind.AUDIO -> Color(0xFFB688FF) to Color(0xFF7C4DFF)
    FileKind.DOCUMENT -> Color(0xFF4CC9A0) to Color(0xFF16926C)
    FileKind.CODE -> Color(0xFF2CD4C8) to Color(0xFF0FA5A5)
    FileKind.EXECUTABLE -> Color(0xFF95A5BC) to Color(0xFF5B6B85)
    FileKind.GENERIC -> Color(0xFFA0AFC4) to Color(0xFF72829B)
}