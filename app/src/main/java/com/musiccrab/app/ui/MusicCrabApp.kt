package com.musiccrab.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musiccrab.app.MusicCrabViewModel
import com.musiccrab.app.data.NavTab
import com.musiccrab.app.data.QueueSource
import com.musiccrab.app.data.formatDuration
import com.musiccrab.app.ui.theme.CrabColors

private val Mono = FontFamily.Monospace

@Composable
fun MusicCrabApp(vm: MusicCrabViewModel) {
    val accent = vm.accentColor

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CrabColors.BgBase),
    ) {
        Scaffold(
            containerColor = CrabColors.BgBase,
            topBar = {
                // Terminal status top strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CrabColors.BgSidebar)
                        .statusBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("♪ ", color = accent, fontFamily = Mono, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("MusicCrab", color = CrabColors.TextPrimary, fontFamily = Mono, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("  • yerel", color = CrabColors.TextDim, fontFamily = Mono, fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (vm.scanning) "↻ TARIYOR" else "${vm.tracks.size} PARÇA",
                                color = CrabColors.TextMuted,
                                fontFamily = Mono,
                                fontSize = 10.sp,
                            )
                            Text(
                                text = if (vm.profile.autoplay) "∞ OTO" else "∞ KAP",
                                color = if (vm.profile.autoplay) CrabColors.BadgeAuto else CrabColors.TextDim,
                                fontFamily = Mono,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .border(1.dp, if (vm.profile.autoplay) CrabColors.BadgeAuto.copy(alpha = 0.5f) else CrabColors.BorderSubtle)
                                    .clickable(onClick = vm::toggleAutoplay)
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CrabColors.BorderSubtle))
                }
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .background(CrabColors.BgSidebar)
                        .navigationBarsPadding(),
                ) {
                    vm.currentTrack?.let { cur ->
                        MiniPlayerBar(
                            track = cur,
                            artwork = vm.currentArtwork,
                            isPlaying = vm.isPlaying,
                            positionMs = vm.positionMs,
                            durationMs = vm.durationMs,
                            accent = accent,
                            reason = vm.currentSource.badge().second,
                            onOpen = { vm.showNowPlaying = true },
                            onTogglePlay = vm::togglePlayPause,
                            onNext = { vm.skipNext(true) },
                        )
                    }
                    TuiBottomBar(
                        currentTab = vm.currentTab,
                        accent = accent,
                        onSelect = { tab ->
                            vm.currentTab = tab
                            vm.selectedAlbum = null
                            vm.selectedArtist = null
                        },
                    )
                }
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                when (vm.currentTab) {
                    NavTab.HOME -> HomeScreen(vm, accent)
                    NavTab.ALBUMS -> AlbumsScreen(vm, accent)
                    NavTab.ARTISTS -> ArtistsScreen(vm, accent)
                    NavTab.SONGS -> SongsScreen(vm, accent)
                    NavTab.QUEUE -> QueueScreen(vm, accent)
                    NavTab.SEARCH -> SearchScreen(vm, accent)
                }

                vm.toast?.let { msg ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                            .background(CrabColors.BgCard)
                            .border(1.dp, accent)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "● $msg",
                            color = CrabColors.TextPrimary,
                            fontFamily = Mono,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = vm.showNowPlaying,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            NowPlayingScreen(vm)
        }
    }
}

@Composable
private fun TuiBottomBar(
    currentTab: NavTab,
    accent: Color,
    onSelect: (NavTab) -> Unit,
) {
    val items = listOf(
        Triple(NavTab.HOME, "⌂", "Ana"),
        Triple(NavTab.ALBUMS, "▣", "Alb"),
        Triple(NavTab.ARTISTS, "♪", "San"),
        Triple(NavTab.SONGS, "≡", "Şrk"),
        Triple(NavTab.QUEUE, "☰", "Sır"),
        Triple(NavTab.SEARCH, "⌕", "Ara"),
    )
    Column {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CrabColors.BorderSubtle))
        Row(modifier = Modifier.fillMaxWidth()) {
            items.forEach { (tab, glyph, short) ->
                val active = currentTab == tab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (active) CrabColors.BgSelected else CrabColors.BgSidebar)
                        .clickable { onSelect(tab) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(2.dp)
                            .background(if (active) accent else Color.Transparent),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$glyph $short",
                        color = if (active) accent else CrabColors.TextDim,
                        fontFamily = Mono,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(vm: MusicCrabViewModel, accent: Color) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "▸ Ana Sayfa",
                        color = CrabColors.TextPrimary,
                        fontFamily = Mono,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (vm.profile.totalListens > 0) {
                            "${vm.profile.totalListens} dinleme öğrenildi • saat bazlı akış"
                        } else {
                            "Dinledikçe sana göre şekillenir"
                        },
                        color = CrabColors.TextMuted,
                        fontFamily = Mono,
                        fontSize = 11.sp,
                    )
                }
                TuiButton(label = "↻ TARA", onClick = vm::scanLibrary, accent = accent)
            }
        }

        if (vm.homeShelves.isEmpty()) {
            item {
                TuiBox(title = "Durum") {
                    Text(
                        text = if (vm.scanning) "  Kütüphane taranıyor..." else "  Henüz ses dosyası bulunamadı.",
                        color = CrabColors.TextMuted,
                        fontFamily = Mono,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        items(vm.homeShelves) { shelf ->
            TuiBox(
                title = shelf.title,
                trailing = "${shelf.items.size} parça",
                borderColor = CrabColors.BorderSubtle,
            ) {
                Text(
                    text = "  ${shelf.subtitle}",
                    color = CrabColors.TextDim,
                    fontFamily = Mono,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                shelf.items.take(6).forEachIndexed { idx, (track, reason) ->
                    TrackRow(
                        track = track,
                        isPlaying = vm.currentTrack?.id == track.id,
                        liked = vm.isLiked(track),
                        accent = accent,
                        badge = reason,
                        badgeColor = CrabColors.BadgeAuto,
                        indexPrefix = "${idx + 1}",
                        onClick = { vm.playShelfItem(shelf, idx) },
                        onEnqueue = { vm.enqueue(track) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumsScreen(vm: MusicCrabViewModel, accent: Color) {
    val selected = vm.selectedAlbum
    if (selected != null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TuiButton(label = "← ALBÜMLER", onClick = { vm.selectedAlbum = null }, accent = accent)
                TuiButton(label = "▶ ÇAL", onClick = { vm.playAlbumFrom(selected, 0) }, filled = true, accent = accent)
            }
            Spacer(Modifier.height(10.dp))
            TuiBox(
                title = selected.name,
                trailing = selected.year?.toString() ?: "—",
                borderColor = accent.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoverArtBox(
                        bitmap = null,
                        seed = "${selected.artist}|${selected.name}",
                        size = 64.dp,
                        pixelated = true,
                        borderColor = accent,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(selected.artist, color = accent, fontFamily = Mono, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${selected.tracks.size} parça • ${formatDuration(selected.totalDurationMs)}",
                            color = CrabColors.TextMuted,
                            fontFamily = Mono,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(1.dp, CrabColors.BorderSubtle)
                    .background(CrabColors.BgCard),
            ) {
                itemsIndexed(selected.tracks) { i, t ->
                    TrackRow(
                        track = t,
                        isPlaying = vm.currentTrack?.id == t.id,
                        liked = vm.isLiked(t),
                        accent = accent,
                        indexPrefix = "${t.trackNum ?: (i + 1)}",
                        onClick = { vm.playAlbumFrom(selected, i) },
                        onEnqueue = { vm.enqueue(t) },
                    )
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text(
            text = "▸ Albümler  [${vm.albums.size}]",
            color = CrabColors.TextPrimary,
            fontFamily = Mono,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
        ) {
            items(vm.albums) { alb ->
                Column(
                    modifier = Modifier
                        .background(CrabColors.BgCard)
                        .border(1.dp, CrabColors.BorderSubtle)
                        .clickable { vm.selectedAlbum = alb }
                        .padding(6.dp),
                ) {
                    CoverArtBox(
                        bitmap = null,
                        seed = "${alb.artist}|${alb.name}",
                        size = 140.dp,
                        pixelated = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(alb.name, color = CrabColors.TextPrimary, fontFamily = Mono, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${alb.artist}${alb.year?.let { " ($it)" } ?: ""}",
                        color = CrabColors.TextMuted,
                        fontFamily = Mono,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistsScreen(vm: MusicCrabViewModel, accent: Color) {
    val selected = vm.selectedArtist
    if (selected != null) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TuiButton(label = "← SANATÇILAR", onClick = { vm.selectedArtist = null }, accent = accent)
                TuiButton(label = "▶ ÇAL", onClick = { vm.playArtistFrom(selected, 0) }, filled = true, accent = accent)
            }
            Spacer(Modifier.height(8.dp))
            TuiBox(
                title = selected.name,
                trailing = "${selected.albumCount} alb • ${selected.tracks.size} prç",
                borderColor = accent.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(selected.tracks) { i, t ->
                        TrackRow(
                            track = t,
                            isPlaying = vm.currentTrack?.id == t.id,
                            liked = vm.isLiked(t),
                            accent = accent,
                            indexPrefix = "${i + 1}",
                            onClick = { vm.playArtistFrom(selected, i) },
                            onEnqueue = { vm.enqueue(t) },
                        )
                    }
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text(
            text = "▸ Sanatçılar  [${vm.artists.size}]",
            color = CrabColors.TextPrimary,
            fontFamily = Mono,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(CrabColors.BgCard)
                .border(1.dp, CrabColors.BorderSubtle),
        ) {
            items(vm.artists) { ar ->
                val aff = vm.profile.artistAffinity[ar.name.lowercase()] ?: 0.0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.selectedArtist = ar }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (aff >= 0.8) "▎ ${ar.name} ★" else "  ${ar.name}",
                        color = if (aff >= 0.8) accent else CrabColors.TextPrimary,
                        fontFamily = Mono,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${ar.albumCount}a/${ar.tracks.size}p",
                        color = CrabColors.TextDim,
                        fontFamily = Mono,
                        fontSize = 11.sp,
                    )
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CrabColors.BgBase.copy(alpha = 0.6f)))
            }
        }
    }
}

@Composable
private fun SongsScreen(vm: MusicCrabViewModel, accent: Color) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "▸ Şarkılar [${vm.sortedSongs.size}]",
                color = CrabColors.TextPrimary,
                fontFamily = Mono,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            TuiButton(
                label = "⇅ ${vm.sortOrder.label}",
                onClick = vm::cycleSort,
                active = true,
                accent = accent,
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(CrabColors.BgCard)
                .border(1.dp, CrabColors.BorderSubtle),
        ) {
            itemsIndexed(vm.sortedSongs, key = { _, t -> t.id }) { i, t ->
                TrackRow(
                    track = t,
                    isPlaying = vm.currentTrack?.id == t.id,
                    liked = vm.isLiked(t),
                    accent = accent,
                    indexPrefix = "${i + 1}",
                    onClick = { vm.playTrack(t) },
                    onEnqueue = { vm.enqueue(t) },
                )
            }
        }
    }
}

@Composable
private fun QueueScreen(vm: MusicCrabViewModel, accent: Color) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "▸ Sıradakiler [${vm.queue.size}]",
                color = CrabColors.TextPrimary,
                fontFamily = Mono,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TuiButton(
                    label = if (vm.profile.autoplay) "∞ ON" else "∞ OFF",
                    active = vm.profile.autoplay,
                    accent = CrabColors.BadgeAuto,
                    onClick = vm::toggleAutoplay,
                )
                TuiButton(
                    label = "TEMİZLE",
                    onClick = vm::clearQueue,
                    textColor = CrabColors.TextMuted,
                )
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(CrabColors.BgCard)
                .border(1.dp, CrabColors.BorderSubtle),
        ) {
            itemsIndexed(vm.queue) { i, q ->
                val (k, r) = q.source.badge()
                val bc = when (q.source) {
                    is QueueSource.Autoplay -> CrabColors.BadgeAuto
                    is QueueSource.Station -> CrabColors.BadgeRadio
                    else -> accent
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        TrackRow(
                            track = q.track,
                            isPlaying = false,
                            liked = vm.isLiked(q.track),
                            accent = accent,
                            badge = if (r != null) "$k • $r" else k,
                            badgeColor = bc,
                            indexPrefix = "${i + 1}",
                            onClick = {
                                vm.removeFromQueue(i)
                                vm.playTrack(q.track, q.source)
                            },
                        )
                    }
                    Text(
                        text = "✕",
                        color = CrabColors.TextDim,
                        fontFamily = Mono,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clickable { vm.removeFromQueue(i) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(vm: MusicCrabViewModel, accent: Color) {
    val results = vm.filteredSearch()
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
        TuiBox(
            title = "Ara",
            trailing = "${results.size} sonuç",
            borderColor = accent,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("⌕ ", color = accent, fontFamily = Mono, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Box(modifier = Modifier.weight(1f)) {
                    if (vm.searchQuery.isEmpty()) {
                        Text(
                            text = "şarkı, sanatçı, albüm veya tür...",
                            color = CrabColors.TextDim,
                            fontFamily = Mono,
                            fontSize = 13.sp,
                        )
                    }
                    BasicTextField(
                        value = vm.searchQuery,
                        onValueChange = { vm.searchQuery = it },
                        singleLine = true,
                        cursorBrush = SolidColor(accent),
                        textStyle = TextStyle(
                            color = CrabColors.TextPrimary,
                            fontFamily = Mono,
                            fontSize = 13.sp,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (vm.searchQuery.isNotEmpty()) {
                    Text(
                        text = "✕",
                        color = CrabColors.TextMuted,
                        fontFamily = Mono,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clickable { vm.searchQuery = "" }
                            .padding(horizontal = 6.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(CrabColors.BgCard)
                .border(1.dp, CrabColors.BorderSubtle),
        ) {
            itemsIndexed(results, key = { _, t -> t.id }) { i, t ->
                TrackRow(
                    track = t,
                    isPlaying = vm.currentTrack?.id == t.id,
                    liked = vm.isLiked(t),
                    accent = accent,
                    indexPrefix = "${i + 1}",
                    onClick = { vm.playTrack(t) },
                    onEnqueue = { vm.enqueue(t) },
                )
            }
        }
    }
}
