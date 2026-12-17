package com.personal.mixradio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personal.mixradio.data.CatalogRepository
import com.personal.mixradio.data.YouTubeMusicBridge
import com.personal.mixradio.model.ArtistResult
import com.personal.mixradio.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun CreateMixScreen(
    onBack: () -> Unit,
    onCreateMix: (name: String, seeds: List<String>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var liveResults by remember { mutableStateOf<List<ArtistResult>>(emptyList()) }
    val selected = remember { mutableStateListOf<String>() }

    // Debounced live YouTube Music artist search for ANY artist in the world
    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            liveResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        delay(350)
        isSearching = true
        liveResults = YouTubeMusicBridge.searchArtistsNoApi(trimmed)
        isSearching = false
    }

    val displayedArtists: List<ArtistResult> = remember(query, liveResults) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            CatalogRepository.starterArtists.map { ArtistResult(name = it, subtitle = "Starter artist") }
        } else {
            val localMatches = CatalogRepository.starterArtists
                .filter { it.contains(trimmed, ignoreCase = true) }
                .map { ArtistResult(name = it, subtitle = "Suggested") }
            (liveResults + localMatches).distinctBy { it.name.lowercase() }
        }
    }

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
            Text("create a mix", style = MaterialTheme.typography.headlineMedium, color = MetroText)
        }

        Text(
            "Search any 3 artists on YouTube Music to build a live algorithmic mix.",
            color = MetroMuted,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )

        Spacer(Modifier.height(10.dp))

        // 3 Seed Slot Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (i in 0..2) {
                val artist = selected.getOrNull(i)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (artist != null) MetroCyan else MetroSurface)
                        .clickable { if (artist != null) selected.removeAt(i) }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (artist != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                artist,
                                color = Color(0xFF00141A),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Remove",
                                tint = Color(0xFF00141A),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        Text("Pick #${i + 1}", color = MetroMuted, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search any artist worldwide...", color = MetroMuted) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MetroMuted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                if (isSearching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MetroCyan,
                        strokeWidth = 2.dp
                    )
                } else if (query.isNotBlank() && selected.size < 3 && selected.none { it.equals(query.trim(), ignoreCase = true) }) {
                    IconButton(onClick = {
                        selected.add(query.trim())
                        query = ""
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Add typed artist", tint = MetroCyan)
                    }
                }
            }
        )

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(displayedArtists, key = { it.name.lowercase() }) { item ->
                val isSelected = selected.any { it.equals(item.name, ignoreCase = true) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) MetroSurfaceAlt else MetroSurface)
                        .clickable {
                            if (isSelected) {
                                selected.removeAll { it.equals(item.name, ignoreCase = true) }
                            } else if (selected.size < 3) {
                                selected.add(item.name)
                            }
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, color = MetroText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(item.subtitle, color = MetroMuted, style = MaterialTheme.typography.labelLarge)
                    }
                    if (isSelected) {
                        Icon(Icons.Default.Check, contentDescription = "Selected", tint = MetroLime)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = {
                val mixName = "${selected.first()} Mix"
                onCreateMix(mixName, selected.toList())
            },
            enabled = selected.size == 3,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MetroMagenta)
        ) {
            Text(
                if (selected.size == 3) "Start Live Mix (3/3)" else "Pick ${3 - selected.size} more",
                fontWeight = FontWeight.Bold
            )
        }
    }
}
