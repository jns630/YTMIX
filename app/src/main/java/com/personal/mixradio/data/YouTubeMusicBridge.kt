package com.personal.mixradio.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.personal.mixradio.model.ArtistResult
import com.personal.mixradio.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object YouTubeMusicBridge {

    private const val INNERTUBE_SEARCH_URL = "https://music.youtube.com/youtubei/v1/search?prettyPrint=false"
    private const val INNERTUBE_NEXT_URL = "https://music.youtube.com/youtubei/v1/next?prettyPrint=false"
    private const val SONGS_FILTER_PARAMS = "EgWKAQIIAWoKEAMQBBAJEAoQBQ%3D%3D"
    private const val ARTISTS_FILTER_PARAMS = "EgWKAQIgAWoKEAMQBBAJEAoQBQ%3D%3D"
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"

    private val tileColors = listOf(0xFF00B4D8L, 0xFFE91E63L, 0xFF7C4DFFL, 0xFF00897BL, 0xFFFFB300L, 0xFF0277BDL)

    fun openInYouTubeMusic(context: Context, track: Track) {
        val targetUrl = if (!track.youtubeVideoId.isNullOrBlank()) {
            "https://music.youtube.com/watch?v=${track.youtubeVideoId}"
        } else {
            val q = URLEncoder.encode("${track.artist} ${track.title}", "UTF-8")
            "https://music.youtube.com/search?q=$q"
        }

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
            setPackage("com.google.android.apps.youtube.music")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }

    suspend fun searchArtistsNoApi(query: String, limit: Int = 12): List<ArtistResult> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext emptyList()

            val payload = JSONObject()
                .put("context", buildWebRemixContext())
                .put("query", trimmed)
                .put("params", ARTISTS_FILTER_PARAMS)

            val root = postJson(INNERTUBE_SEARCH_URL, payload)
            val results = mutableListOf<ArtistResult>()
            if (root != null) {
                val renderers = mutableListOf<JSONObject>()
                collectObjectsByKey(root, "musicResponsiveListItemRenderer", renderers)
                for (item in renderers) {
                    if (results.size >= limit) break
                    val flexColumns = item.optJSONArray("flexColumns") ?: continue
                    val name = extractRunsText(flexColumns.optJSONObject(0))?.trim()
                    if (name.isNullOrBlank()) continue
                    val subtitle = extractRunsArray(flexColumns.optJSONObject(1))
                        .joinToString(" ")
                        .trim()
                        .ifBlank { "YouTube Music Artist" }
                    val browseId = item.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")
                        ?.optString("browseId")
                        ?.takeIf { it.isNotBlank() }
                    results += ArtistResult(name = name, subtitle = subtitle, browseId = browseId)
                }
            }

            if (results.isEmpty()) {
                val webHits = searchYouTubeWebFallback(trimmed, limit = 6, colorOffset = 0)
                webHits.map { it.artist }.distinct().forEach { a ->
                    results += ArtistResult(name = a, subtitle = "YouTube Artist")
                }
            }

            results.distinctBy { it.name.lowercase() }
        }

    /**
     * Fetches playable tracks quickly without any API key.
     * Tries YouTube Web search FIRST for better embeddability in WebView,
     * and enriches with YouTube Music InnerTube search + RDAMVM radio.
     */
    suspend fun fetchLiveTracksNoApi(
        seedArtists: List<String>,
        seedVideoIds: List<String> = emptyList(),
        maxPerSeed: Int = 5
    ): List<Track> = withContext(Dispatchers.IO) {
        val discovered = mutableListOf<Track>()

        seedArtists.forEachIndexed { idx, artist ->
            val ytWeb = searchYouTubeWebFallback("$artist official audio", limit = maxPerSeed, colorOffset = idx)
            if (ytWeb.isNotEmpty()) {
                discovered += ytWeb
            }
            val ytmHits = searchInnerTubeSongs(artist, limit = maxPerSeed, colorOffset = idx + 1)
            if (ytmHits.isNotEmpty()) {
                discovered += ytmHits
            }
        }

        val radioSeeds = (seedVideoIds + discovered
            .groupBy { it.artist }
            .values
            .mapNotNull { it.firstOrNull()?.youtubeVideoId })
            .distinct()
            .take(3)

        radioSeeds.forEachIndexed { idx, vid ->
            discovered += fetchRadioNext(vid, limit = 6, colorOffset = idx + 2)
        }

        discovered.distinctBy { it.youtubeVideoId ?: it.id }
    }

    suspend fun fetchMoreRadioTracks(videoId: String, limit: Int = 10): List<Track> =
        withContext(Dispatchers.IO) {
            fetchRadioNext(videoId, limit = limit, colorOffset = 1)
        }

    suspend fun searchSingleVideoIdNoApi(query: String): String? =
        withContext(Dispatchers.IO) {
            // Try standard YouTube web search first (higher rate of embeddable videos)
            searchYouTubeWebFallback("$query official audio", limit = 2, colorOffset = 0)
                .firstOrNull()?.youtubeVideoId
                ?: searchInnerTubeSongs(query, limit = 1, colorOffset = 0)
                    .firstOrNull()?.youtubeVideoId
        }

    suspend fun searchYouTubeVideoIdWithKey(apiKey: String, query: String): String? =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) return@withContext null
            runCatching {
                val encoded = URLEncoder.encode("$query official audio", "UTF-8")
                val urlStr =
                    "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&videoEmbeddable=true&videoCategoryId=10&maxResults=1&q=$encoded&key=$apiKey"
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 5000
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val items = JSONObject(body).optJSONArray("items") ?: return@withContext null
                if (items.length() == 0) return@withContext null
                items.getJSONObject(0).getJSONObject("id").optString("videoId").takeIf { it.isNotBlank() }
            }.getOrNull()
        }

    private fun buildWebRemixContext(): JSONObject = JSONObject().put(
        "client",
        JSONObject()
            .put("clientName", "WEB_REMIX")
            .put("clientVersion", "1.20250101.01.00")
            .put("hl", "en")
            .put("gl", "US")
    )

    private fun postJson(urlStr: String, payload: JSONObject): JSONObject? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Origin", "https://music.youtube.com")
            setRequestProperty("Referer", "https://music.youtube.com/")
            setRequestProperty("X-YouTube-Client-Name", "67")
            setRequestProperty("X-YouTube-Client-Version", "1.20250101.01.00")
        }
        conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        if (code !in 200..299) {
            conn.disconnect()
            return@runCatching null
        }
        val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        conn.disconnect()
        JSONObject(text)
    }.getOrNull()

    private fun searchInnerTubeSongs(query: String, limit: Int, colorOffset: Int): List<Track> {
        val payload = JSONObject()
            .put("context", buildWebRemixContext())
            .put("query", query)
            .put("params", SONGS_FILTER_PARAMS)

        val root = postJson(INNERTUBE_SEARCH_URL, payload) ?: return emptyList()
        val tracks = mutableListOf<Track>()

        val renderers = mutableListOf<JSONObject>()
        collectObjectsByKey(root, "musicResponsiveListItemRenderer", renderers)

        for (item in renderers) {
            if (tracks.size >= limit) break
            val videoId = extractVideoIdFromListItem(item) ?: continue
            val flexColumns = item.optJSONArray("flexColumns") ?: continue
            val title = extractRunsText(flexColumns.optJSONObject(0)) ?: continue
            val subtitleRuns = extractRunsArray(flexColumns.optJSONObject(1))
            val artist = subtitleRuns.firstOrNull {
                val t = it.trim()
                t.isNotEmpty() && t != "•" && !t.equals("Song", true) && !t.equals("Video", true)
            } ?: query

            tracks += Track(
                id = "yt_$videoId",
                title = title,
                artist = artist,
                genre = "YT Music Live",
                mood = "Discovery",
                year = 2025,
                youtubeVideoId = videoId,
                tileColorHex = tileColors[(colorOffset + tracks.size) % tileColors.size]
            )
        }
        return tracks
    }

    private fun fetchRadioNext(seedVideoId: String, limit: Int, colorOffset: Int): List<Track> {
        val payload = JSONObject()
            .put("context", buildWebRemixContext())
            .put("videoId", seedVideoId)
            .put("playlistId", "RDAMVM$seedVideoId")
            .put("isAudioOnly", true)

        val root = postJson(INNERTUBE_NEXT_URL, payload) ?: return emptyList()
        val renderers = mutableListOf<JSONObject>()
        collectObjectsByKey(root, "playlistPanelVideoRenderer", renderers)

        val tracks = mutableListOf<Track>()
        for (item in renderers) {
            if (tracks.size >= limit) break
            val videoId = item.optString("videoId").takeIf { it.isNotBlank() } ?: continue
            if (videoId == seedVideoId) continue
            val title = item.optJSONObject("title")?.let { extractFirstRun(it) } ?: continue
            val artist = item.optJSONObject("shortBylineText")?.let { extractFirstRun(it) } ?: "Related Artist"

            tracks += Track(
                id = "yt_$videoId",
                title = title,
                artist = artist,
                genre = "YT Radio Mix",
                mood = "Related",
                year = 2025,
                youtubeVideoId = videoId,
                tileColorHex = tileColors[(colorOffset + tracks.size) % tileColors.size]
            )
        }
        return tracks
    }

    private fun searchYouTubeWebFallback(query: String, limit: Int, colorOffset: Int): List<Track> =
        runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val conn = (URL("https://www.youtube.com/results?search_query=$encoded").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            }
            val html = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            conn.disconnect()

            val videoIds = mutableListOf<String>()
            val marker = "var ytInitialData = "
            val start = html.indexOf(marker)
            if (start != -1) {
                val end = html.indexOf(";</script>", start + marker.length)
                if (end != -1) {
                    val jsonStr = html.substring(start + marker.length, end)
                    val root = JSONObject(jsonStr)
                    val renderers = mutableListOf<JSONObject>()
                    collectObjectsByKey(root, "videoRenderer", renderers)

                    val tracks = mutableListOf<Track>()
                    for (v in renderers) {
                        if (tracks.size >= limit) break
                        val videoId = v.optString("videoId").takeIf { it.isNotBlank() } ?: continue
                        val title = v.optJSONObject("title")?.let { extractFirstRun(it) } ?: continue
                        val channel = v.optJSONObject("ownerText")?.let { extractFirstRun(it) } ?: query
                        tracks += Track(
                            id = "yt_$videoId",
                            title = title,
                            artist = channel.removeSuffix(" - Topic").removeSuffix("VEVO").trim(),
                            genre = "YouTube Live",
                            mood = "Discovery",
                            year = 2025,
                            youtubeVideoId = videoId,
                            tileColorHex = tileColors[(colorOffset + tracks.size) % tileColors.size]
                        )
                    }
                    if (tracks.isNotEmpty()) return@runCatching tracks
                }
            }

            // Ultra-resilient regex fallback if ytInitialData formatting changes
            val regex = Regex("\"videoId\":\"([A-Za-z0-9_-]{11})\"")
            regex.findAll(html).forEach { match ->
                val vid = match.groupValues[1]
                if (vid !in videoIds && videoIds.size < limit) videoIds += vid
            }
            videoIds.mapIndexed { idx, vid ->
                Track(
                    id = "yt_$vid",
                    title = query.replace("official audio", "", ignoreCase = true).trim(),
                    artist = "YouTube Live",
                    genre = "Live Stream",
                    mood = "Discovery",
                    year = 2025,
                    youtubeVideoId = vid,
                    tileColorHex = tileColors[(colorOffset + idx) % tileColors.size]
                )
            }
        }.getOrDefault(emptyList())

    private fun extractVideoIdFromListItem(item: JSONObject): String? {
        item.optJSONObject("playlistItemData")?.optString("videoId")?.takeIf { it.isNotBlank() }?.let { return it }
        item.optJSONObject("overlay")
            ?.optJSONObject("musicItemThumbnailOverlayRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("musicPlayButtonRenderer")
            ?.optJSONObject("playNavigationEndpoint")
            ?.optJSONObject("watchEndpoint")
            ?.optString("videoId")
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }
        return null
    }

    private fun extractRunsText(column: JSONObject?): String? =
        column?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.let { extractFirstRun(it) }

    private fun extractRunsArray(column: JSONObject?): List<String> {
        val runs = column?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs") ?: return emptyList()
        return (0 until runs.length()).mapNotNull { runs.optJSONObject(it)?.optString("text") }
    }

    private fun extractFirstRun(obj: JSONObject): String? {
        obj.optString("simpleText").takeIf { it.isNotBlank() }?.let { return it }
        val runs = obj.optJSONArray("runs") ?: return null
        return runs.optJSONObject(0)?.optString("text")?.takeIf { it.isNotBlank() }
    }

    private fun collectObjectsByKey(node: Any?, targetKey: String, out: MutableList<JSONObject>) {
        when (node) {
            is JSONObject -> {
                val keys = node.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = node.opt(key)
                    if (key == targetKey && value is JSONObject) {
                        out += value
                    } else {
                        collectObjectsByKey(value, targetKey, out)
                    }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectObjectsByKey(node.opt(i), targetKey, out)
                }
            }
        }
    }
}
