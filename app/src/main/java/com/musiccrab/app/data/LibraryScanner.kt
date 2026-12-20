package com.musiccrab.app.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

object LibraryScanner {

    private val ALBUM_ART_URI = Uri.parse("content://media/external/audio/albumart")

    suspend fun scanTracks(context: Context): List<Track> = withContext(Dispatchers.IO) {
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.MIME_TYPE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
                add(MediaStore.Audio.Media.ALBUM_ARTIST)
            }
        }.toTypedArray()

        val tracks = mutableListOf<Track>()
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sort = "${MediaStore.Audio.Media.ARTIST} ASC, ${MediaStore.Audio.Media.ALBUM} ASC, ${MediaStore.Audio.Media.TRACK} ASC"

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sort,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val genreCol = cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
            val albArtCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ARTIST)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val dur = cursor.getLong(durCol)
                if (dur < 5_000L) continue

                val title = cursor.getString(titleCol)?.trim().orEmpty()
                val rawArtist = cursor.getString(artistCol)?.trim().orEmpty()
                val artist = if (rawArtist == "<unknown>") "" else rawArtist
                val albumArtist = if (albArtCol >= 0) cursor.getString(albArtCol)?.trim().orEmpty() else artist
                val rawAlbum = cursor.getString(albumCol)?.trim().orEmpty()
                val album = if (rawAlbum == "<unknown>") "" else rawAlbum
                val albumId = cursor.getLong(albumIdCol)
                val year = cursor.getInt(yearCol).takeIf { it in 1900..2100 }
                val rawTrack = cursor.getInt(trackCol)
                val trackNum = (rawTrack % 1000).takeIf { it > 0 }
                val genre = if (genreCol >= 0) cursor.getString(genreCol)?.trim().orEmpty() else ""
                val mime = cursor.getString(mimeCol).orEmpty().lowercase()
                val format = when {
                    mime.contains("opus") || mime.contains("ogg") -> "OPUS"
                    mime.contains("flac") -> "FLAC"
                    mime.contains("mp4") || mime.contains("aac") -> "M4A"
                    mime.contains("mpeg") -> "MP3"
                    mime.contains("wav") -> "WAV"
                    else -> "AUDIO"
                }

                val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                val artUri = if (albumId > 0) ContentUris.withAppendedId(ALBUM_ART_URI, albumId) else null

                tracks.add(
                    Track(
                        id = contentUri.toString(),
                        contentUri = contentUri,
                        title = title.ifBlank { "Bilinmeyen Parça" },
                        artist = artist,
                        albumArtist = albumArtist.ifBlank { artist },
                        album = album,
                        genre = genre,
                        year = year,
                        trackNum = trackNum,
                        durationMs = dur,
                        albumArtUri = artUri,
                        relatedArtists = extractRelatedArtists(artist, title, albumArtist),
                        styleTags = extractStyleTags(title, album, genre),
                        format = format,
                    )
                )
            }
        }
        tracks
    }

    suspend fun loadArtworkAndAccent(
        context: Context,
        artUri: Uri?,
        seed: String,
    ): Pair<Bitmap?, Color> = withContext(Dispatchers.IO) {
        if (artUri == null) return@withContext null to fallbackAccent(seed)
        val bitmap = try {
            context.contentResolver.openInputStream(artUri)?.use { input ->
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeStream(input, null, opts)
            }
        } catch (_: Exception) {
            null
        }
        val accent = bitmap?.let { extractVibrantAccent(it) } ?: fallbackAccent(seed)
        bitmap to accent
    }

    fun fallbackAccent(seed: String): Color {
        val palette = listOf(
            Color(0xFFFA2D48), // Apple Music coral-rose
            Color(0xFFFF6B4A),
            Color(0xFFBF5AF2),
            Color(0xFF5E98FF),
            Color(0xFF30D1B2),
            Color(0xFFFFB84D),
            Color(0xFFFF55A3),
            Color(0xFF7886FF),
        )
        return palette[abs(seed.hashCode()) % palette.size]
    }

    private fun extractVibrantAccent(bitmap: Bitmap): Color {
        val small = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        val bw = DoubleArray(12)
        val br = DoubleArray(12)
        val bg = DoubleArray(12)
        val bb = DoubleArray(12)

        for (y in 0 until small.height) {
            for (x in 0 until small.width) {
                val px = small.getPixel(x, y)
                val r = ((px shr 16) and 0xFF) / 255.0
                val g = ((px shr 8) and 0xFF) / 255.0
                val b = (px and 0xFF) / 255.0
                val max = maxOf(r, g, b)
                val min = minOf(r, g, b)
                val delta = max - min
                if (delta < 0.12 || max < 0.22 || min > 0.85) continue
                val sat = delta / max
                val lum = 0.5 * (max + min)
                val w = sat * sat * (0.35 + 0.65 * (1.0 - (abs(lum - 0.55) * 2.0).coerceAtMost(1.0)))
                val hue = when (max) {
                    r -> ((g - b) / delta).mod(6.0)
                    g -> (b - r) / delta + 2.0
                    else -> (r - g) / delta + 4.0
                } * 60.0
                val idx = (hue / 30.0).toInt().coerceIn(0, 11)
                bw[idx] += w
                br[idx] += r * 255.0 * w
                bg[idx] += g * 255.0 * w
                bb[idx] += b * 255.0 * w
            }
        }
        var bestIdx = -1
        var bestW = 0.0
        for (i in 0..11) {
            if (bw[i] > bestW) {
                bestW = bw[i]
                bestIdx = i
            }
        }
        if (bestIdx < 0) return Color(0xFFFA2D48)
        val r = br[bestIdx] / bestW
        val g = bg[bestIdx] / bestW
        val b = bb[bestIdx] / bestW
        val maxc = maxOf(r, g, b, 1.0)
        val lift = if (maxc < 190.0) 215.0 / maxc else 1.0
        return Color(
            red = (r * lift).coerceIn(0.0, 255.0).toInt(),
            green = (g * lift).coerceIn(0.0, 255.0).toInt(),
            blue = (b * lift).coerceIn(0.0, 255.0).toInt(),
        )
    }

    private fun extractRelatedArtists(artist: String, title: String, albumArtist: String): List<String> {
        val set = mutableSetOf<String>()
        fun addClean(s: String) {
            val t = s.trim { !it.isLetterOrDigit() && !it.isWhitespace() }.trim().lowercase()
            if (t.length >= 2) set.add(t)
        }
        listOf(artist, albumArtist).forEach { src ->
            src.split(",", ";", "&", " feat. ", " ft. ", " x ").forEach(::addClean)
        }
        val low = title.lowercase()
        listOf("feat.", "ft.", "featuring ").forEach { m ->
            val idx = low.indexOf(m)
            if (idx >= 0) {
                low.substring(idx + m.length)
                    .substringBefore(')')
                    .substringBefore(']')
                    .substringBefore('-')
                    .split(",", "&")
                    .forEach(::addClean)
            }
        }
        return set.toList().sorted()
    }

    private fun extractStyleTags(title: String, album: String, genre: String): List<String> {
        val combined = "$title $album $genre".lowercase()
        val pairs = listOf(
            "live" to "canlı",
            "canlı" to "canlı",
            "akustik" to "akustik",
            "acoustic" to "akustik",
            "remix" to "remix",
            "instrumental" to "enstrümantal",
            "enstrümantal" to "enstrümantal",
            "extended" to "extended",
            "remaster" to "remaster",
            "saygı" to "saygı",
            "soundtrack" to "film-dizi",
            "müzikleri" to "film-dizi",
            "ost" to "film-dizi",
        )
        return pairs.filter { combined.contains(it.first) }.map { it.second }.distinct()
    }
}
