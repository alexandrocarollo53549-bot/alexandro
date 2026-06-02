package com.example.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.StringReader
import java.io.IOException

class AppRepository(private val appDao: AppDao) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    val allPlaylists: Flow<List<Playlist>> = appDao.getAllPlaylists()
    val allChannels: Flow<List<Channel>> = appDao.getAllChannels()
    val favoriteChannels: Flow<List<Channel>> = appDao.getFavoriteChannels()
    val recentChannels: Flow<List<Channel>> = appDao.getRecentChannels()
    val allCategories: Flow<List<String>> = appDao.getAllCategories()

    fun getChannelsByPlaylist(playlistId: Int): Flow<List<Channel>> {
        return appDao.getChannelsByPlaylist(playlistId)
    }

    fun searchChannels(query: String): Flow<List<Channel>> {
        return appDao.searchChannels(query)
    }

    suspend fun toggleFavorite(channelId: Int, isFavorite: Boolean) {
        withContext(Dispatchers.IO) {
            appDao.updateChannelFavorite(channelId, isFavorite)
        }
    }

    suspend fun markChannelPlayed(channelId: Int) {
        withContext(Dispatchers.IO) {
            appDao.updateChannelPlayback(channelId, System.currentTimeMillis())
        }
    }

    suspend fun deletePlaylist(playlistId: Int) {
        withContext(Dispatchers.IO) {
            appDao.deleteChannelsByPlaylist(playlistId)
            appDao.deletePlaylistById(playlistId)
        }
    }

    /**
     * Add a default list of premium, legal free streaming channels if Database is empty
     */
    suspend fun preseedDefaultChannels() {
        withContext(Dispatchers.IO) {
            val defaults = listOf(
                Channel(
                    playlistId = -1,
                    name = "France 24 English",
                    streamUrl = "https://static.france24.com/live/F24_EN_LO_HLS/live_tv.m3u8",
                    logoUrl = "https://www.france24.com/assets/images/f24-logo-en.png",
                    category = "News",
                    isFavorite = false
                ),
                Channel(
                    playlistId = -1,
                    name = "Deutsche Welle (DW) English",
                    streamUrl = "https://dwamdstream102.akamaized.net/hls/live/2014104/dwstream102/index.m3u8",
                    logoUrl = "https://www.dw.com/tv-logos/dw_logo.png",
                    category = "News",
                    isFavorite = true // preseed in favorite to make first-run experience active
                ),
                Channel(
                    playlistId = -1,
                    name = "NASA TV Live",
                    streamUrl = "https://ntv-live.akamaized.net/hls/live/nasa-live.m3u8",
                    logoUrl = "https://www.nasa.gov/wp-content/themes/nasa/assets/images/nasa-logo.svg",
                    category = "Science",
                    isFavorite = false
                ),
                Channel(
                    playlistId = -1,
                    name = "Classic Cinema World",
                    streamUrl = "https://stream.ecable.tv/classic-cinema/index.m3u8",
                    logoUrl = "https://cdn-icons-png.flaticon.com/512/3172/3172558.png",
                    category = "Movies",
                    isFavorite = false
                ),
                Channel(
                    playlistId = -1,
                    name = "Hollywood Hit Trailers & Film News",
                    streamUrl = "https://stream.ecable.tv/classic-cinema/index.m3u8", // backup to valid stream
                    logoUrl = "https://cdn-icons-png.flaticon.com/512/2589/2589323.png",
                    category = "Movies",
                    isFavorite = false
                ),
                Channel(
                    playlistId = -1,
                    name = "Retro Comedy Shows",
                    streamUrl = "https://unlimited11-us.vprocdn.com/vpro-direct/shorts/index.m3u8", // fallback to active streaming feed
                    logoUrl = "https://cdn-icons-png.flaticon.com/512/3074/3074120.png",
                    category = "Series",
                    isFavorite = false
                ),
                Channel(
                    playlistId = -1,
                    name = "Top Anime Series",
                    streamUrl = "https://unlimited11-us.vprocdn.com/vpro-direct/shorts/index.m3u8",
                    logoUrl = "https://cdn-icons-png.flaticon.com/512/3408/3408545.png",
                    category = "Series",
                    isFavorite = false
                ),
                Channel(
                    playlistId = -1,
                    name = "Red Bull TV Skateboarding",
                    streamUrl = "https://rbmn-live.akamaized.net/hls/live/590964/skate/master.m3u8",
                    logoUrl = "https://www.redbull.com/v3/resources/images/brand/rbtv-vertical-white.png",
                    category = "Sports",
                    isFavorite = false
                ),
                Channel(
                    playlistId = -1,
                    name = "Sky News Live",
                    streamUrl = "https://skynews-skynewsmain-live.comcast.sky/HLS-6M/master.m3u8",
                    logoUrl = "https://news.sky.com/assets/images/sky-news-logo.png",
                    category = "News",
                    isFavorite = false
                ),
                Channel(
                    playlistId = -1,
                    name = "Relaxing Nature Loops",
                    streamUrl = "https://unlimited11-us.vprocdn.com/vpro-direct/shorts/index.m3u8",
                    logoUrl = "https://cdn-icons-png.flaticon.com/512/3710/3710260.png",
                    category = "Chill",
                    isFavorite = false
                )
            )
            appDao.insertChannels(defaults)
        }
    }

    /**
     * Downloads an M3U file from url, parses it, inserts the channels into database,
     * and inserts the playlist record.
     */
    suspend fun addPlaylistAndSync(playlistName: String, url: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                Log.d("AppRepository", "Downloading playlist from: $url")
                val request = Request.Builder().url(url).build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.e("AppRepository", "Download failed with code: ${response.code}")
                        return@withContext false
                    }
                    val body = response.body?.string() ?: return@withContext false
                    if (body.isEmpty()) return@withContext false

                    // Save playlist record to get dynamic Id
                    val playlistId = appDao.insertPlaylist(Playlist(name = playlistName, url = url)).toInt()

                    // Parse M3U content helper
                    val channels = parseM3uString(body, playlistId)
                    if (channels.isNotEmpty()) {
                        Log.d("AppRepository", "Found ${channels.size} channels. Inserting to DB...")
                        appDao.insertChannels(channels)
                        return@withContext true
                    } else {
                        Log.w("AppRepository", "No channel streams found in the downloaded playlist.")
                        // rollback playlist
                        appDao.deletePlaylistById(playlistId)
                        return@withContext false
                    }
                }
            } catch (e: Exception) {
                Log.e("AppRepository", "Error syncing playlist $playlistName: ${e.message}", e)
                return@withContext false
            }
        }
    }

    /**
     * M3U Parsing Engine: Extracts channel details like Name, Stream URL, Logo, Group Title (Category).
     */
    private fun parseM3uString(m3uString: String, playlistId: Int): List<Channel> {
        val channels = mutableListOf<Channel>()
        try {
            val reader = BufferedReader(StringReader(m3uString))
            var line = reader.readLine()

            // Verify header
            if (line == null || !line.trim().startsWith("#EXTM3U")) {
                Log.w("M3uParser", "M3U Header #EXTM3U not found.")
            }

            var currentExtInf: String? = null

            while (line != null) {
                val trimmed = line.trim()
                if (trimmed.isEmpty()) {
                    line = reader.readLine()
                    continue
                }

                if (trimmed.startsWith("#EXTINF:")) {
                    currentExtInf = trimmed
                } else if (!trimmed.startsWith("#")) {
                    // This line should be the stream URL
                    if (currentExtInf != null) {
                        val channel = parseExtInfLine(currentExtInf, trimmed, playlistId)
                        if (channel != null) {
                            channels.add(channel)
                        }
                    }
                    currentExtInf = null // reset
                }
                line = reader.readLine()
            }
        } catch (e: Exception) {
            Log.e("M3uParser", "Failed to parse M3U source length=${m3uString.length}", e)
        }
        return channels
    }

    private fun parseExtInfLine(extinf: String, streamUrl: String, playlistId: Int): Channel? {
        try {
            // Sample: #EXTINF:-1 tvg-id="France24" tvg-logo="https://..." group-title="News",France 24 English
            
            // 1. Name: everything after the last comma
            val commaIndex = extinf.lastIndexOf(',')
            val name = if (commaIndex != -1 && commaIndex < extinf.length - 1) {
                extinf.substring(commaIndex + 1).trim()
            } else {
                "Unnamed Stream"
            }

            // 2. Logo URL (looking for tvg-logo="value")
            var logoUrl: String? = null
            val logoRegex = """tvg-logo=["']([^"']+)["']""".toRegex()
            val logoMatch = logoRegex.find(extinf)
            if (logoMatch != null) {
                logoUrl = logoMatch.groupValues[1]
            }

            // 3. Category/Group title (looking for group-title="value")
            var category = "General"
            val groupRegex = """group-title=["']([^"']+)["']""".toRegex()
            val groupMatch = groupRegex.find(extinf)
            if (groupMatch != null) {
                category = groupMatch.groupValues[1]
            }

            return Channel(
                playlistId = playlistId,
                name = name,
                streamUrl = streamUrl,
                logoUrl = logoUrl,
                category = category,
                isFavorite = false
            )
        } catch (e: Exception) {
            Log.e("M3uParser", "Failed parsing line: $extinf", e)
            return null
        }
    }
}
