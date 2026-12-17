package com.example.iiuiexamattendance.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// IIUI Institutional Palette — High-Contrast, Daytime Exam Hall Readability
val IiuiEmeraldDark = Color(0xFF073823)
val IiuiEmerald = Color(0xFF0B4F32)
val IiuiEmeraldSoft = Color(0xFFE7F2EC)
val IiuiGold = Color(0xFFB88A1E)
val IiuiGoldSoft = Color(0xFFFBF5E6)

val SurfaceCanvas = Color(0xFFF4F6F5)
val SurfaceCard = Color(0xFFFFFFFF)
val BorderHairline = Color(0xFFD5DFDA)
val TextInkPrimary = Color(0xFF111C17)
val TextInkSecondary = Color(0xFF4B5B53)

val StatusVerifiedBg = Color(0xFFE6F4EA)
val StatusVerifiedText = Color(0xFF136535)
val StatusAlertBg = Color(0xFFFDECEA)
val StatusAlertText = Color(0xFFB31412)
val StatusPendingBg = Color(0xFFFEF3E2)
val StatusPendingText = Color(0xFFA65A00)

private val InstitutionalColorScheme = lightColorScheme(
    primary = IiuiEmerald,
    onPrimary = Color.White,
    primaryContainer = IiuiEmeraldSoft,
    onPrimaryContainer = IiuiEmeraldDark,
    secondary = IiuiGold,
    onSecondary = Color.White,
    secondaryContainer = IiuiGoldSoft,
    onSecondaryContainer = Color(0xFF5C4308),
    background = SurfaceCanvas,
    onBackground = TextInkPrimary,
    surface = SurfaceCanvas,
    onSurface = TextInkPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextInkSecondary,
    outline = BorderHairline,
    error = StatusAlertText,
    onError = Color.White,
    errorContainer = StatusAlertBg,
    onErrorContainer = StatusAlertText
)

private val InstitutionalTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        letterSpacing = 0.6.sp
    )
)

@Composable
fun IIUIExamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = InstitutionalColorScheme,
        typography = InstitutionalTypography,
        content = content
    )
}