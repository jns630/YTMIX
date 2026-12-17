package com.personal.mixradio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personal.mixradio.model.PlaybackState
import com.personal.mixradio.model.Track
import com.personal.mixradio.model.UserMix
import com.personal.mixradio.ui.theme.*

@Composable
fun HomeScreen(
    mixes: List<UserMix>,
    likedCount: Int,
    dislikedCount: Int,
    nowPlayingTrack: Track?,
    playback: PlaybackState,
    onPlayMe: () -> Unit,
    onCreateMix: () -> Unit,
    onOpenMix: (UserMix) -> Unit,
    onDeleteMix: (UserMix) -> Unit,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MetroBg)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("mixradio", style = MaterialTheme.typography.displayLarge, color = MetroText)
                Text("Live YouTube Music Curator", color = MetroMuted, style = MaterialTheme.typography.bodyLarge)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = MetroText)
            }
        }

        Spacer(Modifier.height(16.dp))

        // Nokia MixRadio Metro Tile Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .height(136.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MetroMagenta)
                    .clickable(onClick = onPlayMe)
                    .padding(14.dp)
            ) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.align(Alignment.TopEnd)
                )
                Column(modifier = Modifier.align(Alignment.BottomStart)) {
                    Text("Play Me", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(
                        "$likedCount liked · $dislikedCount skipped",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(136.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MetroCyan)
                    .clickable(onClick = onCreateMix)
                    .padding(14.dp)
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = null,
                    tint = Color(0xFF00141A),
                    modifier = Modifier.align(Alignment.TopEnd).size(28.dp)
                )
                Column(modifier = Modifier.align(Alignment.BottomStart)) {
                    Text("Create Mix", style = MaterialTheme.typography.titleLarge, color = Color(0xFF00141A))
                    Text(
                        "Any 3 artists",
                        color = Color(0xFF00141A).copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("your mixes", style = MaterialTheme.typography.headlineMedium, color = MetroText)
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(mixes, key = { it.id }) { mix ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MetroSurface)
                        .clickable { onOpenMix(mix) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(mix.accentHex)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mix.name, color = MetroText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                        Text(mix.seedArtists.joinToString(" · "), color = MetroMuted, style = MaterialTheme.typography.labelLarge)
                    }
                    IconButton(onClick = { onDeleteMix(mix) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete mix", tint = MetroMuted)
                    }
                }
            }
        }

        // Mini Now-Playing bar when audio is active in the hidden player
        if (nowPlayingTrack != null) {
            val progress = if (playback.durationSeconds > 0f) {
                (playback.currentSeconds / playback.durationSeconds).coerceIn(0f, 1f)
            } else 0f

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MetroSurfaceAlt)
                    .clickable(onClick = onOpenPlayer)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = MetroLime,
                    trackColor = MetroBg
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(nowPlayingTrack.title, color = MetroText, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(nowPlayingTrack.artist, color = MetroMuted, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                    IconButton(onClick = onTogglePlayPause) {
                        Icon(
                            if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = MetroCyan
                        )
                    }
                }
            }
        }
    }
}
