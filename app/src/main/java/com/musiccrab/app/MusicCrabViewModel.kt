package com.musiccrab.app

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.musiccrab.app.data.AlbumSummary
import com.musiccrab.app.data.ArtistSummary
import com.musiccrab.app.data.HomeShelf
import com.musiccrab.app.data.LibraryScanner
import com.musiccrab.app.data.ListeningProfile
import com.musiccrab.app.data.NavTab
import com.musiccrab.app.data.QueueEntry
import com.musiccrab.app.data.QueueSource
import com.musiccrab.app.data.RecommendationEngine
import com.musiccrab.app.data.RepeatMode
import com.musiccrab.app.data.SortOrder
import com.musiccrab.app.data.Track
import com.musiccrab.app.playback.MusicPlaybackService
import com.musiccrab.app.ui.theme.CrabColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MusicCrabViewModel(app: Application) : AndroidViewModel(app) {

    var profile by mutableStateOf(RecommendationEngine.loadProfile(app))
        private set

    var tracks by mutableStateOf<List<Track>>(emptyList())
        private set
    var albums by mutableStateOf<List<AlbumSummary>>(emptyList())
        private set
    var artists by mutableStateOf<List<ArtistSummary>>(emptyList())
        private set
    var homeShelves by mutableStateOf<List<HomeShelf>>(emptyList())
        private set
    var sortedSongs by mutableStateOf<List<Track>>(emptyList())
        private set

    var currentTrack by mutableStateOf<Track?>(null)
        private set
    var currentSource by mutableStateOf<QueueSource>(QueueSource.User)
        private set
    var currentArtwork by mutableStateOf<Bitmap?>(null)
        private set
    var accentColor by mutableStateOf(CrabColors.DefaultAccent)
        private set

    var queue by mutableStateOf<List<QueueEntry>>(emptyList())
        private set
    private val historyStack = ArrayDeque<Track>()
    private var lastCompletedId: String? = null

    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set

    var currentTab by mutableStateOf(NavTab.HOME)
    var selectedAlbum by mutableStateOf<AlbumSummary?>(null)
    var selectedArtist by mutableStateOf<ArtistSummary?>(null)
    var showNowPlaying by mutableStateOf(false)
    var searchQuery by mutableStateOf("")
    var sortOrder by mutableStateOf(SortOrder.ARTIST_ALBUM)
    var scanning by mutableStateOf(false)
        private set
    var toast by mutableStateOf<String?>(null)
        private set

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    init {
        connectPlayer()
        viewModelScope.launch {
            while (true) {
                controller?.let { c ->
                    positionMs = c.currentPosition.coerceAtLeast(0L)
                    if (c.duration > 0L) durationMs = c.duration
                    isPlaying = c.isPlaying
                }
                delay(250L)
            }
        }
    }

    private fun connectPlayer() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, MusicPlaybackService::class.java))
        controllerFuture = MediaController.Builder(ctx, token).buildAsync().also { future ->
            future.addListener({
                val ctrl = runCatching { future.get() }.getOrNull() ?: return@addListener
                controller = ctrl
                ctrl.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            onTrackEnded()
                        }
                    }
                })
            }, ContextCompat.getMainExecutor(ctx))
        }
    }

    fun scanLibrary() {
        viewModelScope.launch {
            scanning = true
            val found = LibraryScanner.scanTracks(getApplication())
            tracks = found
            rebuildIndices()
            scanning = false
            showToast(if (found.isEmpty()) "Ses dosyası bulunamadı" else "${found.size} parça hazır")
        }
    }

    private fun rebuildIndices() {
        albums = tracks
            .groupBy { "${it.primaryArtist.lowercase()}|${it.displayAlbum.lowercase()}" }
            .values
            .map { list ->
                val ordered = list.sortedWith(compareBy({ it.trackNum ?: 999 }, { it.title.lowercase() }))
                AlbumSummary(
                    name = ordered.first().displayAlbum,
                    artist = ordered.first().primaryArtist,
                    year = ordered.firstNotNullOfOrNull { it.year },
                    albumArtUri = ordered.firstNotNullOfOrNull { it.albumArtUri },
                    tracks = ordered,
                    totalDurationMs = ordered.sumOf { it.durationMs },
                )
            }
            .sortedWith(compareBy({ it.artist.lowercase() }, { -(it.year ?: 0) }, { it.name.lowercase() }))

        artists = tracks
            .groupBy { it.primaryArtist.lowercase() }
            .values
            .map { list ->
                ArtistSummary(
                    name = list.first().primaryArtist,
                    albumCount = list.map { it.displayAlbum.lowercase() }.distinct().size,
                    tracks = list,
                    totalDurationMs = list.sumOf { it.durationMs },
                )
            }
            .sortedBy { it.name.lowercase() }

        rebuildSortedSongs()
        homeShelves = RecommendationEngine.buildHomeShelves(tracks, profile)
    }

    fun rebuildSortedSongs() {
        val hour = RecommendationEngine.currentHour()
        val ts = RecommendationEngine.nowTs()
        sortedSongs = when (sortOrder) {
            SortOrder.ARTIST_ALBUM -> tracks
            SortOrder.TITLE -> tracks.sortedBy { it.title.lowercase() }
            SortOrder.YEAR_DESC -> tracks.sortedWith(compareByDescending<Track> { it.year ?: 0 }.thenBy { it.title.lowercase() })
            SortOrder.MOST_PLAYED -> tracks.sortedByDescending { profile.tracks[it.id]?.playCount ?: 0 }
            SortOrder.AFFINITY -> tracks.sortedByDescending {
                RecommendationEngine.scoreCandidate(it, null, profile, emptyList(), emptyList(), hour, ts).first
            }
        }
    }

    fun cycleSort() {
        sortOrder = sortOrder.cycle()
        rebuildSortedSongs()
        showToast("Sıralama: ${sortOrder.label}")
    }

    fun playTrack(track: Track, source: QueueSource = QueueSource.User, pushHistory: Boolean = true) {
        if (pushHistory) {
            currentTrack?.takeIf { it.id != track.id }?.let {
                historyStack.addLast(it)
                while (historyStack.size > 100) historyStack.removeFirst()
            }
        }
        currentTrack = track
        currentSource = source
        positionMs = 0L
        durationMs = track.durationMs
        RecommendationEngine.recordPlayStart(profile, track)
        persistProfile()

        val mediaItem = MediaItem.Builder()
            .setUri(track.contentUri)
            .setMediaId(track.id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.displayArtist)
                    .setAlbumTitle(track.displayAlbum)
                    .setArtworkUri(track.albumArtUri)
                    .build()
            )
            .build()

        controller?.run {
            setMediaItem(mediaItem)
            prepare()
            play()
        }

        viewModelScope.launch {
            val (bmp, accent) = LibraryScanner.loadArtworkAndAccent(
                getApplication(),
                track.albumArtUri,
                "${track.primaryArtist}|${track.displayAlbum}",
            )
            if (currentTrack?.id == track.id) {
                currentArtwork = bmp
                accentColor = accent
            }
        }
        replenishAutoplay()
    }

    fun playAlbumFrom(album: AlbumSummary, startIdx: Int = 0) {
        val t = album.tracks.getOrNull(startIdx) ?: return
        queue = album.tracks.drop(startIdx + 1).map { QueueEntry(it, QueueSource.Album) }
        playTrack(t, QueueSource.Album)
    }

    fun playArtistFrom(artist: ArtistSummary, startIdx: Int = 0) {
        val t = artist.tracks.getOrNull(startIdx) ?: return
        queue = artist.tracks.drop(startIdx + 1).map { QueueEntry(it, QueueSource.Album) }
        playTrack(t, QueueSource.Album)
    }

    fun playShelfItem(shelf: HomeShelf, index: Int) {
        val (track, reason) = shelf.items.getOrNull(index) ?: return
        queue = shelf.items.drop(index + 1).map { (t, r) -> QueueEntry(t, QueueSource.Station(r)) }
        playTrack(track, QueueSource.Station(reason))
    }

    fun startStationFrom(track: Track) {
        queue = RecommendationEngine.buildStation(tracks, track, profile, 20)
        playTrack(track, QueueSource.Station("İstasyon başlangıcı"))
        showToast("Radyo başlatıldı: ${track.title}")
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (currentTrack == null) {
            tracks.firstOrNull()?.let { playTrack(it) }
            return
        }
        if (c.isPlaying) c.pause() else c.play()
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms.coerceAtLeast(0L))
        positionMs = ms.coerceAtLeast(0L)
    }

    private fun onTrackEnded() {
        currentTrack?.let { cur ->
            RecommendationEngine.recordPlayComplete(
                profile,
                cur,
                lastCompletedId,
                (durationMs.coerceAtLeast(positionMs)) / 1000.0,
            )
            lastCompletedId = cur.id
            persistProfile()
        }
        skipNext(manual = false)
    }

    fun skipNext(manual: Boolean = true) {
        if (manual) {
            currentTrack?.let { cur ->
                RecommendationEngine.recordSkip(profile, cur, positionMs / 1000.0)
                persistProfile()
            }
        }
        if (!manual && profile.repeatMode == RepeatMode.ONE) {
            currentTrack?.let { playTrack(it, currentSource, pushHistory = false) }
            return
        }
        if (queue.isNotEmpty()) {
            val idx = if (profile.shuffle && queue.none { it.source is QueueSource.User }) {
                (queue.indices).random()
            } else 0
            val next = queue[idx]
            queue = queue.toMutableList().apply { removeAt(idx) }
            playTrack(next.track, next.source)
            return
        }
        if (profile.autoplay) {
            val exclude = currentTrack?.let { setOf(it.id) } ?: emptySet()
            RecommendationEngine.pickNextAutoplay(tracks, currentTrack, profile, exclude, emptyList())?.let { (t, r) ->
                playTrack(t, QueueSource.Autoplay(r))
                return
            }
        }
        if (profile.repeatMode == RepeatMode.ALL && tracks.isNotEmpty()) {
            val curI = tracks.indexOfFirst { it.id == currentTrack?.id }
            playTrack(tracks[(curI + 1) % tracks.size], QueueSource.Album)
        }
    }

    fun skipPrev() {
        if (positionMs > 4_000L) {
            seekTo(0L)
            return
        }
        val prev = historyStack.removeLastOrNull()
        if (prev != null) {
            playTrack(prev, QueueSource.User, pushHistory = false)
        } else {
            seekTo(0L)
        }
    }

    fun toggleShuffle() {
        profile.shuffle = !profile.shuffle
        persistProfile()
        showToast(if (profile.shuffle) "Karışık: Açık" else "Karışık: Kapalı")
    }

    fun cycleRepeat() {
        profile.repeatMode = profile.repeatMode.cycle()
        persistProfile()
        showToast("Tekrar: ${profile.repeatMode.label}")
    }

    fun toggleAutoplay() {
        profile.autoplay = !profile.autoplay
        if (profile.autoplay) {
            replenishAutoplay()
            showToast("Otomatik çalma: Açık (∞)")
        } else {
            queue = queue.filterNot { it.source.isAuto }
            showToast("Otomatik çalma: Kapalı")
        }
        persistProfile()
    }

    fun toggleLike(track: Track) {
        val liked = RecommendationEngine.toggleLike(profile, track)
        persistProfile()
        homeShelves = RecommendationEngine.buildHomeShelves(tracks, profile)
        showToast(if (liked) "Favorilere eklendi" else "Favorilerden çıkarıldı")
    }

    fun toggleDislike(track: Track) {
        val disliked = RecommendationEngine.toggleDislike(profile, track)
        persistProfile()
        if (disliked) {
            queue = queue.filterNot { it.track.id == track.id }
            showToast("Daha az önerilecek: ${track.title}")
            if (currentTrack?.id == track.id) skipNext(manual = true)
        }
        homeShelves = RecommendationEngine.buildHomeShelves(tracks, profile)
    }

    fun enqueue(track: Track) {
        val mut = queue.toMutableList()
        val pos = mut.indexOfFirst { it.source.isAuto }.takeIf { it >= 0 } ?: mut.size
        mut.add(pos, QueueEntry(track, QueueSource.User))
        queue = mut
        showToast("Sıraya eklendi: ${track.title}")
    }

    fun removeFromQueue(index: Int) {
        if (index !in queue.indices) return
        queue = queue.toMutableList().apply { removeAt(index) }
        replenishAutoplay()
    }

    fun clearQueue() {
        queue = emptyList()
        replenishAutoplay()
        showToast("Sıra temizlendi")
    }

    fun isLiked(track: Track): Boolean = profile.tracks[track.id]?.liked == true

    private fun replenishAutoplay() {
        if (!profile.autoplay || tracks.size < 2) return
        val mut = queue.toMutableList()
        while (mut.size < 5) {
            val seed = mut.lastOrNull()?.track ?: currentTrack
            val exclude = buildSet {
                currentTrack?.id?.let(::add)
                mut.forEach { add(it.track.id) }
            }
            val next = RecommendationEngine.pickNextAutoplay(
                tracks,
                seed,
                profile,
                exclude,
                mut.map { it.track.id },
            ) ?: break
            mut.add(QueueEntry(next.first, QueueSource.Autoplay(next.second)))
        }
        queue = mut
    }

    fun filteredSearch(): List<Track> {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) return tracks.take(150)
        val terms = q.split(Regex("\\s+"))
        return tracks.filter { t ->
            val hay = "${t.title} ${t.artist} ${t.albumArtist} ${t.album} ${t.genre}".lowercase()
            terms.all { hay.contains(it) }
        }.take(250)
    }

    private fun persistProfile() {
        RecommendationEngine.saveProfile(getApplication(), profile)
    }

    private fun showToast(msg: String) {
        toast = msg
        viewModelScope.launch {
            delay(2600L)
            if (toast == msg) toast = null
        }
    }

    override fun onCleared() {
        persistProfile()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
