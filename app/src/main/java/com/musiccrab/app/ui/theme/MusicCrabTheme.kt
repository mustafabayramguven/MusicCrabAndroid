package com.musiccrab.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object CrabColors {
    val BgBase = Color(0xFF0D0D11)
    val BgCard = Color(0xFF17171E)
    val BgElevated = Color(0xFF20202A)
    val BgSelected = Color(0xFF262633)
    val BorderSubtle = Color(0xFF2A2A36)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextMuted = Color(0xFF8E8E96)
    val TextDim = Color(0xFF5C5C66)
    val DefaultAccent = Color(0xFFFA2D48)
    val HeartPink = Color(0xFFFF375F)
    val BadgeAuto = Color(0xFF64D2FF)
    val BadgeRadio = Color(0xFFBF5AF2)
}

fun ambientBackdrop(accent: Color): Color = Color(
    red = (0.048f + accent.red * 0.14f).coerceIn(0f, 1f),
    green = (0.048f + accent.green * 0.14f).coerceIn(0f, 1f),
    blue = (0.064f + accent.blue * 0.16f).coerceIn(0f, 1f),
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
        content = content,
    )
}
