package com.personal.mixradio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.personal.mixradio.model.TasteProfile
import com.personal.mixradio.ui.theme.*

@Composable
fun SettingsScreen(
    liveNoApiEnabled: Boolean,
    apiKey: String,
    profile: TasteProfile,
    onBack: () -> Unit,
    onToggleLiveNoApi: (Boolean) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onResetTaste: () -> Unit
) {
    var keyDraft by remember(apiKey) { mutableStateOf(apiKey) }
    val topArtists = profile.artistScores.entries
        .sortedByDescending { it.value }
        .take(5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MetroBg)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MetroText)
            }
            Text("settings & taste", style = MaterialTheme.typography.headlineMedium, color = MetroText)
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Live Track Discovery (No API Key)", color = MetroText, style = MaterialTheme.typography.titleLarge)
                Text(
                    "Fetches songs & radio mixes directly from YouTube Music's public web endpoint.",
                    color = MetroMuted,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Switch(checked = liveNoApiEnabled, onCheckedChange = onToggleLiveNoApi)
        }

        Spacer(Modifier.height(18.dp))
        Text("YouTube Data API v3 Key (Optional Fallback)", color = MetroText, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = keyDraft,
            onValueChange = { keyDraft = it },
            label = { Text("API Key (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { onSaveApiKey(keyDraft) },
            colors = ButtonDefaults.buttonColors(containerColor = MetroCyan)
        ) {
            Text("Save Key")
        }

        Spacer(Modifier.height(24.dp))
        Text("Learned Artist Affinity", color = MetroText, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        if (topArtists.isEmpty()) {
            Text("No ratings yet. Start a mix and tap Thumbs Up, Love, or Thumbs Down.", color = MetroMuted)
        } else {
            topArtists.forEach { (artist, score) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(artist, color = MetroText)
                    Text(String.format("%.1f", score), color = if (score >= 0) MetroLime else MetroMagenta)
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        OutlinedButton(onClick = onResetTaste) {
            Text("Reset Taste Profile", color = MetroMagenta)
        }
    }
}
