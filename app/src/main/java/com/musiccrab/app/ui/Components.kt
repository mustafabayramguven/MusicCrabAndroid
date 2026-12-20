package com.musiccrab.app.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeat
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musiccrab.app.data.LibraryScanner
import com.musiccrab.app.data.Track
import com.musiccrab.app.data.formatDuration
import com.musiccrab.app.ui.theme.CrabColors
import kotlin.math.roundToInt

private val Mono = FontFamily.Monospace

/**
 * Classic ratatui-style bordered box with inline header title on the top edge.
 */
@Composable
fun TuiBox(
    title: String,
    modifier: Modifier = Modifier,
    borderColor: Color = CrabColors.BorderSubtle,
    titleColor: Color = CrabColors.TextPrimary,
    containerColor: Color = CrabColors.BgCard,
    titleBg: Color = CrabColors.BgBase,
    trailing: String? = null,
    trailingColor: Color = CrabColors.TextDim,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier = modifier.padding(top = 7.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(containerColor)
                .border(1.dp, borderColor)
                .padding(top = 10.dp, bottom = 6.dp),
            content = content,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-8).dp)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = " $title ",
                color = titleColor,
                fontFamily = Mono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .background(titleBg)
                    .padding(horizontal = 2.dp),
            )
            if (trailing != null) {
                Text(
                    text = " $trailing ",
                    color = trailingColor,
                    fontFamily = Mono,
                    fontSize = 10.sp,
                    maxLines = 1,
                    modifier = Modifier
                        .background(titleBg)
                        .padding(horizontal = 2.dp),
                )
            }
        }
    }
}

/**
 * Crisp bracketed TUI button with comfortable touch padding.
 */
@Composable
fun TuiButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    accent: Color = CrabColors.DefaultAccent,
    filled: Boolean = false,
    textColor: Color = if (filled) Color.White else if (active) accent else CrabColors.TextPrimary,
    borderColor: Color = if (active || filled) accent else CrabColors.BorderSubtle,
) {
    Box(
        modifier = modifier
            .background(if (filled) accent else if (active) accent.copy(alpha = 0.14f) else CrabColors.BgElevated)
            .border(1.dp, borderColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontFamily = Mono,
            fontSize = 12.sp,
            fontWeight = if (active || filled) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/**
 * Draggable & tappable Unicode block progress bar: `━━━━━━●────`.
 */
@Composable
fun TuiProgressBar(
    progress: Float,
    accent: Color,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeek(frac)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeek(frac)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val cells = (maxWidth.value / 7.8f).roundToInt().coerceIn(12, 48)
        val filled = (clamped * cells).roundToInt().coerceIn(0, cells)
        val empty = (cells - filled).coerceAtLeast(0)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "━".repeat(filled),
                color = accent,
                fontFamily = Mono,
                fontSize = 13.sp,
                maxLines = 1,
            )
            Text(
                text = "●",
                color = CrabColors.TextPrimary,
                fontFamily = Mono,
                fontSize = 13.sp,
                maxLines = 1,
            )
            Text(
                text = "─".repeat(empty),
                color = CrabColors.BorderBright,
                fontFamily = Mono,
                fontSize = 13.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun EqGlyph(isPlaying: Boolean, color: Color) {
    val frames = remember { listOf("▂", "▅", "▃", "▇") }
    if (!isPlaying) {
        Text("⏸", color = color, fontFamily = Mono, fontSize = 12.sp)
        return
    }
    val tr = rememberInfiniteTransition(label = "eqg")
    val idx by tr.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(720, easing = LinearEasing), AnimRepeat.Restart),
        label = "eqIdx",
    )
    Text(
        text = frames[idx.toInt().coerceIn(0, 3)],
        color = color,
        fontFamily = Mono,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
    )
}

/**
 * Sharp-bordered album cover with optional retro pixelated TUI block mode.
 */
@Composable
fun CoverArtBox(
    bitmap: Bitmap?,
    seed: String,
    size: Dp,
    pixelated: Boolean = false,
    borderColor: Color = CrabColors.BorderBright,
    modifier: Modifier = Modifier,
) {
    val accent = LibraryScanner.fallbackAccent(seed)
    val displayBmp = remember(bitmap, pixelated) {
        if (bitmap != null && pixelated) {
            Bitmap.createScaledBitmap(bitmap, 28, 28, true)
        } else {
            bitmap
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .border(1.dp, borderColor)
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.35f),
                        CrabColors.BgBase,
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (displayBmp != null) {
            Image(
                bitmap = displayBmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = if (pixelated) FilterQuality.None else FilterQuality.Medium,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            // Procedural ASCII vinyl look
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("┌─────────┐", color = accent.copy(alpha = 0.65f), fontFamily = Mono, fontSize = (size.value * 0.055f).coerceIn(7f, 14f).sp)
                Text("│  ╭───╮  │", color = accent.copy(alpha = 0.85f), fontFamily = Mono, fontSize = (size.value * 0.055f).coerceIn(7f, 14f).sp)
                Text("│  │ ♪ │  │", color = CrabColors.TextPrimary, fontFamily = Mono, fontSize = (size.value * 0.055f).coerceIn(7f, 14f).sp, fontWeight = FontWeight.Bold)
                Text("│  ╰───╯  │", color = accent.copy(alpha = 0.85f), fontFamily = Mono, fontSize = (size.value * 0.055f).coerceIn(7f, 14f).sp)
                Text("└─────────┘", color = accent.copy(alpha = 0.65f), fontFamily = Mono, fontSize = (size.value * 0.055f).coerceIn(7f, 14f).sp)
            }
        }
    }
}

@Composable
fun TrackRow(
    track: Track,
    isPlaying: Boolean,
    liked: Boolean,
    accent: Color,
    badge: String? = null,
    badgeColor: Color = CrabColors.BadgeAuto,
    onClick: () -> Unit,
    onEnqueue: (() -> Unit)? = null,
    indexPrefix: String? = null,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isPlaying) CrabColors.BgSelected else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left active bar `▎`
            Text(
                text = if (isPlaying) "▎" else " ",
                color = accent,
                fontFamily = Mono,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(4.dp))
            Box(modifier = Modifier.width(20.dp), contentAlignment = Alignment.Center) {
                if (isPlaying) {
                    EqGlyph(isPlaying = true, color = accent)
                } else {
                    Text(
                        text = indexPrefix ?: "·",
                        color = CrabColors.TextDim,
                        fontFamily = Mono,
                        fontSize = 12.sp,
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = track.title,
                        color = if (isPlaying) accent else CrabColors.TextPrimary,
                        fontFamily = Mono,
                        fontSize = 13.sp,
                        fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (liked) {
                        Text(
                            text = " ♥",
                            color = CrabColors.HeartPink,
                            fontFamily = Mono,
                            fontSize = 12.sp,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = track.displayArtist,
                        color = CrabColors.TextMuted,
                        fontFamily = Mono,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (badge != null) {
                        Text(
                            text = "[$badge]",
                            color = badgeColor,
                            fontFamily = Mono,
                            fontSize = 10.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = formatDuration(track.durationMs),
                color = CrabColors.TextDim,
                fontFamily = Mono,
                fontSize = 11.sp,
            )
            if (onEnqueue != null) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .border(1.dp, CrabColors.BorderSubtle)
                        .clickable(onClick = onEnqueue)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "+",
                        color = CrabColors.TextMuted,
                        fontFamily = Mono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(CrabColors.BgBase.copy(alpha = 0.65f)),
        )
    }
}

@Composable
fun MiniPlayerBar(
    track: Track,
    artwork: Bitmap?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    reason: String?,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
) {
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .background(CrabColors.BgCard)
            .border(1.dp, accent.copy(alpha = 0.65f))
            .clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverArtBox(
                bitmap = artwork,
                seed = "${track.primaryArtist}|${track.displayAlbum}",
                size = 38.dp,
                pixelated = true,
                borderColor = accent.copy(alpha = 0.6f),
            )
            Spacer(Modifier.width(8.dp))
            EqGlyph(isPlaying = isPlaying, color = accent)
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = CrabColors.TextPrimary,
                    fontFamily = Mono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (reason != null) "${track.displayArtist} • $reason" else track.displayArtist,
                    color = if (reason != null) CrabColors.BadgeAuto else CrabColors.TextMuted,
                    fontFamily = Mono,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(6.dp))
            TuiButton(
                label = if (isPlaying) "⏸" else "▶",
                onClick = onTogglePlay,
                filled = true,
                accent = accent,
            )
            Spacer(Modifier.width(4.dp))
            TuiButton(
                label = "⏭",
                onClick = onNext,
                accent = accent,
            )
        }
        // Thin crisp TUI progress line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(CrabColors.BorderSubtle),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(3.dp)
                    .background(accent),
            )
        }
    }
}
