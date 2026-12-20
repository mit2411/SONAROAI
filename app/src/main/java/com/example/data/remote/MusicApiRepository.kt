package com.example.data.remote

import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.example.data.model.MusicSource
import com.example.data.model.Song
import com.example.util.decodeHtmlEntities
import com.example.util.parseIso8601DurationSeconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class MusicApiRepository {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    // Public JioSaavn API mirrors (with automatic fallback)
    private val jioSaavnBases = listOf(
        "https://saavn.sumit.co/api",
        "https://jiosaavn-api-privatecvc2.vercel.app",
        "https://saavn.dev/api"
    )

    // Public Piped API instances for YouTube audio stream extraction fallback
    private val pipedInstances = listOf(
        "https://pipedapi.kavin.space",
        "https://pipedapi.adminforge.de",
        "https://api.piped.private.coffee"
    )

    private val youtubeApiKey: String
        get() {
            val raw = BuildConfig.YOUTUBE_API_KEY
            return if (raw.isBlank() || raw == "MY_YOUTUBE_API_KEY") "" else raw
        }

    suspend fun searchCombined(query: String, preferHighQuality: Boolean = false): List<Song> =
        coroutineScope {
            val cleanQuery = query.trim()
            if (cleanQuery.isEmpty()) return@coroutineScope emptyList()

            val saavnDeferred = async { searchJioSaavn(cleanQuery, limit = 16, preferHighQuality) }
            val youtubeDeferred = async { searchYouTube(cleanQuery, limit = 10) }

            val saavnResults = saavnDeferred.await()
            val ytResults = youtubeDeferred.await()

            val merged = mutableListOf<Song>()
            val seen = mutableSetOf<String>()

            // Interleave results so both Indian and International songs appear cleanly
            val maxSize = maxOf(saavnResults.size, ytResults.size)
            for (i in 0 until maxSize) {
                if (i < saavnResults.size) {
                    val s = saavnResults[i]
                    val key = "${s.title.lowercase()}|${s.artist.lowercase()}"
                    if (seen.add(key)) merged.add(s)
                }
                if (i < ytResults.size && i < 6) {
                    val y = ytResults[i]
                    val key = "${y.title.lowercase()}|${y.artist.lowercase()}"
                    if (seen.add(key)) merged.add(y)
                }
            }
            merged
        }

    suspend fun fetchTrendingByArtist(artistQuery: String, limit: Int = 12): List<Song> =
        searchJioSaavn(artistQuery, limit = limit, preferHighQuality = false)

    suspend fun searchJioSaavn(
        query: String,
        limit: Int = 16,
        preferHighQuality: Boolean = false
    ): List<Song> = withContext(Dispatchers.IO) {
        val encoded = Uri.encode(query)
        for (base in jioSaavnBases) {
            try {
                val url = "$base/search/songs?query=$encoded&limit=$limit"
                val body = httpGet(url) ?: continue
                val songs = parseJioSaavnResponse(body, preferHighQuality)
                if (songs.isNotEmpty()) {
                    return@withContext songs
                }
            } catch (e: Exception) {
                Log.w("MusicApi", "JioSaavn mirror failed ($base): ${e.message}")
            }
        }
        emptyList()
    }

    suspend fun refreshStreamUrl(song: Song, preferHighQuality: Boolean): String? =
        withContext(Dispatchers.IO) {
            if (song.source == MusicSource.YOUTUBE) {
                return@withContext extractYouTubeAudioStream(song.id)
                    ?: searchJioSaavn("${song.title} ${song.artist}", limit = 3, preferHighQuality)
                        .firstOrNull()?.let { if (preferHighQuality) it.highQualityUrl.ifBlank { it.streamUrl } else it.streamUrl }
            }

            // JioSaavn direct song refresh
            for (base in jioSaavnBases) {
                try {
                    val url = "$base/songs/${Uri.encode(song.id)}"
                    val body = httpGet(url) ?: continue
                    val parsed = parseJioSaavnSongList(body, preferHighQuality).firstOrNull()
                    val candidate = if (preferHighQuality) {
                        parsed?.highQualityUrl?.ifBlank { parsed.streamUrl }
                    } else {
                        parsed?.streamUrl
                    }
                    if (!candidate.isNullOrBlank()) return@withContext candidate
                } catch (e: Exception) {
                    Log.w("MusicApi", "Stream refresh failed ($base): ${e.message}")
                }
            }

            // Fallback: re-search by title + artist
            val fallback = searchJioSaavn("${song.title} ${song.artist}", limit = 3, preferHighQuality)
                .firstOrNull()
            return@withContext if (preferHighQuality) {
                fallback?.highQualityUrl?.ifBlank { fallback.streamUrl }
            } else {
                fallback?.streamUrl
            }
        }

    suspend fun searchYouTube(query: String, limit: Int = 10): List<Song> =
        withContext(Dispatchers.IO) {
            val key = youtubeApiKey
            if (key.isNotBlank()) {
                try {
                    val encoded = Uri.encode("$query official audio")
                    val searchUrl =
                        "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&videoCategoryId=10&maxResults=$limit&q=$encoded&key=$key"
                    val body = httpGet(searchUrl)
                    if (body != null) {
                        val root = JSONObject(body)
                        val items = root.optJSONArray("items") ?: JSONArray()
                        val videoIds = mutableListOf<String>()
                        val drafts = mutableListOf<Song>()
                        for (i in 0 until items.length()) {
                            val item = items.optJSONObject(i) ?: continue
                            val id = item.optJSONObject("id")?.optString("videoId").orEmpty()
                            if (id.isBlank()) continue
                            val snippet = item.optJSONObject("snippet") ?: continue
                            val title = decodeHtmlEntities(snippet.optString("title"))
                            val channel = decodeHtmlEntities(snippet.optString("channelTitle"))
                                .replace(" - Topic", "")
                            val thumbs = snippet.optJSONObject("thumbnails")
                            val thumbUrl = thumbs?.optJSONObject("high")?.optString("url")
                                ?: thumbs?.optJSONObject("medium")?.optString("url")
                                ?: thumbs?.optJSONObject("default")?.optString("url")
                                ?: ""
                            videoIds.add(id)
                            drafts.add(
                                Song(
                                    id = id,
                                    title = title,
                                    artist = channel,
                                    album = "YouTube Music",
                                    artworkUrl = thumbUrl,
                                    streamUrl = "",
                                    durationSec = 0,
                                    source = MusicSource.YOUTUBE
                                )
                            )
                        }
                        if (videoIds.isNotEmpty()) {
                            val durationMap = fetchYouTubeDurations(videoIds, key)
                            return@withContext drafts.map { s ->
                                s.copy(durationSec = durationMap[s.id] ?: 0)
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w("MusicApi", "YouTube Data API search failed: ${e.message}")
                }
            }

            // Fallback: public Piped music search (works even without YOUTUBE_API_KEY)
            searchPipedFallback(query, limit)
        }

    private fun fetchYouTubeDurations(ids: List<String>, key: String): Map<String, Int> {
        return try {
            val url =
                "https://www.googleapis.com/youtube/v3/videos?part=contentDetails&id=${ids.joinToString(",")}&key=$key"
            val body = httpGet(url) ?: return emptyMap()
            val items = JSONObject(body).optJSONArray("items") ?: return emptyMap()
            val result = mutableMapOf<String, Int>()
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val iso = obj.optJSONObject("contentDetails")?.optString("duration")
                if (id.isNotBlank()) result[id] = parseIso8601DurationSeconds(iso)
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun searchPipedFallback(query: String, limit: Int): List<Song> {
        val encoded = Uri.encode(query)
        for (instance in pipedInstances) {
            try {
                val url = "$instance/search?q=$encoded&filter=music_songs"
                val body = httpGet(url) ?: continue
                val items = JSONObject(body).optJSONArray("items") ?: continue
                val songs = mutableListOf<Song>()
                for (i in 0 until minOf(items.length(), limit)) {
                    val obj = items.optJSONObject(i) ?: continue
                    val rawUrl = obj.optString("url")
                    val videoId = rawUrl.substringAfter("v=", "").substringBefore("&")
                    if (videoId.isBlank()) continue
                    songs.add(
                        Song(
                            id = videoId,
                            title = decodeHtmlEntities(obj.optString("title")),
                            artist = decodeHtmlEntities(obj.optString("uploaderName")),
                            album = "YouTube Music",
                            artworkUrl = obj.optString("thumbnail"),
                            durationSec = obj.optInt("duration", 0),
                            source = MusicSource.YOUTUBE
                        )
                    )
                }
                if (songs.isNotEmpty()) return songs
            } catch (e: Exception) {
                Log.w("MusicApi", "Piped search failed ($instance): ${e.message}")
            }
        }
        return emptyList()
    }

    suspend fun extractYouTubeAudioStream(videoId: String): String? =
        withContext(Dispatchers.IO) {
            for (instance in pipedInstances) {
                try {
                    val url = "$instance/streams/${Uri.encode(videoId)}"
                    val body = httpGet(url) ?: continue
                    val audioStreams = JSONObject(body).optJSONArray("audioStreams") ?: continue
                    var bestUrl: String? = null
                    var bestBitrate = -1
                    for (i in 0 until audioStreams.length()) {
                        val s = audioStreams.optJSONObject(i) ?: continue
                        val mime = s.optString("mimeType")
                        if (!mime.contains("audio/mp4") && !mime.contains("audio/mpeg") && !mime.contains("audio/webm")) continue
                        val bitrate = s.optInt("bitrate", 0)
                        val streamUrl = s.optString("url")
                        if (streamUrl.startsWith("https://") && bitrate > bestBitrate) {
                            bestBitrate = bitrate
                            bestUrl = streamUrl
                        }
                    }
                    if (!bestUrl.isNullOrBlank()) return@withContext bestUrl
                } catch (e: Exception) {
                    Log.w("MusicApi", "Piped stream extract failed ($instance): ${e.message}")
                }
            }
            null
        }

    private fun parseJioSaavnResponse(jsonStr: String, preferHighQuality: Boolean): List<Song> {
        val root = JSONObject(jsonStr)
        val dataObj = root.optJSONObject("data")
        val results = dataObj?.optJSONArray("results")
            ?: root.optJSONArray("results")
            ?: return emptyList()
        return parseJioSaavnArray(results, preferHighQuality)
    }

    private fun parseJioSaavnSongList(jsonStr: String, preferHighQuality: Boolean): List<Song> {
        val root = JSONObject(jsonStr)
        val dataArr = root.optJSONArray("data") ?: return emptyList()
        return parseJioSaavnArray(dataArr, preferHighQuality)
    }

    private fun parseJioSaavnArray(array: JSONArray, preferHighQuality: Boolean): List<Song> {
        val list = mutableListOf<Song>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            if (id.isBlank()) continue

            val title = decodeHtmlEntities(obj.optString("name", obj.optString("title")))
            val album = decodeHtmlEntities(obj.optJSONObject("album")?.optString("name").orEmpty())

            val artist = buildString {
                val artistsObj = obj.optJSONObject("artists")
                val primaryArr = artistsObj?.optJSONArray("primary")
                if (primaryArr != null && primaryArr.length() > 0) {
                    val names = (0 until minOf(primaryArr.length(), 3))
                        .mapNotNull { primaryArr.optJSONObject(it)?.optString("name") }
                        .filter { it.isNotBlank() }
                        .map { decodeHtmlEntities(it) }
                    append(names.joinToString(", "))
                } else {
                    append(decodeHtmlEntities(obj.optString("primaryArtists", "Unknown Artist")))
                }
            }.ifBlank { "Unknown Artist" }

            val imageUrl = extractBestUrl(obj.optJSONArray("image"), preferredQuality = "500x500")
            val standardStream = extractBestUrl(obj.optJSONArray("downloadUrl"), preferredQuality = "160kbps")
            val highStream = extractBestUrl(obj.optJSONArray("downloadUrl"), preferredQuality = "320kbps")
                .ifBlank { standardStream }

            val durationSec = obj.optString("duration").toIntOrNull() ?: obj.optInt("duration", 0)
            val chosenStream = if (preferHighQuality) highStream else standardStream.ifBlank { highStream }

            list.add(
                Song(
                    id = id,
                    title = title,
                    artist = artist,
                    album = album,
                    artworkUrl = imageUrl,
                    streamUrl = chosenStream,
                    highQualityUrl = highStream,
                    durationSec = durationSec,
                    source = MusicSource.JIOSAAVN
                )
            )
        }
        return list
    }

    private fun extractBestUrl(arr: JSONArray?, preferredQuality: String): String {
        if (arr == null || arr.length() == 0) return ""
        var exact = ""
        var fallback = ""
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val quality = item.optString("quality")
            val url = item.optString("url", item.optString("link"))
            if (url.isBlank()) continue
            val httpsUrl = if (url.startsWith("http://")) url.replaceFirst("http://", "https://") else url
            if (quality.equals(preferredQuality, ignoreCase = true)) {
                exact = httpsUrl
            }
            fallback = httpsUrl
        }
        return exact.ifBlank { fallback }
    }

    private fun httpGet(url: String): String? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android) SONARO-AI/1.0")
            .header("Accept", "application/json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return resp.body?.string()
        }
    }
}
