package com.personal.mixradio.data

import com.personal.mixradio.model.ScoredTrack
import com.personal.mixradio.model.TasteProfile
import com.personal.mixradio.model.Track
import com.personal.mixradio.model.UserMix
import com.personal.mixradio.model.VoteType
import kotlin.math.roundToInt
import kotlin.random.Random

class MixEngine {

    fun recordVote(profile: TasteProfile, track: Track, vote: VoteType) {
        val previous = profile.trackVotes[track.id] ?: VoteType.NONE
        if (previous != VoteType.NONE) {
            applyWeights(profile, track, deltaFor(previous) * -1.0)
        }
        profile.trackVotes[track.id] = vote
        applyWeights(profile, track, deltaFor(vote))

        val vid = track.youtubeVideoId
        if (!vid.isNullOrBlank()) {
            if (vote == VoteType.LOVE || vote == VoteType.THUMBS_UP) {
                profile.lovedVideoIds.remove(vid)
                profile.lovedVideoIds.add(0, vid)
                while (profile.lovedVideoIds.size > 20) {
                    profile.lovedVideoIds.removeAt(profile.lovedVideoIds.lastIndex)
                }
            } else if (vote == VoteType.THUMBS_DOWN) {
                profile.lovedVideoIds.remove(vid)
            }
        }
    }

    fun recordSkip(profile: TasteProfile, track: Track) {
        val currentArtist = profile.artistScores[track.artist] ?: 0.0
        profile.artistScores[track.artist] = currentArtist - 0.35
        val currentMood = profile.moodScores[track.mood] ?: 0.0
        profile.moodScores[track.mood] = currentMood - 0.15
    }

    fun buildQueue(
        mix: UserMix?,
        candidates: List<Track>,
        profile: TasteProfile,
        limit: Int = 35
    ): List<ScoredTrack> {
        val seeds = mix?.seedArtists?.map { it.lowercase() }?.toSet().orEmpty()
        val related = mix?.seedArtists.orEmpty()
            .flatMap { CatalogRepository.artistNeighbors[it].orEmpty() }
            .map { it.lowercase() }
            .toSet()

        val seedGenres = candidates.filter { it.artist.lowercase() in seeds }.map { it.genre }.toSet()
        val seedMoods = candidates.filter { it.artist.lowercase() in seeds }.map { it.mood }.toSet()

        val scored = candidates.mapNotNull { track ->
            val vote = profile.trackVotes[track.id] ?: VoteType.NONE
            if (vote == VoteType.THUMBS_DOWN) return@mapNotNull null

            val artistKey = track.artist.lowercase()
            var score = 1.0
            val reasons = mutableListOf<String>()

            if (seeds.isNotEmpty()) {
                if (artistKey in seeds || seeds.any { artistKey.contains(it) || it.contains(artistKey) }) {
                    score += 4.5
                    reasons += "Seed artist"
                } else if (artistKey in related) {
                    score += 2.7
                    reasons += "Similar artist"
                }
            } else {
                // Play Me mode favors tracks with live video IDs & learned taste
                if (!track.youtubeVideoId.isNullOrBlank()) {
                    score += 1.2
                }
            }

            if (track.genre in seedGenres) {
                score += 1.3
                if (reasons.isEmpty()) reasons += "Matches mix"
            }
            if (track.mood in seedMoods) {
                score += 0.9
            }

            val artistAffinity = profile.artistScores[track.artist] ?: 0.0
            val genreAffinity = profile.genreScores[track.genre] ?: 0.0
            val moodAffinity = profile.moodScores[track.mood] ?: 0.0

            score += artistAffinity * 0.95 + genreAffinity * 0.65 + moodAffinity * 0.45

            when (vote) {
                VoteType.LOVE -> {
                    score += 3.2
                    reasons += "Loved"
                }
                VoteType.THUMBS_UP -> {
                    score += 1.8
                    reasons += "Liked"
                }
                else -> Unit
            }

            val recentPenalty = if (track.id in profile.recentTrackIds.takeLast(8)) 3.2 else 0.0
            score -= recentPenalty

            // Light MixRadio-style discovery jitter
            score += Random.nextDouble(0.0, 0.85)

            if (score <= -2.5) return@mapNotNull null

            val matchPct = (55 + (score.coerceIn(0.0, 9.5) * 4.6)).roundToInt().coerceIn(50, 99)
            val reasonText = if (reasons.isNotEmpty()) reasons.first() else if (seeds.isEmpty()) "Play Me pick" else "Live radio"
            ScoredTrack(track = track, score = score, matchPercent = matchPct, reason = reasonText)
        }

        return scored.sortedByDescending { it.score }.take(limit)
    }

    private fun deltaFor(vote: VoteType): Double = when (vote) {
        VoteType.LOVE -> 3.0
        VoteType.THUMBS_UP -> 1.6
        VoteType.THUMBS_DOWN -> -2.8
        VoteType.NONE -> 0.0
    }

    private fun applyWeights(profile: TasteProfile, track: Track, delta: Double) {
        profile.artistScores[track.artist] = (profile.artistScores[track.artist] ?: 0.0) + delta
        profile.genreScores[track.genre] = (profile.genreScores[track.genre] ?: 0.0) + (delta * 0.65)
        profile.moodScores[track.mood] = (profile.moodScores[track.mood] ?: 0.0) + (delta * 0.45)
    }
}
