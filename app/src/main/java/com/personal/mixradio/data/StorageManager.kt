package com.personal.mixradio.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.personal.mixradio.model.TasteProfile
import com.personal.mixradio.model.Track
import com.personal.mixradio.model.UserMix

class StorageManager(context: Context) {
    private val prefs = context.getSharedPreferences("mixradio_yt_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun saveMixes(mixes: List<UserMix>) {
        prefs.edit().putString("mixes", gson.toJson(mixes)).apply()
    }

    fun loadMixes(): List<UserMix> {
        val raw = prefs.getString("mixes", null) ?: return defaultMixes()
        return runCatching {
            val type = object : TypeToken<List<UserMix>>() {}.type
            gson.fromJson<List<UserMix>>(raw, type) ?: defaultMixes()
        }.getOrDefault(defaultMixes())
    }

    fun saveTasteProfile(profile: TasteProfile) {
        prefs.edit().putString("taste_profile", gson.toJson(profile)).apply()
    }

    fun loadTasteProfile(): TasteProfile {
        val raw = prefs.getString("taste_profile", null) ?: return TasteProfile()
        return runCatching {
            gson.fromJson(raw, TasteProfile::class.java) ?: TasteProfile()
        }.getOrDefault(TasteProfile())
    }

    fun saveCustomTracks(tracks: List<Track>) {
        prefs.edit().putString("custom_tracks", gson.toJson(tracks)).apply()
    }

    fun loadCustomTracks(): List<Track> {
        val raw = prefs.getString("custom_tracks", null) ?: return emptyList()
        return runCatching {
            val type = object : TypeToken<List<Track>>() {}.type
            gson.fromJson<List<Track>>(raw, type) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun saveLiveNoApiEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("live_no_api_enabled", enabled).apply()
    }

    fun loadLiveNoApiEnabled(): Boolean = prefs.getBoolean("live_no_api_enabled", true)

    fun saveApiKey(key: String) {
        prefs.edit().putString("yt_api_key", key.trim()).apply()
    }

    fun loadApiKey(): String = prefs.getString("yt_api_key", "") ?: ""

    private fun defaultMixes(): List<UserMix> = listOf(
        UserMix(
            id = "preset_synth",
            name = "Night Drive Synth",
            seedArtists = listOf("Daft Punk", "The Weeknd", "Kavinsky"),
            accentHex = 0xFFE91E63
        ),
        UserMix(
            id = "preset_sufi",
            name = "Sufi & Strings",
            seedArtists = listOf("Atif Aslam", "Strings", "Nusrat Fateh Ali Khan"),
            accentHex = 0xFF00B4D8
        )
    )
}
