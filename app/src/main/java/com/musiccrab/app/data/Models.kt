package com.musiccrab.app.data

import android.net.Uri

data class Track(
    val id: String,
    val contentUri: Uri,
    val title: String,
    val artist: String,
    val albumArtist: String,
    val album: String,
    val genre: String,
    val year: Int?,
    val trackNum: Int?,
    val durationMs: Long,
    val albumArtUri: Uri?,
    val relatedArtists: List<String> = emptyList(),
    val styleTags: List<String> = emptyList(),
    val format: String = "AUDIO",
) {
    val displayArtist: String
        get() = artist.ifBlank { albumArtist.ifBlank { "Bilinmeyen Sanatçı" } }

    val primaryArtist: String
        get() = albumArtist.ifBlank { displayArtist }

    val displayAlbum: String
        get() = album.ifBlank { "Tekliler" }

    val durationSecs: Double
        get() = durationMs / 1000.0

    fun isSameArtist(other: Track): Boolean {
        val a = primaryArtist.lowercase()
        val b = other.primaryArtist.lowercase()
        if (a.isNotEmpty() && a == b) return true
        val da = displayArtist.lowercase()
        val db = other.displayArtist.lowercase()
        return da.isNotEmpty() && da == db
    }
}

data class AlbumSummary(
    val name: String,
    val artist: String,
    val year: Int?,
    val albumArtUri: Uri?,
    val tracks: List<Track>,
    val totalDurationMs: Long,
)

data class ArtistSummary(
    val name: String,
    val albumCount: Int,
    val tracks: List<Track>,
    val totalDurationMs: Long,
)

data class TrackStats(
    var playCount: Int = 0,
    var completeCount: Int = 0,
    var skipCount: Int = 0,
    var earlySkipCount: Int = 0,
    var totalListenSecs: Double = 0.0,
    var lastPlayedTs: Long = 0L,
    var lastSkippedTs: Long = 0L,
    var liked: Boolean = false,
    var disliked: Boolean = false,
    var hourlyHist: IntArray = IntArray(24),
) {
    fun completionRatio(): Double {
        val total = (completeCount + skipCount).toDouble()
        return (completeCount.toDouble() + 1.0) / (total + 2.0)
    }
}

data class ListeningProfile(
    val tracks: MutableMap<String, TrackStats> = mutableMapOf(),
    val artistAffinity: MutableMap<String, Double> = mutableMapOf(),
    val genreAffinity: MutableMap<String, Double> = mutableMapOf(),
    val coPlays: MutableMap<String, MutableMap<String, Int>> = mutableMapOf(),
    val recentHistory: MutableList<String> = mutableListOf(),
    var totalListens: Long = 0L,
    var autoplay: Boolean = true,
    var shuffle: Boolean = false,
    var repeatMode: RepeatMode = RepeatMode.OFF,
)

sealed class QueueSource {
    data object User : QueueSource()
    data object Album : QueueSource()
    data class Autoplay(val reason: String) : QueueSource()
    data class Station(val reason: String) : QueueSource()

    fun badge(): Pair<String, String?> = when (this) {
        is User -> "Sıra" to null
        is Album -> "Albüm" to null
        is Autoplay -> "Oto" to reason
        is Station -> "Radyo" to reason
    }

    val isAuto: Boolean get() = this is Autoplay
}

data class QueueEntry(
    val track: Track,
    val source: QueueSource,
)

data class HomeShelf(
    val title: String,
    val subtitle: String,
    val items: List<Pair<Track, String>>,
)

enum class RepeatMode(val label: String) {
    OFF("Kapalı"),
    ALL("Tümü"),
    ONE("Tek"),
    ;

    fun cycle(): RepeatMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

enum class NavTab(val label: String) {
    HOME("Ana Sayfa"),
    ALBUMS("Albümler"),
    ARTISTS("Sanatçılar"),
    SONGS("Şarkılar"),
    QUEUE("Sıradakiler"),
    SEARCH("Ara"),
}

enum class SortOrder(val label: String) {
    ARTIST_ALBUM("Sanatçı/Albüm"),
    TITLE("Başlık"),
    YEAR_DESC("Yıl ↓"),
    MOST_PLAYED("En Çok Çalınan"),
    AFFINITY("Sana Göre"),
    ;

    fun cycle(): SortOrder = entries[(ordinal + 1) % entries.size]
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val total = ms / 1000L
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return if (h > 0L) {
        "%d:%02d:%02d".format(h, m, s)
    } else {
        "%d:%02d".format(m, s)
    }
}
