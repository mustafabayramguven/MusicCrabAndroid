package com.musiccrab.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object CrabColors {
    val BgBase = Color(0xFF0D0D11)
    val BgSidebar = Color(0xFF111116)
    val BgCard = Color(0xFF17171E)
    val BgElevated = Color(0xFF1E1E27)
    val BgSelected = Color(0xFF24242E)
    val BorderSubtle = Color(0xFF2A2A36)
    val BorderBright = Color(0xFF3E3E50)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextMuted = Color(0xFF8E8E96)
    val TextDim = Color(0xFF5C5C66)
    val DefaultAccent = Color(0xFFFA2D48)
    val HeartPink = Color(0xFFFF375F)
    val BadgeAuto = Color(0xFF64D2FF)
    val BadgeRadio = Color(0xFFBF5AF2)
}

fun ambientBackdrop(accent: Color): Color = Color(
    red = (0.048f + accent.red * 0.12f).coerceIn(0f, 1f),
    green = (0.048f + accent.green * 0.12f).coerceIn(0f, 1f),
    blue = (0.064f + accent.blue * 0.14f).coerceIn(0f, 1f),
)

private val Mono = FontFamily.Monospace

private val TuiTypography = Typography(
    displayLarge = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 26.sp),
    headlineMedium = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleLarge = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 18.sp),
    titleMedium = TextStyle(fontFamily = Mono, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyLarge = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    bodyMedium = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 13.sp),
    bodySmall = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Normal, fontSize = 11.sp),
    labelLarge = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 11.sp),
    labelSmall = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 10.sp),
)

private val TuiShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp),
)

@Composable
fun MusicCrabTheme(
    accent: Color = CrabColors.DefaultAccent,
    content: @Composable () -> Unit,
) {
    val scheme = darkColorScheme(
        primary = accent,
        secondary = CrabColors.BadgeAuto,
        tertiary = CrabColors.BadgeRadio,
        background = CrabColors.BgBase,
        surface = CrabColors.BgCard,
        surfaceVariant = CrabColors.BgElevated,
        onPrimary = Color.White,
        onBackground = CrabColors.TextPrimary,
        onSurface = CrabColors.TextPrimary,
        onSurfaceVariant = CrabColors.TextMuted,
        outline = CrabColors.BorderSubtle,
    )
    MaterialTheme(
        colorScheme = scheme,
        typography = TuiTypography,
        shapes = TuiShapes,
        content = content,
    )
}
