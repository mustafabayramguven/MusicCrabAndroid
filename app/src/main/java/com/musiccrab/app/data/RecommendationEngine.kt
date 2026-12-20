package com.musiccrab.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import kotlin.math.exp
import kotlin.math.pow
import kotlin.random.Random

/**
 * Port of MusicCrab desktop's multi-signal recommendation & autoplay algorithm.
 * Signals: Markov co-play transitions, feat./collaborator overlap, genre & style mood,
 * Gaussian year/duration proximity, Bayesian completion ratio, decaying early-skip penalty,
 * time-of-day affinity window, anti-fatigue cooldowns, and softmax exploration.
 */
object RecommendationEngine {

    private const val PROFILE_FILE = "profile.json"

    fun currentHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) % 24
    fun nowTs(): Long = System.currentTimeMillis() / 1000L

    fun loadProfile(context: Context): ListeningProfile {
        val file = File(context.filesDir, PROFILE_FILE)
        if (!file.exists()) return ListeningProfile()
        return try {
            val root = JSONObject(file.readText())
            val profile = ListeningProfile(
                totalListens = root.optLong("totalListens", 0L),
                autoplay = root.optBoolean("autoplay", true),
                shuffle = root.optBoolean("shuffle", false),
                repeatMode = runCatching {
                    RepeatMode.valueOf(root.optString("repeatMode", "OFF"))
                }.getOrDefault(RepeatMode.OFF),
            )
            root.optJSONObject("tracks")?.let { tracksObj ->
                tracksObj.keys().forEach { id ->
                    val o = tracksObj.getJSONObject(id)
                    val hist = IntArray(24)
                    o.optJSONArray("hourlyHist")?.let { arr ->
                        for (i in 0 until minOf(24, arr.length())) hist[i] = arr.optInt(i, 0)
                    }
                    profile.tracks[id] = TrackStats(
                        playCount = o.optInt("playCount", 0),
                        completeCount = o.optInt("completeCount", 0),
                        skipCount = o.optInt("skipCount", 0),
                        earlySkipCount = o.optInt("earlySkipCount", 0),
                        totalListenSecs = o.optDouble("totalListenSecs", 0.0),
                        lastPlayedTs = o.optLong("lastPlayedTs", 0L),
                        lastSkippedTs = o.optLong("lastSkippedTs", 0L),
                        liked = o.optBoolean("liked", false),
                        disliked = o.optBoolean("disliked", false),
                        hourlyHist = hist,
                    )
                }
            }
            root.optJSONObject("artistAffinity")?.let { obj ->
                obj.keys().forEach { k -> profile.artistAffinity[k] = obj.optDouble(k, 0.0) }
            }
            root.optJSONObject("genreAffinity")?.let { obj ->
                obj.keys().forEach { k -> profile.genreAffinity[k] = obj.optDouble(k, 0.0) }
            }
            root.optJSONObject("coPlays")?.let { obj ->
                obj.keys().forEach { from ->
                    val m = mutableMapOf<String, Int>()
                    val inner = obj.getJSONObject(from)
                    inner.keys().forEach { to -> m[to] = inner.optInt(to, 0) }
                    profile.coPlays[from] = m
                }
            }
            root.optJSONArray("recentHistory")?.let { arr ->
                for (i in 0 until arr.length()) profile.recentHistory.add(arr.optString(i))
            }
            profile
        } catch (_: Exception) {
            ListeningProfile()
        }
    }

    fun saveProfile(context: Context, profile: ListeningProfile) {
        try {
            val root = JSONObject().apply {
                put("totalListens", profile.totalListens)
                put("autoplay", profile.autoplay)
                put("shuffle", profile.shuffle)
                put("repeatMode", profile.repeatMode.name)

                val tObj = JSONObject()
                profile.tracks.forEach { (id, s) ->
                    tObj.put(id, JSONObject().apply {
                        put("playCount", s.playCount)
                        put("completeCount", s.completeCount)
                        put("skipCount", s.skipCount)
                        put("earlySkipCount", s.earlySkipCount)
                        put("totalListenSecs", s.totalListenSecs)
                        put("lastPlayedTs", s.lastPlayedTs)
                        put("lastSkippedTs", s.lastSkippedTs)
                        put("liked", s.liked)
                        put("disliked", s.disliked)
                        put("hourlyHist", JSONArray().apply { s.hourlyHist.forEach { put(it) } })
                    })
                }
                put("tracks", tObj)
                put("artistAffinity", JSONObject(profile.artistAffinity))
                put("genreAffinity", JSONObject(profile.genreAffinity))

                val cpObj = JSONObject()
                profile.coPlays.forEach { (from, map) -> cpObj.put(from, JSONObject(map)) }
                put("coPlays", cpObj)
                put("recentHistory", JSONArray(profile.recentHistory))
            }
            val tmp = File(context.filesDir, "$PROFILE_FILE.tmp")
            val dst = File(context.filesDir, PROFILE_FILE)
            tmp.writeText(root.toString())
            tmp.renameTo(dst)
        } catch (_: Exception) {
        }
    }

    fun recordPlayStart(profile: ListeningProfile, track: Track, hour: Int = currentHour(), ts: Long = nowTs()) {
        val st = profile.tracks.getOrPut(track.id) { TrackStats() }
        st.playCount++
        st.lastPlayedTs = ts
        st.hourlyHist[hour.mod(24)]++
        profile.totalListens++
        if (profile.recentHistory.lastOrNull() != track.id) {
            profile.recentHistory.add(track.id)
            while (profile.recentHistory.size > 60) profile.recentHistory.removeAt(0)
        }
    }

    fun recordPlayComplete(profile: ListeningProfile, track: Track, prevTrackId: String?, listenedSecs: Double) {
        val st = profile.tracks.getOrPut(track.id) { TrackStats() }
        st.completeCount++
        st.totalListenSecs += listenedSecs.coerceAtLeast(0.0)
        bump(profile.artistAffinity, track.primaryArtist, 0.28)
        if (track.genre.isNotEmpty()) bump(profile.genreAffinity, track.genre, 0.20)
        if (!prevTrackId.isNullOrEmpty() && prevTrackId != track.id) {
            val edges = profile.coPlays.getOrPut(prevTrackId) { mutableMapOf() }
            edges[track.id] = (edges[track.id] ?: 0) + 1
        }
    }

    fun recordSkip(profile: ListeningProfile, track: Track, listenedSecs: Double, ts: Long = nowTs()) {
        val dur = track.durationSecs.coerceAtLeast(1.0)
        val progress = (listenedSecs / dur).coerceIn(0.0, 1.0)
        val isEarly = listenedSecs < 25.0 || progress < 0.25
        val st = profile.tracks.getOrPut(track.id) { TrackStats() }
        st.skipCount++
        st.totalListenSecs += listenedSecs.coerceAtLeast(0.0)
        st.lastSkippedTs = ts
        if (isEarly) {
            st.earlySkipCount++
            bump(profile.artistAffinity, track.primaryArtist, -0.10)
            if (track.genre.isNotEmpty()) bump(profile.genreAffinity, track.genre, -0.05)
        }
    }

    fun toggleLike(profile: ListeningProfile, track: Track): Boolean {
        val st = profile.tracks.getOrPut(track.id) { TrackStats() }
        val liked = !st.liked
        st.liked = liked
        if (liked) {
            st.disliked = false
            bump(profile.artistAffinity, track.primaryArtist, 0.85)
            if (track.genre.isNotEmpty()) bump(profile.genreAffinity, track.genre, 0.50)
        } else {
            bump(profile.artistAffinity, track.primaryArtist, -0.50)
            if (track.genre.isNotEmpty()) bump(profile.genreAffinity, track.genre, -0.25)
        }
        return liked
    }

    fun toggleDislike(profile: ListeningProfile, track: Track): Boolean {
        val st = profile.tracks.getOrPut(track.id) { TrackStats() }
        val disliked = !st.disliked
        st.disliked = disliked
        if (disliked) {
            st.liked = false
            bump(profile.artistAffinity, track.primaryArtist, -0.95)
            if (track.genre.isNotEmpty()) bump(profile.genreAffinity, track.genre, -0.45)
        }
        return disliked
    }

    private fun bump(map: MutableMap<String, Double>, key: String, delta: Double) {
        val k = key.trim().lowercase()
        if (k.isEmpty()) return
        map[k] = ((map[k] ?: 0.0) + delta).coerceIn(-4.0, 6.0)
    }

    fun scoreCandidate(
        candidate: Track,
        seed: Track?,
        profile: ListeningProfile,
        recentIds: List<String>,
        recentArtists: List<String>,
        hour: Int,
        ts: Long,
    ): Pair<Double, String> {
        val st = profile.tracks[candidate.id]
        if (st?.disliked == true) return -1000.0 to "Beğenilmedi"

        var score = 0.0
        var bestContrib = 0.0
        var bestReason = "Yeni keşif"

        fun consider(contrib: Double, label: String) {
            score += contrib
            if (contrib > bestContrib) {
                bestContrib = contrib
                bestReason = label
            }
        }

        if (seed != null) {
            val coPlay = profile.coPlays[seed.id]?.get(candidate.id) ?: 0
            if (coPlay > 0) consider((1.8 + coPlay * 0.75).coerceAtMost(4.2), "Birlikte dinledin")

            if (seed.relatedArtists.isNotEmpty() && candidate.relatedArtists.isNotEmpty() && !seed.isSameArtist(candidate)) {
                val shared = seed.relatedArtists.count { candidate.relatedArtists.contains(it) }
                if (shared > 0) consider((shared * 1.5).coerceAtMost(2.6), "Benzer sanatçı / feat")
            }

            if (seed.isSameArtist(candidate)) consider(1.35, "Aynı sanatçı")

            if (seed.genre.isNotEmpty() && candidate.genre.equals(seed.genre, ignoreCase = true)) {
                consider(2.0, "Tür uyumu")
            }

            if (seed.styleTags.isNotEmpty() && candidate.styleTags.isNotEmpty()) {
                val sharedStyle = seed.styleTags.count { candidate.styleTags.contains(it) }
                if (sharedStyle > 0) consider((sharedStyle * 0.95).coerceAtMost(1.9), "Aynı ruh hali")
            }

            if (seed.year != null && candidate.year != null) {
                val dy = (seed.year - candidate.year).toDouble()
                val era = 1.25 * exp(-(dy * dy) / (2.0 * 36.0))
                if (era > 0.35) consider(era, "Dönem uyumu")
            }

            if (seed.durationSecs > 10.0 && candidate.durationSecs > 10.0) {
                val dd = seed.durationSecs - candidate.durationSecs
                score += 0.45 * exp(-(dd * dd) / (2.0 * 8100.0))
            }
        }

        if (st != null) {
            if (st.liked) consider(3.1, "Beğenilen parça")
            val compDelta = (st.completionRatio() - 0.5) * 2.2
            if (compDelta > 0.25) consider(compDelta, "Tam dinlediğin") else score += compDelta

            if (st.earlySkipCount > 0) {
                val ageDays = ((ts - st.lastSkippedTs).coerceAtLeast(0)) / 86400.0
                val decay = 0.5.pow(ageDays / 3.0)
                score -= (st.earlySkipCount * 1.1).coerceAtMost(4.2) * decay
            }

            val todHits = hourlyWindowHits(st.hourlyHist, hour)
            if (todHits > 0) {
                val totalH = st.hourlyHist.sum().coerceAtLeast(1)
                val todScore = (todHits.toDouble() / totalH * 1.45).coerceAtMost(1.45) *
                    (1.0 + todHits.coerceAtMost(4) * 0.15)
                consider(todScore, "Bu saatte favori")
            }

            if (st.lastPlayedTs > 0 && (st.liked || st.completeCount >= 2)) {
                val days = ((ts - st.lastPlayedTs).coerceAtLeast(0)) / 86400.0
                if (days > 7.0) {
                    val rediscover = ((days - 7.0) / 30.0).coerceAtMost(1.0) * 1.35 + 0.35
                    consider(rediscover, "Yeniden keşif")
                }
            }
        } else {
            score += 0.35
        }

        profile.artistAffinity[candidate.primaryArtist.lowercase()]?.let { aff ->
            val c = aff.coerceIn(-2.5, 3.5) * 0.72
            if (c > 0.6) consider(c, "Sevdiğin sanatçı") else score += c
        }
        if (candidate.genre.isNotEmpty()) {
            profile.genreAffinity[candidate.genre.lowercase()]?.let { gaf ->
                val c = gaf.coerceIn(-1.8, 3.0) * 0.50
                if (c > 0.45) consider(c, "Sevdiğin tür") else score += c
            }
        }

        val revIdx = recentIds.asReversed().indexOf(candidate.id)
        if (revIdx >= 0) {
            score -= when (revIdx) {
                in 0..3 -> 14.0
                in 4..8 -> 8.5
                in 9..17 -> 4.2
                else -> 1.2
            }
        }

        val candArtistLow = candidate.primaryArtist.lowercase()
        recentArtists.asReversed().take(4).forEachIndexed { i, ra ->
            if (ra == candArtistLow) {
                score -= when (i) {
                    0 -> 3.8
                    1 -> 2.4
                    2 -> 1.3
                    else -> 0.6
                }
            }
        }

        return score to bestReason
    }

    private fun hourlyWindowHits(hist: IntArray, hour: Int): Int {
        var sum = 0
        for (offset in -2..2) sum += hist[(hour + offset).mod(24)]
        return sum
    }

    fun pickNextAutoplay(
        tracks: List<Track>,
        seed: Track?,
        profile: ListeningProfile,
        excludeIds: Set<String>,
        recentOverrideIds: List<String>,
        hour: Int = currentHour(),
        ts: Long = nowTs(),
    ): Pair<Track, String>? {
        if (tracks.isEmpty()) return null
        val recentIds = profile.recentHistory.toMutableList()
        recentOverrideIds.forEach { if (recentIds.lastOrNull() != it) recentIds.add(it) }

        val byId = tracks.associateBy { it.id }
        val recentArtists = recentIds.takeLast(6).mapNotNull { byId[it]?.primaryArtist?.lowercase() }.toMutableList()
        seed?.let {
            val sa = it.primaryArtist.lowercase()
            if (recentArtists.lastOrNull() != sa) recentArtists.add(sa)
        }

        val pool = if (tracks.size <= 1600) {
            tracks.filter { it.id !in excludeIds && it.id != seed?.id }
        } else {
            val priority = tracks.filter { t ->
                t.id !in excludeIds && t.id != seed?.id && (
                    profile.tracks[t.id]?.let { it.liked || it.completeCount > 0 } == true ||
                        (seed != null && (
                            (seed.genre.isNotEmpty() && seed.genre.equals(t.genre, true)) ||
                                seed.isSameArtist(t) ||
                                profile.coPlays[seed.id]?.containsKey(t.id) == true
                            ))
                    )
            }.toMutableList()
            val seen = priority.mapTo(mutableSetOf()) { it.id }
            repeat(minOf(450, tracks.size)) {
                val cand = tracks[Random.nextInt(tracks.size)]
                if (cand.id !in excludeIds && cand.id != seed?.id && seen.add(cand.id)) {
                    priority.add(cand)
                }
            }
            priority
        }

        val scored = pool.mapNotNull { t ->
            val (s, r) = scoreCandidate(t, seed, profile, recentIds, recentArtists, hour, ts)
            if (s > -500.0) Triple(t, s, r) else null
        }.sortedByDescending { it.second }

        if (scored.isEmpty()) return null
        val top = scored.take(14)
        val maxS = top[0].second
        val weights = top.map { exp((it.second - maxS) / 1.25) }
        var pick = Random.nextDouble() * weights.sum().coerceAtLeast(1e-9)
        top.forEachIndexed { i, item ->
            pick -= weights[i]
            if (pick <= 0.0) return item.first to item.third
        }
        return top[0].first to top[0].third
    }

    fun buildStation(
        tracks: List<Track>,
        seed: Track,
        profile: ListeningProfile,
        count: Int = 20,
    ): List<QueueEntry> {
        val out = mutableListOf<QueueEntry>()
        val exclude = mutableSetOf(seed.id)
        val virtualRecent = mutableListOf(seed.id)
        var current = seed
        val hour = currentHour()
        val ts = nowTs()

        repeat(count) {
            val next = pickNextAutoplay(tracks, current, profile, exclude, virtualRecent, hour, ts) ?: return out
            exclude.add(next.first.id)
            virtualRecent.add(next.first.id)
            out.add(QueueEntry(next.first, QueueSource.Station(next.second)))
            current = next.first
        }
        return out
    }

    fun timeMoodLabel(hour: Int): Pair<String, String> = when (hour) {
        in 6..10 -> "Sabah Enerjisi" to "Güne başlarken dinamik seçimler"
        in 11..16 -> "Öğle Akışı" to "Odak ve ritmi dengeli tutan seçki"
        in 17..21 -> "Akşamüstü Havası" to "Günün yorgunluğunu atan parçalar"
        else -> "Gece Modu" to "Geç saatlere yakışan sakin akış"
    }

    fun buildHomeShelves(
        tracks: List<Track>,
        profile: ListeningProfile,
        hour: Int = currentHour(),
        ts: Long = nowTs(),
    ): List<HomeShelf> {
        if (tracks.isEmpty()) return emptyList()
        val shelves = mutableListOf<HomeShelf>()

        // 1. Sana Özel
        val personal = tracks.mapNotNull { t ->
            val (s, r) = scoreCandidate(t, null, profile, emptyList(), emptyList(), hour, ts)
            if (s > -500.0) Triple(t, s, r) else null
        }.sortedByDescending { it.second }

        val forYou = mutableListOf<Pair<Track, String>>()
        val usedArtists = mutableSetOf<String>()
        for ((t, _, r) in personal) {
            if (usedArtists.size < 12 && !usedArtists.add(t.primaryArtist.lowercase()) && personal.size > 20) continue
            forYou.add(t to r)
            if (forYou.size >= 12) break
        }
        if (forYou.isNotEmpty()) {
            shelves.add(HomeShelf("Sana Özel", "Beğeni, tamamlama ve çeşitlilikle derlendi", forYou))
        }

        // 2. Time-of-day mood
        val (moodTitle, moodSub) = timeMoodLabel(hour)
        val mood = tracks.mapNotNull { t ->
            val st = profile.tracks[t.id]
            if (st?.disliked == true) return@mapNotNull null
            val tod = st?.let { hourlyWindowHits(it.hourlyHist, hour) } ?: 0
            val score = if (tod > 0) tod * 2.0 + st!!.completionRatio()
            else ((t.id.hashCode().toLong() xor (hour * 2654435761L)).mod(1000L)) / 1000.0
            Triple(t, score, if (tod > 0) "Bu saatte sık dinlendi" else "Saat önerisi")
        }.sortedByDescending { it.second }.take(12).map { it.first to it.third }
        shelves.add(HomeShelf(moodTitle, moodSub, mood))

        // 3. Yeniden Keşfet / Keşfet
        val rediscover = tracks.mapNotNull { t ->
            val st = profile.tracks[t.id] ?: return@mapNotNull null
            if (!st.disliked && (st.liked || st.completeCount >= 1)) {
                Triple(t, ts - st.lastPlayedTs, "Özlenen parça")
            } else null
        }.sortedByDescending { it.second }.take(12).map { it.first to it.third }

        if (rediscover.size >= 4) {
            shelves.add(HomeShelf("Yeniden Keşfet", "Sevip bir süredir dinlemediklerin", rediscover))
        } else {
            val seenAlb = mutableSetOf<String>()
            val picks = tracks.sortedBy { it.id.hashCode() xor 0x5A5A }.filter {
                seenAlb.add("${it.primaryArtist.lowercase()}|${it.displayAlbum.lowercase()}")
            }.take(12).map { it to "Kütüphaneden keşif" }
            shelves.add(HomeShelf("Keşfet", "Kütüphanendeki farklı albümlerden seçkiler", picks))
        }

        // 4. Ağır Rotasyon
        val heavy = tracks.mapNotNull { t ->
            val st = profile.tracks[t.id] ?: return@mapNotNull null
            if (st.disliked || st.playCount == 0) return@mapNotNull null
            val eng = st.completeCount * 2 + st.playCount + if (st.liked) 4 else 0
            Triple(t, eng, "${st.playCount} kez dinlendi")
        }.sortedByDescending { it.second }.take(12).map { it.first to it.third }
        if (heavy.isNotEmpty()) {
            shelves.add(HomeShelf("Ağır Rotasyon", "En sık döndüğün parçalar", heavy))
        }

        return shelves
    }
}
