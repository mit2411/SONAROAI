package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.PlaybackUiState
import com.example.data.audio.PlayerManager
import com.example.data.firebase.FirestoreRepository
import com.example.data.local.LocalUserStore
import com.example.data.model.AdEvent
import com.example.data.model.AudioQuality
import com.example.data.model.DownloadEntry
import com.example.data.model.HistoryEntry
import com.example.data.model.MusicSource
import com.example.data.model.PlanTier
import com.example.data.model.Playlist
import com.example.data.model.SavedSong
import com.example.data.model.Song
import com.example.data.model.SubscriptionRequest
import com.example.data.model.TaskItem
import com.example.data.model.TaskPriority
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.MusicApiRepository
import com.example.util.AD_TRIGGER_INTERVAL_SONGS
import com.example.util.FREE_SKIP_LIMIT_PER_SESSION
import com.example.util.OfflineDownloadManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SearchFilter(val label: String) {
    ALL("All"),
    JIOSAAVN("JioSaavn"),
    YOUTUBE("YouTube")
}

data class HomeFeedState(
    val arijitSongs: List<Song> = emptyList(),
    val darshanSongs: List<Song> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

@OptIn(FlowPreview::class)
class MainViewModel(
    private val appContext: Context,
    private val repository: FirestoreRepository? = null,
    private val localStore: LocalUserStore = LocalUserStore(appContext),
    private val musicApi: MusicApiRepository = MusicApiRepository(),
    private val downloadManager: OfflineDownloadManager = OfflineDownloadManager(appContext)
) : ViewModel() {

    private val _homeFeed = MutableStateFlow(HomeFeedState())
    val homeFeed: StateFlow<HomeFeedState> = _homeFeed.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilter.ALL)
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Song>>(emptyList())
    val searchResults: StateFlow<List<Song>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _showAdBanner = MutableStateFlow(false)
    val showAdBanner: StateFlow<Boolean> = _showAdBanner.asStateFlow()

    private val _adBannerSongTitle = MutableStateFlow("")
    val adBannerSongTitle: StateFlow<String> = _adBannerSongTitle.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _downloadingSongIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadingSongIds: StateFlow<Set<String>> = _downloadingSongIds.asStateFlow()

    private val _sessionSkipsUsed = MutableStateFlow(0)
    val sessionSkipsUsed: StateFlow<Int> = _sessionSkipsUsed.asStateFlow()

    private var songsSinceLastAd = 0

    val isAdmin: Boolean
        get() = repository?.isCurrentUserAdmin() == true

    val profileState: StateFlow<UiState<UserProfile?>> = (repository?.observeProfile() ?: localStore.profile)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error -> emitFirestoreError(error, "Failed to load profile", this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), if (repository == null) UiState.Success(localStore.profile.value) else UiState.Loading)

    val likedSongsState: StateFlow<UiState<List<SavedSong>>> = (repository?.observeLikedSongs() ?: localStore.likedSongs)
        .map<List<SavedSong>, UiState<List<SavedSong>>> { UiState.Success(it) }
        .catch { error -> emitFirestoreError(error, "Failed to load liked songs", this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), if (repository == null) UiState.Success(localStore.likedSongs.value) else UiState.Loading)

    val playlistsState: StateFlow<UiState<List<Playlist>>> = (repository?.observePlaylists() ?: localStore.playlists)
        .map<List<Playlist>, UiState<List<Playlist>>> { UiState.Success(it) }
        .catch { error -> emitFirestoreError(error, "Failed to load playlists", this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), if (repository == null) UiState.Success(localStore.playlists.value) else UiState.Loading)

    val historyState: StateFlow<UiState<List<HistoryEntry>>> = (repository?.observeHistory() ?: localStore.history)
        .map<List<HistoryEntry>, UiState<List<HistoryEntry>>> { UiState.Success(it) }
        .catch { error -> emitFirestoreError(error, "Failed to load history", this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), if (repository == null) UiState.Success(localStore.history.value) else UiState.Loading)

    val downloadsState: StateFlow<UiState<List<DownloadEntry>>> = (repository?.observeDownloads() ?: localStore.downloads)
        .map<List<DownloadEntry>, UiState<List<DownloadEntry>>> { UiState.Success(it) }
        .catch { error -> emitFirestoreError(error, "Failed to load downloads", this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), if (repository == null) UiState.Success(localStore.downloads.value) else UiState.Loading)

    val subscriptionsState: StateFlow<UiState<List<SubscriptionRequest>>> = (repository?.observeSubscriptions() ?: localStore.subscriptions)
        .map<List<SubscriptionRequest>, UiState<List<SubscriptionRequest>>> { UiState.Success(it) }
        .catch { error -> emitFirestoreError(error, "Failed to load subscriptions", this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), if (repository == null) UiState.Success(localStore.subscriptions.value) else UiState.Loading)

    val adEventsState: StateFlow<UiState<List<AdEvent>>> = (repository?.observeAdEvents() ?: localStore.adEvents)
        .map<List<AdEvent>, UiState<List<AdEvent>>> { UiState.Success(it) }
        .catch { error -> emitFirestoreError(error, "Failed to load ad analytics", this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), if (repository == null) UiState.Success(localStore.adEvents.value) else UiState.Loading)

    val tasksState: StateFlow<UiState<List<TaskItem>>> = (repository?.observeTasks() ?: localStore.tasks)
        .map<List<TaskItem>, UiState<List<TaskItem>>> { UiState.Success(it) }
        .catch { error -> emitFirestoreError(error, "Failed to load tasks", this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), if (repository == null) UiState.Success(localStore.tasks.value) else UiState.Loading)

    private val playerManager: PlayerManager = PlayerManager(
        context = appContext,
        scope = viewModelScope,
        onRequestStreamRefresh = { song ->
            musicApi.refreshStreamUrl(song, preferHighQuality = isHighQualityEnabled())
        },
        onSongEnded = {
            skipNextFromAutoAdvance()
        },
        onTrackStarted = { song ->
            handleTrackStarted(song)
        }
    )

    private fun skipNextFromAutoAdvance() {
        playerManager.nextSong(preferHighQuality = isHighQualityEnabled())
    }

    val playbackState: StateFlow<PlaybackUiState> = playerManager.state

    init {
        if (repository != null) {
            viewModelScope.launch {
                repository.ensureUserProfile(acceptedTerms = true)
            }
        }
        loadHomeTrending()
        observeLiveSearch()
    }

    private fun currentProfile(): UserProfile? =
        (profileState.value as? UiState.Success)?.data

    private fun isPremiumUser(): Boolean =
        currentProfile()?.premiumActive == true

    private fun isHighQualityEnabled(): Boolean {
        val profile = currentProfile() ?: return false
        return profile.premiumActive && profile.quality == AudioQuality.HIGH
    }

    fun loadHomeTrending() {
        viewModelScope.launch {
            _homeFeed.update { it.copy(isLoading = true, error = null) }
            try {
                val arijit = musicApi.fetchTrendingByArtist("Arijit Singh", limit = 14)
                val darshan = musicApi.fetchTrendingByArtist("Darshan Raval", limit = 14)
                if (arijit.isEmpty() && darshan.isEmpty()) {
                    _homeFeed.value = HomeFeedState(
                        isLoading = false,
                        error = "Couldn't reach music sources. Check your connection and tap Retry."
                    )
                } else {
                    _homeFeed.value = HomeFeedState(
                        arijitSongs = arijit,
                        darshanSongs = darshan,
                        isLoading = false,
                        error = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _homeFeed.value = HomeFeedState(
                    isLoading = false,
                    error = e.localizedMessage ?: "Failed to load trending music"
                )
            }
        }
    }

    private fun observeLiveSearch() {
        viewModelScope.launch {
            _searchQuery
                .map { it.trim() }
                .distinctUntilChanged()
                .debounce(260L)
                .collect { query ->
                    if (query.isEmpty()) {
                        _searchResults.value = emptyList()
                        _isSearching.value = false
                        return@collect
                    }
                    _isSearching.value = true
                    try {
                        val combined = musicApi.searchCombined(query, preferHighQuality = isHighQualityEnabled())
                        _searchResults.value = combined
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        _searchResults.value = emptyList()
                    } finally {
                        _isSearching.value = false
                    }
                }
        }
    }

    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun onSearchFilterChange(filter: SearchFilter) {
        _searchFilter.value = filter
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _searchResults.value = emptyList()
    }

    fun playSong(song: Song, queue: List<Song>) {
        // Use downloaded offline copy if available
        val downloads = (downloadsState.value as? UiState.Success)?.data.orEmpty()
        val offlineMatch = downloads.firstOrNull { it.songId == song.id }
        val resolvedSong = if (offlineMatch != null && offlineMatch.localPath.isNotBlank()) {
            song.copy(localPath = offlineMatch.localPath)
        } else {
            song
        }
        playerManager.playSong(resolvedSong, queue, preferHighQuality = isHighQualityEnabled())
    }

    fun togglePlayPause() = playerManager.togglePlayPause()

    fun seekTo(positionMs: Long) = playerManager.seekTo(positionMs)

    fun toggleShuffle() = playerManager.toggleShuffle()

    fun toggleRepeat() = playerManager.toggleRepeat()

    fun dismissPlayerError() = playerManager.clearError()

    fun skipNext() {
        if (!isPremiumUser() && _sessionSkipsUsed.value >= FREE_SKIP_LIMIT_PER_SESSION) {
            postToast("Free skip limit reached ($FREE_SKIP_LIMIT_PER_SESSION). Upgrade to Premium for unlimited skips.")
            return
        }
        if (!isPremiumUser()) {
            _sessionSkipsUsed.update { it + 1 }
            if (repository != null) {
                viewModelScope.launch { repository.recordSkipUsed() }
            } else {
                localStore.recordSkipUsed()
            }
        }
        playerManager.nextSong(preferHighQuality = isHighQualityEnabled())
    }

    fun skipPrevious() {
        playerManager.previousSong(preferHighQuality = isHighQualityEnabled())
    }

    private fun handleTrackStarted(song: Song) {
        viewModelScope.launch {
            if (repository != null) {
                repository.recordSongPlayed(song)
            } else {
                localStore.recordSongPlayed(song)
            }
            if (!isPremiumUser()) {
                songsSinceLastAd++
                if (songsSinceLastAd >= AD_TRIGGER_INTERVAL_SONGS) {
                    songsSinceLastAd = 0
                    _adBannerSongTitle.value = song.title
                    _showAdBanner.value = true
                    if (repository != null) {
                        repository.recordAdImpression(song.title, "interstitial_banner")
                    } else {
                        localStore.recordAdImpression(song.title, "interstitial_banner")
                    }
                }
            }
        }
    }

    fun dismissAdBanner() {
        _showAdBanner.value = false
    }

    fun logHomeAdImpression() {
        if (isPremiumUser()) return
        if (repository != null) {
            viewModelScope.launch {
                repository.recordAdImpression("Home Feed", "home_banner")
            }
        } else {
            localStore.recordAdImpression("Home Feed", "home_banner")
        }
    }

    fun toggleLikeSong(song: Song) {
        val currentLikes = (likedSongsState.value as? UiState.Success)?.data.orEmpty()
        val isLiked = currentLikes.any { it.songId == song.id || it.id == song.safeDocId }
        if (repository == null) {
            val nowLiked = localStore.toggleLikeSong(song, isLiked)
            postToast(if (nowLiked) "Added to Liked Songs" else "Removed from Liked Songs")
            return
        }
        viewModelScope.launch {
            repository.toggleLikeSong(song, isLiked).onSuccess { nowLiked ->
                postToast(if (nowLiked) "Added to Liked Songs" else "Removed from Liked Songs")
            }.onFailure {
                postToast("Could not update Liked Songs")
            }
        }
    }

    fun createPlaylist(name: String, description: String) {
        if (repository == null) {
            localStore.createPlaylist(name, description)
            postToast("Playlist \"$name\" created")
            return
        }
        viewModelScope.launch {
            repository.createPlaylist(name, description).onSuccess {
                postToast("Playlist \"$name\" created")
            }.onFailure {
                postToast("Failed to create playlist")
            }
        }
    }

    fun addSongToPlaylist(playlist: Playlist, song: Song) {
        if (repository == null) {
            localStore.addSongToPlaylist(playlist.id, song.id)
            postToast("Added to ${playlist.name}")
            return
        }
        viewModelScope.launch {
            repository.addSongToPlaylist(playlist, song.id).onSuccess {
                postToast("Added to ${playlist.name}")
            }.onFailure {
                postToast("Could not add song to playlist")
            }
        }
    }

    fun deletePlaylist(playlistId: String) {
        if (repository == null) {
            localStore.deletePlaylist(playlistId)
            postToast("Playlist deleted")
            return
        }
        viewModelScope.launch {
            repository.deletePlaylist(playlistId).onSuccess {
                postToast("Playlist deleted")
            }
        }
    }

    fun downloadSongForOffline(song: Song) {
        if (!isPremiumUser()) {
            postToast("Offline downloads are a Premium feature. Upgrade via UPI to unlock.")
            return
        }
        if (song.source == MusicSource.YOUTUBE) {
            postToast("Offline download is available for JioSaavn tracks.")
            return
        }
        viewModelScope.launch {
            _downloadingSongIds.update { it + song.id }
            val url = song.highQualityUrl.ifBlank { song.streamUrl }
                .ifBlank { musicApi.refreshStreamUrl(song, preferHighQuality = true).orEmpty() }
            if (url.isBlank()) {
                _downloadingSongIds.update { it - song.id }
                postToast("Download stream unavailable")
                return@launch
            }
            downloadManager.downloadSong(song, url).onSuccess { (path, size) ->
                if (repository != null) {
                    repository.saveDownloadMetadata(song, path, size)
                } else {
                    localStore.saveDownloadMetadata(song, path, size)
                }
                postToast("Saved offline: ${song.title}")
            }.onFailure { e ->
                postToast(e.localizedMessage ?: "Offline download failed")
            }
            _downloadingSongIds.update { it - song.id }
        }
    }

    fun deleteDownload(entry: DownloadEntry) {
        viewModelScope.launch {
            downloadManager.deleteFile(entry.localPath)
            val docId = entry.id.ifBlank { entry.songId }
            if (repository != null) {
                repository.deleteDownloadMetadata(docId)
            } else {
                localStore.deleteDownloadMetadata(docId)
            }
            postToast("Removed offline copy")
        }
    }

    fun toggleAudioQuality() {
        val profile = currentProfile()
        if (profile?.premiumActive != true) {
            postToast("320 kbps High Quality is a Premium feature.")
            return
        }
        val next = if (profile.quality == AudioQuality.HIGH) AudioQuality.STANDARD else AudioQuality.HIGH
        if (repository == null) {
            localStore.updateAudioQuality(next)
            postToast("Audio quality set to ${next.label}")
            return
        }
        viewModelScope.launch {
            repository.updateAudioQuality(next).onSuccess {
                postToast("Audio quality set to ${next.label}")
            }
        }
    }

    fun submitUpiPayment(planName: String, amountInr: Int, utrReference: String, onComplete: () -> Unit) {
        if (repository == null) {
            localStore.submitUpiPaymentClaim(planName, amountInr, utrReference)
            postToast("Payment submitted! Status: Verification Pending")
            onComplete()
            return
        }
        viewModelScope.launch {
            repository.submitUpiPaymentClaim(planName, amountInr, utrReference).onSuccess {
                postToast("Payment submitted! Status: Verification Pending")
                onComplete()
            }.onFailure {
                postToast("Failed to submit payment confirmation")
            }
        }
    }

    fun adminReviewPayment(request: SubscriptionRequest, approve: Boolean) {
        val repo = repository ?: run {
            postToast("Sign in with Google as admin to review cloud payments")
            return
        }
        viewModelScope.launch {
            repo.adminReviewSubscription(request, approve).onSuccess {
                postToast(if (approve) "Approved Premium for ${request.userName}" else "Rejected payment request")
            }.onFailure {
                postToast("Admin action failed")
            }
        }
    }

    fun addTask(title: String, description: String, priority: TaskPriority, onDone: () -> Unit = {}) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            postToast("Please enter a task title")
            return
        }
        if (repository == null) {
            localStore.addTask(cleanTitle, description, priority)
            postToast("Task added")
            onDone()
            return
        }
        viewModelScope.launch {
            repository.addTask(cleanTitle, description, priority).onSuccess {
                postToast("Task added")
                onDone()
            }.onFailure { e ->
                postToast(e.localizedMessage ?: "Failed to add task")
            }
        }
    }

    fun toggleTaskCompleted(task: TaskItem) {
        if (repository == null) {
            localStore.toggleTaskCompleted(task.id, !task.completed)
            return
        }
        viewModelScope.launch {
            repository.toggleTaskCompleted(task.id, !task.completed).onFailure { e ->
                postToast(e.localizedMessage ?: "Failed to update task")
            }
        }
    }

    fun updateTask(taskId: String, title: String, description: String, priority: TaskPriority, onDone: () -> Unit = {}) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            postToast("Please enter a task title")
            return
        }
        if (repository == null) {
            localStore.updateTask(taskId, cleanTitle, description, priority)
            postToast("Task updated")
            onDone()
            return
        }
        viewModelScope.launch {
            repository.updateTask(taskId, cleanTitle, description, priority).onSuccess {
                postToast("Task updated")
                onDone()
            }.onFailure { e ->
                postToast(e.localizedMessage ?: "Failed to update task")
            }
        }
    }

    fun deleteTask(taskId: String) {
        if (repository == null) {
            localStore.deleteTask(taskId)
            postToast("Task deleted")
            return
        }
        viewModelScope.launch {
            repository.deleteTask(taskId).onSuccess {
                postToast("Task deleted")
            }.onFailure { e ->
                postToast(e.localizedMessage ?: "Failed to delete task")
            }
        }
    }

    fun postToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private suspend fun <T> emitFirestoreError(
        error: Throwable,
        fallback: String,
        collector: kotlinx.coroutines.flow.FlowCollector<UiState<T>>
    ) {
        val fe = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fe == null && error is CancellationException) throw error
        collector.emit(UiState.Error((fe ?: error).message ?: fallback))
    }

    override fun onCleared() {
        playerManager.release()
        super.onCleared()
    }
}
