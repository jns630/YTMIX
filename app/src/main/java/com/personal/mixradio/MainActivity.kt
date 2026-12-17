package com.personal.mixradio

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.personal.mixradio.data.CatalogRepository
import com.personal.mixradio.data.MixEngine
import com.personal.mixradio.data.StorageManager
import com.personal.mixradio.data.YouTubeMusicBridge
import com.personal.mixradio.model.*
import com.personal.mixradio.ui.components.HiddenPlayerController
import com.personal.mixradio.ui.components.HiddenYouTubeAudioEngine
import com.personal.mixradio.ui.screens.CreateMixScreen
import com.personal.mixradio.ui.screens.HomeScreen
import com.personal.mixradio.ui.screens.PlayerScreen
import com.personal.mixradio.ui.screens.SettingsScreen
import com.personal.mixradio.ui.theme.MetroBg
import com.personal.mixradio.ui.theme.MixRadioTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val storage = StorageManager(this)
        val engine = MixEngine()

        setContent {
            MixRadioTheme {
                val scope = rememberCoroutineScope()
                val playerController = remember { HiddenPlayerController() }

                var screen by remember { mutableStateOf(AppScreen.HOME) }
                var mixes by remember { mutableStateOf(storage.loadMixes()) }
                var profile by remember { mutableStateOf(storage.loadTasteProfile()) }
                var customTracks by remember { mutableStateOf(storage.loadCustomTracks()) }
                var liveNoApiEnabled by remember { mutableStateOf(storage.loadLiveNoApiEnabled()) }
                var apiKey by remember { mutableStateOf(storage.loadApiKey()) }

                var activeMix by remember { mutableStateOf<UserMix?>(null) }
                var queue by remember { mutableStateOf<List<ScoredTrack>>(emptyList()) }
                var currentIndex by remember { mutableStateOf(0) }
                var isLoadingLive by remember { mutableStateOf(false) }
                var playback by remember { mutableStateOf(PlaybackState()) }
                var consecutiveSkips by remember { mutableStateOf(0) }

                val allTracks = remember(customTracks) {
                    (CatalogRepository.starterTracks + customTracks).distinctBy { it.id }
                }

                fun playCurrentTrackInHiddenWebView() {
                    val track = queue.getOrNull(currentIndex)?.track ?: return
                    val knownVid = track.youtubeVideoId
                    if (!knownVid.isNullOrBlank()) {
                        playback = playback.copy(
                            videoId = knownVid,
                            currentSeconds = 0f,
                            durationSeconds = 0f,
                            isBuffering = true,
                            embedError = false,
                            statusText = "Buffering..."
                        )
                        playerController.loadVideo(knownVid)
                        return
                    }

                    scope.launch {
                        isLoadingLive = true
                        playback = playback.copy(statusText = "Finding...", embedError = false)
                        val vid = if (liveNoApiEnabled) {
                            YouTubeMusicBridge.searchSingleVideoIdNoApi("${track.artist} ${track.title}")
                        } else {
                            null
                        } ?: if (apiKey.isNotBlank()) {
                            YouTubeMusicBridge.searchYouTubeVideoIdWithKey(apiKey, "${track.artist} ${track.title}")
                        } else {
                            null
                        }
                        isLoadingLive = false

                        if (queue.getOrNull(currentIndex)?.track?.id == track.id) {
                            if (!vid.isNullOrBlank()) {
                                playback = playback.copy(
                                    videoId = vid,
                                    currentSeconds = 0f,
                                    durationSeconds = 0f,
                                    isBuffering = true,
                                    statusText = "Buffering..."
                                )
                                playerController.loadVideo(vid)
                            } else {
                                playback = playback.copy(statusText = "Not found", isBuffering = false, embedError = true)
                            }
                        }
                    }
                }

                fun maybeExtendQueue() {
                    if (!liveNoApiEnabled) return
                    val remaining = queue.size - currentIndex
                    val seedVid = playback.videoId ?: profile.lovedVideoIds.firstOrNull() ?: return
                    if (remaining <= 4) {
                        scope.launch {
                            val more = YouTubeMusicBridge.fetchMoreRadioTracks(seedVid, limit = 10)
                            if (more.isNotEmpty()) {
                                val merged = (more + customTracks).distinctBy { it.id }.take(300)
                                customTracks = merged
                                storage.saveCustomTracks(merged)
                                val existingIds = queue.map { it.track.id }.toSet()
                                val additions = more.filterNot { it.id in existingIds }
                                    .map {
                                        ScoredTrack(
                                            track = it,
                                            score = 3.0,
                                            matchPercent = 84,
                                            reason = "Endless radio"
                                        )
                                    }
                                queue = queue + additions
                            }
                        }
                    }
                }

                fun advance(fromError: Boolean = false) {
                    if (fromError) {
                        consecutiveSkips += 1
                        if (consecutiveSkips >= 5) {
                            playback = playback.copy(
                                isBuffering = false,
                                isPlaying = false,
                                embedError = true,
                                statusText = "Tap Play / Open YT Music"
                            )
                            return
                        }
                    } else {
                        consecutiveSkips = 0
                    }

                    queue.getOrNull(currentIndex)?.track?.let {
                        profile.recentTrackIds.add(it.id)
                        while (profile.recentTrackIds.size > 40) {
                            profile.recentTrackIds.removeAt(0)
                        }
                        storage.saveTasteProfile(profile)
                    }
                    if (currentIndex + 1 < queue.size) {
                        currentIndex += 1
                    } else {
                        queue = engine.buildQueue(activeMix, allTracks, profile)
                        currentIndex = 0
                    }
                    playCurrentTrackInHiddenWebView()
                    maybeExtendQueue()
                }

                // 10-second buffering watchdog so it NEVER gets stuck buffering forever
                LaunchedEffect(playback.videoId, playback.isBuffering, playback.isPlaying) {
                    if (playback.videoId != null && playback.isBuffering && !playback.isPlaying) {
                        delay(10000)
                        if (playback.isBuffering && !playback.isPlaying && playback.currentSeconds < 0.5f) {
                            playback = playback.copy(embedError = true, statusText = "Skipping...")
                            advance(fromError = true)
                        }
                    }
                }

                fun openMixOrPlayMe(mix: UserMix?) {
                    consecutiveSkips = 0
                    activeMix = mix
                    queue = engine.buildQueue(mix, allTracks, profile)
                    currentIndex = 0
                    screen = AppScreen.PLAYER

                    // Start playing right away instead of waiting for background refresh
                    playCurrentTrackInHiddenWebView()

                    val seedsForDiscovery = mix?.seedArtists
                        ?: profile.artistScores.entries
                            .sortedByDescending { it.value }
                            .take(3)
                            .map { it.key }
                            .ifEmpty { listOf("Daft Punk", "The Weeknd", "Atif Aslam") }

                    val lovedVids = if (mix == null) profile.lovedVideoIds.take(3) else emptyList()

                    if (liveNoApiEnabled) {
                        scope.launch {
                            isLoadingLive = true
                            val fetched = YouTubeMusicBridge.fetchLiveTracksNoApi(
                                seedArtists = seedsForDiscovery,
                                seedVideoIds = lovedVids
                            )
                            if (fetched.isNotEmpty()) {
                                val merged = (fetched + customTracks).distinctBy { it.id }.take(300)
                                customTracks = merged
                                storage.saveCustomTracks(merged)
                                val combined = (CatalogRepository.starterTracks + merged).distinctBy { it.id }
                                val rebuilt = engine.buildQueue(mix, combined, profile)
                                val currentlyPlayingId = queue.getOrNull(currentIndex)?.track?.id
                                if (playback.isPlaying && currentlyPlayingId != null) {
                                    // Keep current track playing smoothly; swap the upcoming queue
                                    val keep = queue.getOrNull(currentIndex)
                                    queue = if (keep != null) {
                                        listOf(keep) + rebuilt.filterNot { it.track.id == currentlyPlayingId }
                                    } else rebuilt
                                    currentIndex = 0
                                } else {
                                    queue = rebuilt
                                    currentIndex = 0
                                    playCurrentTrackInHiddenWebView()
                                }
                            }
                            isLoadingLive = false
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Hidden 240x160dp WebView sitting behind the solid MetroBg screen layer
                    HiddenYouTubeAudioEngine(
                        controller = playerController,
                        onStateChanged = { state ->
                            when (state) {
                                1 -> {
                                    consecutiveSkips = 0
                                    playback = playback.copy(isPlaying = true, isBuffering = false, statusText = "Playing", embedError = false)
                                }
                                2 -> playback = playback.copy(isPlaying = false, isBuffering = false, statusText = "Paused")
                                3 -> playback = playback.copy(isBuffering = true, statusText = "Buffering...")
                                0 -> advance(fromError = false)
                                else -> Unit
                            }
                        },
                        onProgress = { cur, dur ->
                            playback = playback.copy(
                                currentSeconds = cur,
                                durationSeconds = dur,
                                isBuffering = if (cur > 0.5f) false else playback.isBuffering
                            )
                        },
                        onError = { _ ->
                            playback = playback.copy(embedError = true, statusText = "Skipping...")
                            advance(fromError = true)
                        }
                    )

                    // Solid opaque background covers the hidden WebView completely
                    Box(modifier = Modifier.fillMaxSize().background(MetroBg)) {
                        when (screen) {
                            AppScreen.HOME -> {
                                val liked = profile.trackVotes.values.count { it == VoteType.THUMBS_UP || it == VoteType.LOVE }
                                val disliked = profile.trackVotes.values.count { it == VoteType.THUMBS_DOWN }
                                HomeScreen(
                                    mixes = mixes,
                                    likedCount = liked,
                                    dislikedCount = disliked,
                                    nowPlayingTrack = queue.getOrNull(currentIndex)?.track,
                                    playback = playback,
                                    onPlayMe = { openMixOrPlayMe(null) },
                                    onCreateMix = { screen = AppScreen.CREATE_MIX },
                                    onOpenMix = { openMixOrPlayMe(it) },
                                    onDeleteMix = { target ->
                                        mixes = mixes.filterNot { it.id == target.id }
                                        storage.saveMixes(mixes)
                                    },
                                    onOpenPlayer = { screen = AppScreen.PLAYER },
                                    onTogglePlayPause = {
                                        if (playback.isPlaying) playerController.pause() else playerController.play()
                                    },
                                    onOpenSettings = { screen = AppScreen.SETTINGS }
                                )
                            }

                            AppScreen.CREATE_MIX -> {
                                CreateMixScreen(
                                    onBack = { screen = AppScreen.HOME },
                                    onCreateMix = { name, seeds ->
                                        val colors = listOf(0xFF00B4D8L, 0xFFE91E63L, 0xFF7C4DFFL, 0xFF00897BL, 0xFFFFB300L)
                                        val mix = UserMix(
                                            id = UUID.randomUUID().toString(),
                                            name = name,
                                            seedArtists = seeds,
                                            accentHex = colors[mixes.size % colors.size]
                                        )
                                        mixes = listOf(mix) + mixes
                                        storage.saveMixes(mixes)
                                        openMixOrPlayMe(mix)
                                    }
                                )
                            }

                            AppScreen.PLAYER -> {
                                val currentTrack = queue.getOrNull(currentIndex)?.track
                                val currentVote = currentTrack?.let { profile.trackVotes[it.id] } ?: VoteType.NONE
                                PlayerScreen(
                                    mix = activeMix,
                                    queue = queue,
                                    currentIndex = currentIndex,
                                    currentVote = currentVote,
                                    isLoadingLiveVideo = isLoadingLive,
                                    playback = playback,
                                    onBack = { screen = AppScreen.HOME },
                                    onTogglePlayPause = {
                                        if (playback.isPlaying) {
                                            playerController.pause()
                                        } else if (playback.videoId != null) {
                                            playerController.play()
                                        } else {
                                            playCurrentTrackInHiddenWebView()
                                        }
                                    },
                                    onVote = { vote ->
                                        if (currentTrack != null) {
                                            engine.recordVote(profile, currentTrack, vote)
                                            storage.saveTasteProfile(profile)
                                            if (vote == VoteType.THUMBS_DOWN) {
                                                advance(fromError = false)
                                            } else {
                                                val currentItem = queue[currentIndex]
                                                val remaining = engine.buildQueue(activeMix, allTracks, profile)
                                                    .filterNot { it.track.id == currentTrack.id }
                                                queue = listOf(currentItem) + remaining
                                                currentIndex = 0
                                                maybeExtendQueue()
                                            }
                                        }
                                    },
                                    onSkip = {
                                        if (currentTrack != null) {
                                            engine.recordSkip(profile, currentTrack)
                                            storage.saveTasteProfile(profile)
                                        }
                                        advance(fromError = false)
                                    },
                                    onRefreshMix = { openMixOrPlayMe(activeMix) }
                                )
                            }

                            AppScreen.SETTINGS -> {
                                SettingsScreen(
                                    liveNoApiEnabled = liveNoApiEnabled,
                                    apiKey = apiKey,
                                    profile = profile,
                                    onBack = { screen = AppScreen.HOME },
                                    onToggleLiveNoApi = {
                                        liveNoApiEnabled = it
                                        storage.saveLiveNoApiEnabled(it)
                                    },
                                    onSaveApiKey = {
                                        apiKey = it.trim()
                                        storage.saveApiKey(apiKey)
                                    },
                                    onResetTaste = {
                                        profile = TasteProfile()
                                        storage.saveTasteProfile(profile)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
