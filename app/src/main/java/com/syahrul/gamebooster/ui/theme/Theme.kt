package com.syahrul.gamebooster.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object GbColors {
    val Background = Color(0xFF080C14)
    val Surface = Color(0xFF101726)
    val SurfaceElevated = Color(0xFF162033)
    val Border = Color(0xFF1F2B40)
    val Amber = Color(0xFFFFC400)
    val AmberDark = Color(0xFF141100)
    val Cyan = Color(0xFF00D4FF)
    val Green = Color(0xFF22C55E)
    val Orange = Color(0xFFF97316)
    val Red = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val GameBoosterColorScheme = darkColorScheme(
    primary = GbColors.Amber,
    onPrimary = GbColors.AmberDark,
    primaryContainer = Color(0xFF332700),
    onPrimaryContainer = Color(0xFFFFE580),
    secondary = GbColors.Cyan,
    onSecondary = Color(0xFF002029),
    secondaryContainer = Color(0xFF003344),
    onSecondaryContainer = Color(0xFFB3F2FF),
    tertiary = GbColors.Green,
    background = GbColors.Background,
    onBackground = GbColors.TextPrimary,
    surface = GbColors.Surface,
    onSurface = GbColors.TextPrimary,
    surfaceVariant = GbColors.SurfaceElevated,
    onSurfaceVariant = GbColors.TextSecondary,
    outline = GbColors.Border,
    error = GbColors.Red,
    onError = Color.White
)

private val GameBoosterTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
        color = GbColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = GbColors.TextPrimary
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = GbColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = GbColors.TextSecondary
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = GbColors.TextMuted
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.3.sp
    )
)

@Composable
fun GameBoosterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GameBoosterColorScheme,
        typography = GameBoosterTypography,
        content = content
    )
}
