package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MusicSource(val key: String, val label: String) {
    JIOSAAVN("jiosaavn", "JioSaavn"),
    YOUTUBE("youtube", "YouTube"),
    CATALOG("catalog", "SONARO");

    companion object {
        fun fromKey(raw: String?): MusicSource =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: JIOSAAVN
    }
}

enum class PlanTier(val key: String, val displayLabel: String) {
    FREE("free", "Free Plan"),
    PREMIUM_PENDING("premium_pending", "Verification Pending"),
    PREMIUM("premium", "Premium");

    companion object {
        fun fromKey(raw: String?): PlanTier =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: FREE
    }
}

enum class AudioQuality(val key: String, val label: String) {
    STANDARD("standard", "160 kbps Standard"),
    HIGH("high", "320 kbps High Quality");

    companion object {
        fun fromKey(raw: String?): AudioQuality =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val artworkUrl: String = "",
    val streamUrl: String = "",
    val highQualityUrl: String = "",
    val durationSec: Int = 0,
    val source: MusicSource = MusicSource.JIOSAAVN,
    val localPath: String? = null
) {
    val safeDocId: String
        get() = id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "track_${title.hashCode().toUInt()}" }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "SONARO Listener",
    val email: String = "",
    val photoUrl: String = "",
    val acceptedTerms: Boolean = true,
    val planTier: String = PlanTier.FREE.key,
    val audioQuality: String = AudioQuality.STANDARD.key,
    val songsPlayedCount: Long = 0L,
    val skipsUsedCount: Long = 0L,
    val adImpressionsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val tier: PlanTier get() = PlanTier.fromKey(planTier)
    val quality: AudioQuality get() = AudioQuality.fromKey(audioQuality)
    val premiumActive: Boolean get() = tier == PlanTier.PREMIUM
}

@Keep
@IgnoreExtraProperties
data class SavedSong(
    @DocumentId val id: String = "",
    val userId: String = "",
    val songId: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUrl: String = "",
    val streamUrl: String = "",
    val durationSec: Long = 0L,
    val source: String = MusicSource.JIOSAAVN.key,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toSong(): Song = Song(
        id = songId.ifBlank { id },
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        durationSec = durationSec.toInt(),
        source = MusicSource.fromKey(source)
    )
}

@Keep
@IgnoreExtraProperties
data class Playlist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val songIds: List<String> = emptyList(),
    val trackCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val songId: String = "",
    val title: String = "",
    val artist: String = "",
    val artworkUrl: String = "",
    val streamUrl: String = "",
    val durationSec: Long = 0L,
    val source: String = MusicSource.JIOSAAVN.key,
    @ServerTimestamp val playedAt: Timestamp? = null
) {
    fun toSong(): Song = Song(
        id = songId.ifBlank { id },
        title = title,
        artist = artist,
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        durationSec = durationSec.toInt(),
        source = MusicSource.fromKey(source)
    )
}

@Keep
@IgnoreExtraProperties
data class DownloadEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val songId: String = "",
    val title: String = "",
    val artist: String = "",
    val artworkUrl: String = "",
    val durationSec: Long = 0L,
    val source: String = MusicSource.JIOSAAVN.key,
    val localPath: String = "",
    val fileSizeBytes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toSong(): Song = Song(
        id = songId.ifBlank { id },
        title = title,
        artist = artist,
        artworkUrl = artworkUrl,
        durationSec = durationSec.toInt(),
        source = MusicSource.fromKey(source),
        localPath = localPath
    )
}

@Keep
@IgnoreExtraProperties
data class AdEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val songTitle: String = "",
    val placement: String = "interstitial_banner",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val planName: String = "monthly",
    val amountInr: Long = 99L,
    val upiId: String = "mitpatel24112007@okhdfcbank",
    val status: String = "pending",
    val utrReference: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class TaskPriority(val key: String, val label: String) {
    LOW("low", "Low"),
    MEDIUM("medium", "Medium"),
    HIGH("high", "High");

    companion object {
        fun fromKey(raw: String?): TaskPriority =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val priority: String = TaskPriority.MEDIUM.key,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val taskPriority: TaskPriority get() = TaskPriority.fromKey(priority)
}

enum class AppRoute(val route: String) {
    HOME("home"),
    SEARCH("search"),
    LIBRARY("library"),
    TASKS("tasks"),
    MUSIC_DNA("music_dna"),
    PREMIUM("premium"),
    ANALYTICS("analytics"),
    PRIVACY("privacy"),
    TERMS("terms")
}
