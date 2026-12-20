package com.musiccrab.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musiccrab.app.MusicCrabViewModel
import com.musiccrab.app.data.NavTab
import com.musiccrab.app.data.QueueSource
import com.musiccrab.app.data.formatDuration
import com.musiccrab.app.ui.theme.CrabColors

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
            bottomBar = {
                Column(
                    modifier = Modifier
                        .background(CrabColors.BgCard)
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
                    NavigationBar(
                        containerColor = CrabColors.BgCard,
                        tonalElevation = 0.dp,
                    ) {
                        val navItems = listOf(
                            NavTab.HOME to Icons.Rounded.Home,
                            NavTab.ALBUMS to Icons.Rounded.Album,
                            NavTab.ARTISTS to Icons.Rounded.Person,
                            NavTab.SONGS to Icons.Rounded.LibraryMusic,
                            NavTab.QUEUE to Icons.Rounded.QueueMusic,
                            NavTab.SEARCH to Icons.Rounded.Search,
                        )
                        navItems.forEach { (tab, icon) ->
                            val selected = vm.currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    vm.currentTab = tab
                                    vm.selectedAlbum = null
                                    vm.selectedArtist = null
                                },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1, fontSize = 10.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = accent,
                                    selectedTextColor = accent,
                                    unselectedIconColor = CrabColors.TextDim,
                                    unselectedTextColor = CrabColors.TextDim,
                                    indicatorColor = accent.copy(alpha = 0.14f),
                                ),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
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
                    Surface(
                        color = CrabColors.BgElevated,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                    ) {
                        Text(
                            text = msg,
                            color = CrabColors.TextPrimary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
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
private fun HomeScreen(vm: MusicCrabViewModel, accent: Color) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Ana Sayfa",
                        color = CrabColors.TextPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (vm.profile.totalListens > 0) {
                            "${vm.profile.totalListens} dinleme öğrenildi • ${vm.tracks.size} parça"
                        } else {
                            "${vm.tracks.size} parça • Dinledikçe akıllanır"
                        },
                        color = CrabColors.TextMuted,
                        fontSize = 12.sp,
                    )
                }
                IconButton(onClick = vm::scanLibrary) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Tara", tint = accent)
                }
            }
        }

        if (vm.homeShelves.isEmpty()) {
            item {
                Text(
                    text = if (vm.scanning) "Kütüphane taranıyor..." else "Cihazında henüz ses dosyası bulunamadı.",
                    color = CrabColors.TextMuted,
                    modifier = Modifier.padding(24.dp),
                )
            }
        }

        items(vm.homeShelves) { shelf ->
            Column(modifier = Modifier.padding(top = 14.dp)) {
                Text(
                    text = shelf.title,
                    color = CrabColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
                Text(
                    text = shelf.subtitle,
                    color = CrabColors.TextDim,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(shelf.items) { idx, (track, reason) ->
                        Column(
                            modifier = Modifier
                                .width(142.dp)
                                .clickable { vm.playShelfItem(shelf, idx) },
                        ) {
                            CoverArtBox(
                                bitmap = null,
                                seed = "${track.primaryArtist}|${track.displayAlbum}",
                                size = 142.dp,
                                cornerRadius = 14.dp,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = track.title,
                                color = CrabColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = track.displayArtist,
                                color = CrabColors.TextMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "◈ $reason",
                                color = accent,
                                fontSize = 10.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumsScreen(vm: MusicCrabViewModel, accent: Color) {
    val selected = vm.selectedAlbum
    if (selected != null) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { vm.selectedAlbum = null }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Geri", tint = accent)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(selected.name, color = CrabColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${selected.artist} • ${selected.year ?: "—"} • ${selected.tracks.size} parça • ${formatDuration(selected.totalDurationMs)}",
                        color = CrabColors.TextMuted,
                        fontSize = 12.sp,
                    )
                }
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                itemsIndexed(selected.tracks) { i, t ->
                    TrackRow(
                        track = t,
                        isPlaying = vm.currentTrack?.id == t.id,
                        liked = vm.isLiked(t),
                        accent = accent,
                        onClick = { vm.playAlbumFrom(selected, i) },
                        onEnqueue = { vm.enqueue(t) },
                    )
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Albümler",
            color = CrabColors.TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(vm.albums) { alb ->
                Column(modifier = Modifier.clickable { vm.selectedAlbum = alb }) {
                    CoverArtBox(
                        bitmap = null,
                        seed = "${alb.artist}|${alb.name}",
                        size = 165.dp,
                        cornerRadius = 14.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(alb.name, color = CrabColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(alb.artist, color = CrabColors.TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ArtistsScreen(vm: MusicCrabViewModel, accent: Color) {
    val selected = vm.selectedArtist
    if (selected != null) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { vm.selectedArtist = null }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Geri", tint = accent)
                }
                Column {
                    Text(selected.name, color = CrabColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("${selected.albumCount} albüm • ${selected.tracks.size} parça", color = CrabColors.TextMuted, fontSize = 12.sp)
                }
            }
            LazyColumn {
                itemsIndexed(selected.tracks) { i, t ->
                    TrackRow(
                        track = t,
                        isPlaying = vm.currentTrack?.id == t.id,
                        liked = vm.isLiked(t),
                        accent = accent,
                        onClick = { vm.playArtistFrom(selected, i) },
                        onEnqueue = { vm.enqueue(t) },
                    )
                }
            }
        }
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Text(
                text = "Sanatçılar",
                color = CrabColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            )
        }
        items(vm.artists) { ar ->
            val aff = vm.profile.artistAffinity[ar.name.lowercase()] ?: 0.0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { vm.selectedArtist = ar }
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (aff >= 0.8) "${ar.name} ★" else ar.name,
                        color = CrabColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text("${ar.albumCount} albüm • ${ar.tracks.size} parça", color = CrabColors.TextMuted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun SongsScreen(vm: MusicCrabViewModel, accent: Color) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Şarkılar", color = CrabColors.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            AssistChip(
                onClick = vm::cycleSort,
                label = { Text(vm.sortOrder.label, fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Rounded.Sort, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = AssistChipDefaults.assistChipColors(
                    labelColor = accent,
                    leadingIconContentColor = accent,
                ),
            )
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(vm.sortedSongs, key = { it.id }) { t ->
                TrackRow(
                    track = t,
                    isPlaying = vm.currentTrack?.id == t.id,
                    liked = vm.isLiked(t),
                    accent = accent,
                    onClick = { vm.playTrack(t) },
                    onEnqueue = { vm.enqueue(t) },
                )
            }
        }
    }
}

@Composable
private fun QueueScreen(vm: MusicCrabViewModel, accent: Color) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Sıradakiler", color = CrabColors.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("${vm.queue.size} parça", color = CrabColors.TextMuted, fontSize = 12.sp)
            }
            Row {
                IconButton(onClick = vm::toggleAutoplay) {
                    Icon(
                        Icons.Rounded.AllInclusive,
                        contentDescription = "Otomatik çalma",
                        tint = if (vm.profile.autoplay) CrabColors.BadgeAuto else CrabColors.TextDim,
                    )
                }
                IconButton(onClick = vm::clearQueue) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Temizle", tint = CrabColors.TextMuted)
                }
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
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
                            onClick = {
                                vm.removeFromQueue(i)
                                vm.playTrack(q.track, q.source)
                            },
                        )
                    }
                    IconButton(onClick = { vm.removeFromQueue(i) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Çıkar", tint = CrabColors.TextDim, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(vm: MusicCrabViewModel, accent: Color) {
    val results = vm.filteredSearch()
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = vm.searchQuery,
            onValueChange = { vm.searchQuery = it },
            placeholder = { Text("Şarkı, sanatçı, albüm veya tür ara...", color = CrabColors.TextDim) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = accent) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = CrabColors.BorderSubtle,
                focusedContainerColor = CrabColors.BgCard,
                unfocusedContainerColor = CrabColors.BgCard,
                focusedTextColor = CrabColors.TextPrimary,
                unfocusedTextColor = CrabColors.TextPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(results, key = { it.id }) { t ->
                TrackRow(
                    track = t,
                    isPlaying = vm.currentTrack?.id == t.id,
                    liked = vm.isLiked(t),
                    accent = accent,
                    onClick = { vm.playTrack(t) },
                    onEnqueue = { vm.enqueue(t) },
                )
            }
        }
    }
}
