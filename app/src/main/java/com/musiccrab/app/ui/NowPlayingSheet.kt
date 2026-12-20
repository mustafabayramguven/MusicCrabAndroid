package com.musiccrab.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeat
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musiccrab.app.MusicCrabViewModel
import com.musiccrab.app.data.QueueSource
import com.musiccrab.app.data.RepeatMode
import com.musiccrab.app.data.formatDuration
import com.musiccrab.app.ui.theme.CrabColors
import com.musiccrab.app.ui.theme.ambientBackdrop
import kotlin.math.sin

@Composable
fun NowPlayingScreen(vm: MusicCrabViewModel) {
    val track = vm.currentTrack ?: return
    val accent = vm.accentColor
    val bgTop = ambientBackdrop(accent)
    val liked = vm.isLiked(track)
    val (kind, reason) = vm.currentSource.badge()

    val transition = rememberInfiniteTransition(label = "eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), AnimRepeat.Restart),
        label = "eqPhase",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, CrabColors.BgBase)))
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = { vm.showNowPlaying = false }) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Kapat", tint = CrabColors.TextPrimary)
            }
            Text(
                text = "ŞİMDİ ÇALIYOR",
                color = CrabColors.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            )
            IconButton(onClick = { vm.startStationFrom(track) }) {
                Icon(Icons.Rounded.Radio, contentDescription = "Radyo Başlat", tint = CrabColors.BadgeRadio)
            }
        }

        Spacer(Modifier.height(14.dp))

        // Large Apple Music artwork
        CoverArtBox(
            bitmap = vm.currentArtwork,
            seed = "${track.primaryArtist}|${track.displayAlbum}",
            size = 280.dp,
            cornerRadius = 22.dp,
        )

        Spacer(Modifier.height(22.dp))

        // Title + Heart + Dislike
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = CrabColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = track.displayArtist,
                    color = accent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        track.displayAlbum,
                        track.year?.toString(),
                        track.genre.takeIf { it.isNotBlank() },
                        track.format,
                    ).joinToString(" • "),
                    color = CrabColors.TextMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = { vm.toggleLike(track) }) {
                Icon(
                    imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favori",
                    tint = if (liked) CrabColors.HeartPink else CrabColors.TextMuted,
                )
            }
            IconButton(onClick = { vm.toggleDislike(track) }) {
                Icon(
                    imageVector = Icons.Rounded.ThumbDown,
                    contentDescription = "Daha az öner",
                    tint = CrabColors.TextDim,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Algorithm reason pill
        if (reason != null) {
            Spacer(Modifier.height(8.dp))
            val pillColor = if (vm.currentSource is QueueSource.Autoplay) CrabColors.BadgeAuto else CrabColors.BadgeRadio
            Surface(
                color = pillColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50),
            ) {
                Text(
                    text = "◈ $kind: $reason",
                    color = pillColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Animated equalizer strip
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(22.dp),
        ) {
            for (i in 0 until 18) {
                val frac = if (vm.isPlaying) {
                    (sin(phase + i * 0.65f) * 0.5f + 0.5f).coerceIn(0.18f, 1f)
                } else 0.18f
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height((20f * frac).dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent.copy(alpha = if (vm.isPlaying) 0.85f else 0.35f)),
                )
            }
        }

        // Seekbar
        Slider(
            value = if (vm.durationMs > 0L) (vm.positionMs.toFloat() / vm.durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
            onValueChange = { frac -> vm.seekTo((frac * vm.durationMs).toLong()) },
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accent,
                inactiveTrackColor = CrabColors.BorderSubtle,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(formatDuration(vm.positionMs), color = CrabColors.TextDim, fontSize = 11.sp)
            Text(formatDuration(vm.durationMs), color = CrabColors.TextDim, fontSize = 11.sp)
        }

        Spacer(Modifier.height(8.dp))

        // Transport controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = vm::toggleShuffle) {
                Icon(
                    Icons.Rounded.Shuffle,
                    contentDescription = "Karışık",
                    tint = if (vm.profile.shuffle) accent else CrabColors.TextDim,
                )
            }
            IconButton(onClick = vm::skipPrev, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Rounded.SkipPrevious,
                    contentDescription = "Önceki",
                    tint = CrabColors.TextPrimary,
                    modifier = Modifier.size(34.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable(onClick = vm::togglePlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (vm.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Çal/Duraklat",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp),
                )
            }
            IconButton(onClick = { vm.skipNext(true) }, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Rounded.SkipNext,
                    contentDescription = "Sonraki",
                    tint = CrabColors.TextPrimary,
                    modifier = Modifier.size(34.dp),
                )
            }
            IconButton(onClick = vm::cycleRepeat) {
                Icon(
                    imageVector = if (vm.profile.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Tekrar",
                    tint = if (vm.profile.repeatMode != RepeatMode.OFF) accent else CrabColors.TextDim,
                )
            }
            IconButton(onClick = vm::toggleAutoplay) {
                Icon(
                    Icons.Rounded.AllInclusive,
                    contentDescription = "Otomatik çalma",
                    tint = if (vm.profile.autoplay) CrabColors.BadgeAuto else CrabColors.TextDim,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Up Next preview
        if (vm.queue.isNotEmpty()) {
            Text(
                text = "Sıradakiler",
                color = CrabColors.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
            )
            LazyColumn(modifier = Modifier.weight(1f)) {
                itemsIndexed(vm.queue.take(6)) { i, entry ->
                    val (ek, er) = entry.source.badge()
                    val bc = if (entry.source is QueueSource.Autoplay) CrabColors.BadgeAuto else CrabColors.BadgeRadio
                    TrackRow(
                        track = entry.track,
                        isPlaying = false,
                        liked = vm.isLiked(entry.track),
                        accent = accent,
                        badge = er ?: ek,
                        badgeColor = bc,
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
