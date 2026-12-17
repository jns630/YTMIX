package com.personal.mixradio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personal.mixradio.data.YouTubeMusicBridge
import com.personal.mixradio.model.PlaybackState
import com.personal.mixradio.model.ScoredTrack
import com.personal.mixradio.model.UserMix
import com.personal.mixradio.model.VoteType
import com.personal.mixradio.ui.theme.*

@Composable
fun PlayerScreen(
    mix: UserMix?,
    queue: List<ScoredTrack>,
    currentIndex: Int,
    currentVote: VoteType,
    isLoadingLiveVideo: Boolean,
    playback: PlaybackState,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onVote: (VoteType) -> Unit,
    onSkip: () -> Unit,
    onRefreshMix: () -> Unit
) {
    val context = LocalContext.current
    val current = queue.getOrNull(currentIndex)
    val nextUp = queue.drop(currentIndex + 1).take(3)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MetroBg)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MetroText)
                }
                Column {
                    Text(mix?.name ?: "Play Me", style = MaterialTheme.typography.titleLarge, color = MetroText, maxLines = 1)
                    Text(
                        mix?.seedArtists?.joinToString(" · ") ?: "Personal endless radio",
                        color = MetroMuted,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
            IconButton(onClick = onRefreshMix) {
                Icon(Icons.Default.Refresh, contentDescription = "Reshuffle mix", tint = MetroCyan)
            }
        }

        Spacer(Modifier.height(14.dp))

        if (current == null) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Loading your mix...", style = MaterialTheme.typography.headlineMedium, color = MetroText)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onRefreshMix) { Text("Refresh Live Radio") }
                }
            }
            return@Column
        }

        val track = current.track
        val progress = if (playback.durationSeconds > 0f) {
            (playback.currentSeconds / playback.durationSeconds).coerceIn(0f, 1f)
        } else 0f

        // Nokia MixRadio Full-Bleed Color Tile (no visible video window)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(225.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(track.tileColorHex), Color(0xFF14141A))
                    )
                )
                .padding(18.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    "${current.matchPercent}% match · ${current.reason}",
                    color = MetroLime,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Text(
                    if (isLoadingLiveVideo) "Finding..." else playback.statusText,
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(track.genre.uppercase(), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
                Text(track.title, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 2)
                Text(track.artist, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyLarge, maxLines = 1)
            }
        }

        Spacer(Modifier.height(16.dp))

        // Untouchable Live Progress Bar (no seek / no touch handling)
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = MetroLime,
                trackColor = MetroSurfaceAlt
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatTime(playback.currentSeconds), color = MetroMuted, style = MaterialTheme.typography.labelLarge)
                Text(
                    if (playback.embedError) "Embed blocked — skipping / open YT Music" else "Live hidden stream",
                    color = if (playback.embedError) MetroMagenta else MetroMuted,
                    style = MaterialTheme.typography.labelLarge
                )
                Text(formatTime(playback.durationSeconds), color = MetroMuted, style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(Modifier.height(14.dp))

        // Playback transport row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onTogglePlayPause,
                modifier = Modifier.weight(1f).height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MetroCyan)
            ) {
                Icon(
                    if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play or Pause",
                    tint = Color(0xFF00141A)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (playback.isPlaying) "Pause" else "Play",
                    color = Color(0xFF00141A),
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = { YouTubeMusicBridge.openInYouTubeMusic(context, track.copy(youtubeVideoId = playback.videoId ?: track.youtubeVideoId)) },
                modifier = Modifier.height(48.dp)
            ) {
                Text("Open YT Music")
            }
        }

        Spacer(Modifier.height(22.dp))

        // Core MixRadio feedback buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { onVote(VoteType.THUMBS_DOWN) },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (currentVote == VoteType.THUMBS_DOWN) Color(0xFFD32F2F) else MetroSurfaceAlt)
                ) {
                    Icon(Icons.Default.ThumbDown, contentDescription = "Thumbs Down", tint = Color.White)
                }
                Spacer(Modifier.height(4.dp))
                Text("Never", color = MetroMuted, style = MaterialTheme.typography.labelLarge)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { onVote(VoteType.THUMBS_UP) },
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(if (currentVote == VoteType.THUMBS_UP) MetroCyan else MetroSurfaceAlt)
                ) {
                    Icon(
                        Icons.Default.ThumbUp,
                        contentDescription = "Thumbs Up",
                        tint = if (currentVote == VoteType.THUMBS_UP) Color(0xFF00141A) else Color.White
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text("More", color = MetroMuted, style = MaterialTheme.typography.labelLarge)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { onVote(VoteType.LOVE) },
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(if (currentVote == VoteType.LOVE) MetroMagenta else MetroSurfaceAlt)
                ) {
                    Icon(Icons.Default.Favorite, contentDescription = "Love", tint = Color.White)
                }
                Spacer(Modifier.height(4.dp))
                Text("Love", color = MetroMuted, style = MaterialTheme.typography.labelLarge)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MetroSurfaceAlt)
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Skip", tint = Color.White)
                }
                Spacer(Modifier.height(4.dp))
                Text("Skip", color = MetroMuted, style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(Modifier.height(22.dp))
        Text("up next", style = MaterialTheme.typography.titleLarge, color = MetroText)
        Spacer(Modifier.height(6.dp))

        nextUp.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(item.track.tileColorHex))
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.track.title, color = MetroText, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                    Text(item.track.artist, color = MetroMuted, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                Text("${item.matchPercent}%", color = MetroLime, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private fun formatTime(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val mins = total / 60
    val secs = total % 60
    return "%d:%02d".format(mins, secs)
}
