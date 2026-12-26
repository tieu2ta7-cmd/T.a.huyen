package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object HskColors {
    val AppBg = Color(0xFFF1F5F9)
    val PanelBg = Color(0xFFF8FAFC)
    val CardBg = Color(0xFFFFFFFF)
    val Primary = Color(0xFF1F4E78)
    val PrimaryDark = Color(0xFF163A5A)
    val AccentTeal = Color(0xFF0F766E)
    val AccentTealBg = Color(0xFFF0FDFA)
    val AccentTealBadgeBg = Color(0xFFCCFBF1)

    val Warn = Color(0xFFB45309)
    val WarnBg = Color(0xFFFEF3C7)

    val EditBlue = Color(0xFF1D4ED8)
    val EditBorder = Color(0xFF2563EB)
    val EditBg = Color(0xFFEFF6FF)

    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF334155)
    val TextSubtle = Color(0xFF475569)
    val TextMuted = Color(0xFF64748B)
    val ChineseBlue = Color(0xFF1E3A8A)

    val Border = Color(0xFFE2E8F0)
    val BorderStrong = Color(0xFFCBD5E1)

    val CorrectBg = Color(0xFFE2EFDA)
    val CorrectText = Color(0xFF274E13)
    val CorrectBorder = Color(0xFFB6D7A8)
    val MasteredGreen = Color(0xFF15803D)

    val WrongBg = Color(0xFFFCE4D6)
    val WrongText = Color(0xFFC00000)
    val WrongBorder = Color(0xFFF4B183)

    val BadgeRed = Color(0xFFDC2626)
    val BadgeZero = Color(0xFF94A3B8)
    val LockedBg = Color(0xFFFEF2F2)
    val LockedText = Color(0xFF991B1B)
    val LockedBorder = Color(0xFFFCA5A5)
    val MiniCountBg = Color(0xFFFEE2E2)
    val MiniCountText = Color(0xFFB91C1C)
    val ModalScrim = Color(0x7A0F172A)
}

private val HskLightColorScheme = lightColorScheme(
    primary = HskColors.Primary,
    onPrimary = Color.White,
    secondary = HskColors.AccentTeal,
    onSecondary = Color.White,
    background = HskColors.AppBg,
    onBackground = HskColors.TextPrimary,
    surface = HskColors.CardBg,
    onSurface = HskColors.TextPrimary,
    surfaceVariant = HskColors.PanelBg,
    onSurfaceVariant = HskColors.TextMuted,
    outline = HskColors.BorderStrong
)

private val HskTypography = Typography(
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = HskColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = HskColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = HskColors.TextSecondary
    )
)

@Composable
fun HskDanhMayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HskLightColorScheme,
        typography = HskTypography,
        content = content
    )
}
