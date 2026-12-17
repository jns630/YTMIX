package com.personal.mixradio.model

enum class VoteType {
    NONE,
    THUMBS_UP,
    THUMBS_DOWN,
    LOVE
}

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val genre: String,
    val mood: String,
    val year: Int = 2025,
    val youtubeVideoId: String? = null,
    val tileColorHex: Long = 0xFF00B4D8
)

data class ArtistResult(
    val name: String,
    val subtitle: String = "Artist",
    val browseId: String? = null
)

data class UserMix(
    val id: String,
    val name: String,
    val seedArtists: List<String>,
    val accentHex: Long = 0xFF00B4D8,
    val createdAt: Long = System.currentTimeMillis()
)

data class TasteProfile(
    val artistScores: MutableMap<String, Double> = mutableMapOf(),
    val genreScores: MutableMap<String, Double> = mutableMapOf(),
    val moodScores: MutableMap<String, Double> = mutableMapOf(),
    val trackVotes: MutableMap<String, VoteType> = mutableMapOf(),
    val recentTrackIds: MutableList<String> = mutableListOf(),
    val lovedVideoIds: MutableList<String> = mutableListOf()
)

data class ScoredTrack(
    val track: Track,
    val score: Double,
    val matchPercent: Int,
    val reason: String
)

enum class AppScreen {
    HOME,
    CREATE_MIX,
    PLAYER,
    SETTINGS
}

data class PlaybackState(
    val videoId: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentSeconds: Float = 0f,
    val durationSeconds: Float = 0f,
    val statusText: String = "Idle",
    val embedError: Boolean = false
)
