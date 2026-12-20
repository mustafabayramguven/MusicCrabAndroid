package com.musiccrab.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeat
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musiccrab.app.MusicCrabViewModel
import com.musiccrab.app.data.QueueSource
import com.musiccrab.app.data.RepeatMode
import com.musiccrab.app.data.formatDuration
import com.musiccrab.app.ui.theme.CrabColors
import com.musiccrab.app.ui.theme.ambientBackdrop
import kotlin.math.roundToInt
import kotlin.math.sin

private val Mono = FontFamily.Monospace

@Composable
fun NowPlayingScreen(vm: MusicCrabViewModel) {
    val track = vm.currentTrack ?: return
    val accent = vm.accentColor
    val bgTop = ambientBackdrop(accent)
    val liked = vm.isLiked(track)
    val (kind, reason) = vm.currentSource.badge()
    var pixelCover by remember { mutableStateOf(false) }

    val transition = rememberInfiniteTransition(label = "eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), AnimRepeat.Restart),
        label = "eqPhase",
    )

    val bars = remember { charArrayOf('▁', '▂', '▃', '▄', '▅', '▆', '▇') }
    val eqText = buildString(26) {
        for (i in 0 until 26) {
            val lvl = if (!vm.isPlaying) {
                0
            } else {
                val p = phase + i * 0.65f
                val v = (sin(p) * 0.5f + 0.5f) * 0.7f + (kotlin.math.cos(p * 1.7f) * 0.5f + 0.5f) * 0.3f
                (v * 6f).roundToInt().coerceIn(0, 6)
            }
            append(bars[lvl])
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, CrabColors.BgBase)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Terminal header strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TuiButton(
                label = "← GERİ",
                onClick = { vm.showNowPlaying = false },
                accent = accent,
            )
            Text(
                text = "● ŞİMDİ ÇALIYOR",
                color = accent,
                fontFamily = Mono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            TuiButton(
                label = "RADYO",
                onClick = { vm.startStationFrom(track) },
                accent = CrabColors.BadgeRadio,
                textColor = CrabColors.BadgeRadio,
                borderColor = CrabColors.BadgeRadio.copy(alpha = 0.6f),
            )
        }

        Spacer(Modifier.height(14.dp))

        // Bordered artwork frame (tap to toggle crisp vs retro pixel TUI cover!)
        Box(contentAlignment = Alignment.BottomEnd) {
            CoverArtBox(
                bitmap = vm.currentArtwork,
                seed = "${track.primaryArtist}|${track.displayAlbum}",
                size = 236.dp,
                pixelated = pixelCover,
                borderColor = accent,
                modifier = Modifier.clickable { pixelCover = !pixelCover },
            )
            Text(
                text = if (pixelCover) " [PIX] " else " [IMG] ",
                color = CrabColors.TextPrimary,
                fontFamily = Mono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(CrabColors.BgBase.copy(alpha = 0.85f))
                    .border(1.dp, accent.copy(alpha = 0.7f))
                    .clickable { pixelCover = !pixelCover }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }

        Spacer(Modifier.height(14.dp))

        // Title + artist + metadata + equalizer
        Text(
            text = track.title,
            color = CrabColors.TextPrimary,
            fontFamily = Mono,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = track.displayArtist,
            color = accent,
            fontFamily = Mono,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = listOfNotNull(
                track.displayAlbum,
                track.year?.toString(),
                track.genre.takeIf { it.isNotBlank() },
                track.format,
            ).joinToString(" • "),
            color = CrabColors.TextMuted,
            fontFamily = Mono,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(6.dp))

        if (reason != null) {
            val pillColor = if (vm.currentSource is QueueSource.Autoplay) CrabColors.BadgeAuto else CrabColors.BadgeRadio
            Text(
                text = "[◈ $kind: $reason]",
                color = pillColor,
                fontFamily = Mono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(pillColor.copy(alpha = 0.12f))
                    .border(1.dp, pillColor.copy(alpha = 0.45f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
            Spacer(Modifier.height(6.dp))
        }

        Text(
            text = eqText,
            color = accent,
            fontFamily = Mono,
            fontSize = 14.sp,
            letterSpacing = 1.sp,
        )

        Spacer(Modifier.height(8.dp))

        // Draggable Unicode TUI progress bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(formatDuration(vm.positionMs), color = CrabColors.TextDim, fontFamily = Mono, fontSize = 11.sp)
            Spacer(Modifier.width(8.dp))
            TuiProgressBar(
                progress = if (vm.durationMs > 0L) vm.positionMs.toFloat() / vm.durationMs.toFloat() else 0f,
                accent = accent,
                onSeek = { frac -> vm.seekTo((frac * vm.durationMs).toLong()) },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(formatDuration(vm.durationMs), color = CrabColors.TextDim, fontFamily = Mono, fontSize = 11.sp)
        }

        Spacer(Modifier.height(10.dp))

        // Tactile TUI transport button row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TuiButton(
                label = "⇄",
                active = vm.profile.shuffle,
                accent = accent,
                onClick = vm::toggleShuffle,
            )
            TuiButton(
                label = "⏮",
                onClick = vm::skipPrev,
                accent = accent,
            )
            TuiButton(
                label = if (vm.isPlaying) "  ⏸  " else "  ▶  ",
                filled = true,
                accent = accent,
                onClick = vm::togglePlayPause,
            )
            TuiButton(
                label = "⏭",
                onClick = { vm.skipNext(true) },
                accent = accent,
            )
            TuiButton(
                label = if (vm.profile.repeatMode == RepeatMode.ONE) "↻1" else "↻",
                active = vm.profile.repeatMode != RepeatMode.OFF,
                accent = accent,
                onClick = vm::cycleRepeat,
            )
            TuiButton(
                label = "∞",
                active = vm.profile.autoplay,
                accent = CrabColors.BadgeAuto,
                onClick = vm::toggleAutoplay,
            )
        }

        Spacer(Modifier.height(8.dp))

        // Explicit feedback row
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TuiButton(
                label = if (liked) "♥ FAVORİ" else "♡ FAVORİ",
                active = liked,
                accent = CrabColors.HeartPink,
                onClick = { vm.toggleLike(track) },
            )
            TuiButton(
                label = "✕ AZ ÖNER",
                onClick = { vm.toggleDislike(track) },
                textColor = CrabColors.TextMuted,
            )
        }

        Spacer(Modifier.height(12.dp))

        // Bordered Up Next queue preview box
        TuiBox(
            title = "SIRADAKİLER",
            trailing = if (vm.profile.autoplay) "∞ OTO AÇIK" else "∞ OTO KAPALI",
            trailingColor = if (vm.profile.autoplay) CrabColors.BadgeAuto else CrabColors.TextDim,
            titleBg = CrabColors.BgBase,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            if (vm.queue.isEmpty()) {
                Text(
                    text = "  Sıra boş.",
                    color = CrabColors.TextDim,
                    fontFamily = Mono,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(10.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(vm.queue.take(8)) { i, entry ->
                        val (ek, er) = entry.source.badge()
                        val bc = if (entry.source is QueueSource.Autoplay) CrabColors.BadgeAuto else CrabColors.BadgeRadio
                        TrackRow(
                            track = entry.track,
                            isPlaying = false,
                            liked = vm.isLiked(entry.track),
                            accent = accent,
                            badge = er ?: ek,
                            badgeColor = bc,
                            indexPrefix = "${i + 1}",
                            onClick = {
                                vm.removeFromQueue(i)
                                vm.playTrack(entry.track, entry.source)
                            },
                        )
                    }
                }
            }
        }
    }
}
