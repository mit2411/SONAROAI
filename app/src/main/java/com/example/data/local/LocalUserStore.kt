package com.example.data.local

import android.content.Context
import com.example.data.model.AdEvent
import com.example.data.model.AudioQuality
import com.example.data.model.DownloadEntry
import com.example.data.model.HistoryEntry
import com.example.data.model.PlanTier
import com.example.data.model.Playlist
import com.example.data.model.SavedSong
import com.example.data.model.Song
import com.example.data.model.SubscriptionRequest
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority
import com.example.data.model.UserProfile
import com.example.util.SONARO_UPI_ID
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val PREFS_NAME = "sonaro_local_prefs"
private const val KEY_TERMS_ACCEPTED = "terms_accepted"
private const val KEY_PROFILE = "local_profile"
private const val KEY_LIKED = "local_liked_songs"
private const val KEY_PLAYLISTS = "local_playlists"
private const val KEY_HISTORY = "local_history"
private const val KEY_DOWNLOADS = "local_downloads"
private const val KEY_SUBSCRIPTIONS = "local_subscriptions"
private const val KEY_AD_EVENTS = "local_ad_events"
private const val KEY_TASKS = "local_tasks"

class LocalUserStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    private val _likedSongs = MutableStateFlow(loadLikedSongs())
    val likedSongs: StateFlow<List<SavedSong>> = _likedSongs.asStateFlow()

    private val _playlists = MutableStateFlow(loadPlaylists())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _history = MutableStateFlow(loadHistory())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    private val _downloads = MutableStateFlow(loadDownloads())
    val downloads: StateFlow<List<DownloadEntry>> = _downloads.asStateFlow()

    private val _subscriptions = MutableStateFlow(loadSubscriptions())
    val subscriptions: StateFlow<List<SubscriptionRequest>> = _subscriptions.asStateFlow()

    private val _adEvents = MutableStateFlow(loadAdEvents())
    val adEvents: StateFlow<List<AdEvent>> = _adEvents.asStateFlow()

    private val _tasks = MutableStateFlow(loadTasks())
    val tasks: StateFlow<List<TaskItem>> = _tasks.asStateFlow()

    fun hasAcceptedTerms(): Boolean = prefs.getBoolean(KEY_TERMS_ACCEPTED, false)

    fun setTermsAccepted(accepted: Boolean) {
        prefs.edit().putBoolean(KEY_TERMS_ACCEPTED, accepted).apply()
        val updated = (_profile.value ?: defaultProfile()).copy(acceptedTerms = accepted)
        saveProfile(updated)
    }

    private fun defaultProfile() = UserProfile(
        id = "local_user",
        userId = "local_user",
        displayName = "SONARA Listener",
        acceptedTerms = hasAcceptedTerms(),
        planTier = PlanTier.FREE.key,
        audioQuality = AudioQuality.STANDARD.key
    )

    private fun saveProfile(profile: UserProfile) {
        _profile.value = profile
        val json = JSONObject().apply {
            put("displayName", profile.displayName)
            put("acceptedTerms", profile.acceptedTerms)
            put("planTier", profile.planTier)
            put("audioQuality", profile.audioQuality)
            put("songsPlayedCount", profile.songsPlayedCount)
            put("skipsUsedCount", profile.skipsUsedCount)
            put("adImpressionsCount", profile.adImpressionsCount)
        }
        prefs.edit().putString(KEY_PROFILE, json.toString()).apply()
    }

    private fun loadProfile(): UserProfile {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return defaultProfile()
        return runCatching {
            val j = JSONObject(raw)
            UserProfile(
                id = "local_user",
                userId = "local_user",
                displayName = j.optString("displayName", "SONARA Listener"),
                acceptedTerms = j.optBoolean("acceptedTerms", hasAcceptedTerms()),
                planTier = j.optString("planTier", PlanTier.FREE.key),
                audioQuality = j.optString("audioQuality", AudioQuality.STANDARD.key),
                songsPlayedCount = j.optLong("songsPlayedCount", 0L),
                skipsUsedCount = j.optLong("skipsUsedCount", 0L),
                adImpressionsCount = j.optLong("adImpressionsCount", 0L)
            )
        }.getOrElse { defaultProfile() }
    }

    fun toggleLikeSong(song: Song, currentlyLiked: Boolean): Boolean {
        val current = _likedSongs.value.toMutableList()
        if (currentlyLiked) {
            current.removeAll { it.songId == song.id || it.id == song.safeDocId }
            saveLikedSongs(current)
            return false
        }
        val entry = SavedSong(
            id = song.safeDocId,
            userId = "local_user",
            songId = song.id,
            title = song.title,
            artist = song.artist,
            album = song.album,
            artworkUrl = song.artworkUrl,
            streamUrl = song.streamUrl,
            durationSec = song.durationSec.toLong(),
            source = song.source.key,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        current.removeAll { it.songId == song.id || it.id == song.safeDocId }
        current.add(0, entry)
        saveLikedSongs(current)
        return true
    }

    private fun saveLikedSongs(items: List<SavedSong>) {
        _likedSongs.value = items
        val arr = JSONArray()
        items.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("songId", s.songId)
                put("title", s.title)
                put("artist", s.artist)
                put("album", s.album)
                put("artworkUrl", s.artworkUrl)
                put("streamUrl", s.streamUrl)
                put("durationSec", s.durationSec)
                put("source", s.source)
                put("createdSec", s.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L))
            })
        }
        prefs.edit().putString(KEY_LIKED, arr.toString()).apply()
    }

    private fun loadLikedSongs(): List<SavedSong> {
        val raw = prefs.getString(KEY_LIKED, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val j = arr.getJSONObject(i)
                SavedSong(
                    id = j.optString("id"),
                    userId = "local_user",
                    songId = j.optString("songId"),
                    title = j.optString("title"),
                    artist = j.optString("artist"),
                    album = j.optString("album"),
                    artworkUrl = j.optString("artworkUrl"),
                    streamUrl = j.optString("streamUrl"),
                    durationSec = j.optLong("durationSec", 0L),
                    source = j.optString("source", "jiosaavn"),
                    createdAt = Timestamp(j.optLong("createdSec", 0L), 0)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun createPlaylist(name: String, description: String) {
        val pl = Playlist(
            id = "pl_${UUID.randomUUID().toString().take(12)}",
            userId = "local_user",
            name = name.trim().take(100),
            description = description.trim().take(300),
            songIds = emptyList(),
            trackCount = 0L,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        savePlaylists(listOf(pl) + _playlists.value)
    }

    fun addSongToPlaylist(playlistId: String, songId: String) {
        val updated = _playlists.value.map { pl ->
            if (pl.id == playlistId) {
                val ids = (pl.songIds + songId).distinct().take(100)
                pl.copy(songIds = ids, trackCount = ids.size.toLong(), updatedAt = Timestamp.now())
            } else pl
        }
        savePlaylists(updated)
    }

    fun deletePlaylist(playlistId: String) {
        savePlaylists(_playlists.value.filterNot { it.id == playlistId })
    }

    private fun savePlaylists(items: List<Playlist>) {
        _playlists.value = items
        val arr = JSONArray()
        items.forEach { pl ->
            arr.put(JSONObject().apply {
                put("id", pl.id)
                put("name", pl.name)
                put("description", pl.description)
                put("songIds", JSONArray(pl.songIds))
                put("createdSec", pl.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L))
            })
        }
        prefs.edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    private fun loadPlaylists(): List<Playlist> {
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val j = arr.getJSONObject(i)
                val idsArr = j.optJSONArray("songIds") ?: JSONArray()
                val ids = (0 until idsArr.length()).map { idx -> idsArr.optString(idx) }
                Playlist(
                    id = j.optString("id"),
                    userId = "local_user",
                    name = j.optString("name"),
                    description = j.optString("description"),
                    songIds = ids,
                    trackCount = ids.size.toLong(),
                    createdAt = Timestamp(j.optLong("createdSec", 0L), 0)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun recordSongPlayed(song: Song) {
        val entry = HistoryEntry(
            id = song.safeDocId,
            userId = "local_user",
            songId = song.id,
            title = song.title,
            artist = song.artist,
            artworkUrl = song.artworkUrl,
            streamUrl = song.streamUrl,
            durationSec = song.durationSec.toLong(),
            source = song.source.key,
            playedAt = Timestamp.now()
        )
        val updated = (listOf(entry) + _history.value.filterNot { it.id == entry.id }).take(30)
        saveHistory(updated)
        val p = _profile.value ?: defaultProfile()
        saveProfile(p.copy(songsPlayedCount = p.songsPlayedCount + 1L))
    }

    private fun saveHistory(items: List<HistoryEntry>) {
        _history.value = items
        val arr = JSONArray()
        items.forEach { h ->
            arr.put(JSONObject().apply {
                put("id", h.id)
                put("songId", h.songId)
                put("title", h.title)
                put("artist", h.artist)
                put("artworkUrl", h.artworkUrl)
                put("streamUrl", h.streamUrl)
                put("durationSec", h.durationSec)
                put("source", h.source)
                put("playedSec", h.playedAt?.seconds ?: (System.currentTimeMillis() / 1000L))
            })
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    private fun loadHistory(): List<HistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val j = arr.getJSONObject(i)
                HistoryEntry(
                    id = j.optString("id"),
                    userId = "local_user",
                    songId = j.optString("songId"),
                    title = j.optString("title"),
                    artist = j.optString("artist"),
                    artworkUrl = j.optString("artworkUrl"),
                    streamUrl = j.optString("streamUrl"),
                    durationSec = j.optLong("durationSec", 0L),
                    source = j.optString("source", "jiosaavn"),
                    playedAt = Timestamp(j.optLong("playedSec", 0L), 0)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun recordSkipUsed() {
        val p = _profile.value ?: defaultProfile()
        saveProfile(p.copy(skipsUsedCount = p.skipsUsedCount + 1L))
    }

    fun recordAdImpression(songTitle: String, placement: String) {
        val event = AdEvent(
            id = "ad_${UUID.randomUUID().toString().take(12)}",
            userId = "local_user",
            songTitle = songTitle,
            placement = placement,
            createdAt = Timestamp.now()
        )
        val updated = (listOf(event) + _adEvents.value).take(50)
        _adEvents.value = updated
        val arr = JSONArray()
        updated.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("songTitle", e.songTitle)
                put("placement", e.placement)
                put("createdSec", e.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L))
            })
        }
        prefs.edit().putString(KEY_AD_EVENTS, arr.toString()).apply()
        val p = _profile.value ?: defaultProfile()
        saveProfile(p.copy(adImpressionsCount = p.adImpressionsCount + 1L))
    }

    private fun loadAdEvents(): List<AdEvent> {
        val raw = prefs.getString(KEY_AD_EVENTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val j = arr.getJSONObject(i)
                AdEvent(
                    id = j.optString("id"),
                    userId = "local_user",
                    songTitle = j.optString("songTitle"),
                    placement = j.optString("placement", "interstitial_banner"),
                    createdAt = Timestamp(j.optLong("createdSec", 0L), 0)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveDownloadMetadata(song: Song, localPath: String, fileSizeBytes: Long) {
        val entry = DownloadEntry(
            id = song.safeDocId,
            userId = "local_user",
            songId = song.id,
            title = song.title,
            artist = song.artist,
            artworkUrl = song.artworkUrl,
            durationSec = song.durationSec.toLong(),
            source = song.source.key,
            localPath = localPath,
            fileSizeBytes = fileSizeBytes,
            createdAt = Timestamp.now()
        )
        saveDownloads(listOf(entry) + _downloads.value.filterNot { it.id == entry.id })
    }

    fun deleteDownloadMetadata(songDocId: String) {
        saveDownloads(_downloads.value.filterNot { it.id == songDocId || it.songId == songDocId })
    }

    private fun saveDownloads(items: List<DownloadEntry>) {
        _downloads.value = items
        val arr = JSONArray()
        items.forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id)
                put("songId", d.songId)
                put("title", d.title)
                put("artist", d.artist)
                put("artworkUrl", d.artworkUrl)
                put("durationSec", d.durationSec)
                put("source", d.source)
                put("localPath", d.localPath)
                put("fileSizeBytes", d.fileSizeBytes)
                put("createdSec", d.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L))
            })
        }
        prefs.edit().putString(KEY_DOWNLOADS, arr.toString()).apply()
    }

    private fun loadDownloads(): List<DownloadEntry> {
        val raw = prefs.getString(KEY_DOWNLOADS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val j = arr.getJSONObject(i)
                DownloadEntry(
                    id = j.optString("id"),
                    userId = "local_user",
                    songId = j.optString("songId"),
                    title = j.optString("title"),
                    artist = j.optString("artist"),
                    artworkUrl = j.optString("artworkUrl"),
                    durationSec = j.optLong("durationSec", 0L),
                    source = j.optString("source", "jiosaavn"),
                    localPath = j.optString("localPath"),
                    fileSizeBytes = j.optLong("fileSizeBytes", 0L),
                    createdAt = Timestamp(j.optLong("createdSec", 0L), 0)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun updateAudioQuality(quality: AudioQuality) {
        val p = _profile.value ?: defaultProfile()
        saveProfile(p.copy(audioQuality = quality.key))
    }

    fun submitUpiPaymentClaim(planName: String, amountInr: Int, utrReference: String) {
        val req = SubscriptionRequest(
            id = "sub_${UUID.randomUUID().toString().take(12)}",
            userId = "local_user",
            userName = "SONARA Listener",
            planName = planName,
            amountInr = amountInr.toLong(),
            upiId = SONARO_UPI_ID,
            status = "pending",
            utrReference = utrReference.trim().take(80),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updated = listOf(req) + _subscriptions.value
        _subscriptions.value = updated
        val arr = JSONArray()
        updated.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("planName", s.planName)
                put("amountInr", s.amountInr)
                put("upiId", s.upiId)
                put("status", s.status)
                put("utrReference", s.utrReference)
                put("createdSec", s.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L))
            })
        }
        prefs.edit().putString(KEY_SUBSCRIPTIONS, arr.toString()).apply()
        val p = _profile.value ?: defaultProfile()
        saveProfile(p.copy(planTier = PlanTier.PREMIUM_PENDING.key))
    }

    private fun loadSubscriptions(): List<SubscriptionRequest> {
        val raw = prefs.getString(KEY_SUBSCRIPTIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val j = arr.getJSONObject(i)
                SubscriptionRequest(
                    id = j.optString("id"),
                    userId = "local_user",
                    userName = "SONARA Listener",
                    planName = j.optString("planName", "monthly"),
                    amountInr = j.optLong("amountInr", 99L),
                    upiId = j.optString("upiId", SONARO_UPI_ID),
                    status = j.optString("status", "pending"),
                    utrReference = j.optString("utrReference"),
                    createdAt = Timestamp(j.optLong("createdSec", 0L), 0)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addTask(title: String, description: String, priority: TaskPriority) {
        val task = TaskItem(
            id = "task_${UUID.randomUUID().toString().take(12)}",
            userId = "local_user",
            title = title.trim().take(140),
            description = description.trim().take(500),
            priority = priority.key,
            completed = false,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        saveTasks(listOf(task) + _tasks.value)
    }

    fun toggleTaskCompleted(taskId: String, completed: Boolean) {
        saveTasks(_tasks.value.map { t ->
            if (t.id == taskId) t.copy(completed = completed, updatedAt = Timestamp.now()) else t
        })
    }

    fun updateTask(taskId: String, title: String, description: String, priority: TaskPriority) {
        saveTasks(_tasks.value.map { t ->
            if (t.id == taskId) {
                t.copy(
                    title = title.trim().take(140),
                    description = description.trim().take(500),
                    priority = priority.key,
                    updatedAt = Timestamp.now()
                )
            } else t
        })
    }

    fun deleteTask(taskId: String) {
        saveTasks(_tasks.value.filterNot { it.id == taskId })
    }

    private fun saveTasks(items: List<TaskItem>) {
        _tasks.value = items
        val arr = JSONArray()
        items.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("description", t.description)
                put("priority", t.priority)
                put("completed", t.completed)
                put("createdSec", t.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L))
            })
        }
        prefs.edit().putString(KEY_TASKS, arr.toString()).apply()
    }

    private fun loadTasks(): List<TaskItem> {
        val raw = prefs.getString(KEY_TASKS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val j = arr.getJSONObject(i)
                TaskItem(
                    id = j.optString("id"),
                    userId = "local_user",
                    title = j.optString("title"),
                    description = j.optString("description"),
                    priority = j.optString("priority", TaskPriority.MEDIUM.key),
                    completed = j.optBoolean("completed", false),
                    createdAt = Timestamp(j.optLong("createdSec", 0L), 0)
                )
            }
        }.getOrDefault(emptyList())
    }
}
