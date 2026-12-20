package com.example.data.firebase

import android.content.Context
import com.example.R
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
import com.example.util.SONARO_ADMIN_EMAIL
import com.example.util.SONARO_UPI_ID
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(SONARO_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    suspend fun ensureUserProfile(acceptedTerms: Boolean = true): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Not authenticated")
            val uid = user.uid
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.take(100)?.ifBlank { "SONARO Listener" } ?: "SONARO Listener"),
                    "email" to (user.email?.take(160) ?: ""),
                    "photoUrl" to (user.photoUrl?.toString()?.take(500) ?: ""),
                    "acceptedTerms" to acceptedTerms,
                    "planTier" to PlanTier.FREE.key,
                    "audioQuality" to AudioQuality.STANDARD.key,
                    "songsPlayedCount" to 0L,
                    "skipsUsedCount" to 0L,
                    "adImpressionsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else if (acceptedTerms && snap.getBoolean("acceptedTerms") != true) {
                docRef.update(
                    mapOf(
                        "acceptedTerms" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLikedSongs(): Flow<List<SavedSong>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/likedSongs"
        emitAll(
            db.collection("users").document(uid).collection("likedSongs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(SavedSong::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    fun observePlaylists(): Flow<List<Playlist>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/playlists"
        emitAll(
            db.collection("users").document(uid).collection("playlists")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(Playlist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    fun observeHistory(): Flow<List<HistoryEntry>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/history"
        emitAll(
            db.collection("users").document(uid).collection("history")
                .orderBy("playedAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { it.toObjects(HistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    fun observeDownloads(): Flow<List<DownloadEntry>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/downloads"
        emitAll(
            db.collection("users").document(uid).collection("downloads")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(DownloadEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    fun observeSubscriptions(): Flow<List<SubscriptionRequest>> = flow {
        val uid = requireUserId()
        val path = "subscriptions"
        val query = if (isCurrentUserAdmin()) {
            db.collection("subscriptions")
        } else {
            db.collection("subscriptions").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SubscriptionRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    fun observeAdEvents(): Flow<List<AdEvent>> = flow {
        val uid = requireUserId()
        val path = "adEvents"
        val query = if (isCurrentUserAdmin()) {
            db.collection("adEvents")
        } else {
            db.collection("adEvents").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AdEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    suspend fun toggleLikeSong(song: Song, currentlyLiked: Boolean): Result<Boolean> {
        var docPath = "users/unknown/likedSongs/${song.safeDocId}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("likedSongs").document(song.safeDocId)
            docPath = ref.path
            if (currentlyLiked) {
                ref.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "songId" to song.id.take(128),
                    "title" to song.title.take(200).ifBlank { "Untitled" },
                    "artist" to song.artist.take(200).ifBlank { "Unknown" },
                    "album" to song.album.take(200),
                    "artworkUrl" to song.artworkUrl.take(500),
                    "streamUrl" to song.streamUrl.take(1500),
                    "durationSec" to song.durationSec.coerceIn(0, 86400).toLong(),
                    "source" to song.source.key,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createPlaylist(name: String, description: String): Result<Unit> {
        var docPath = "users/unknown/playlists"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) { "Playlist name cannot be empty" }
            val ref = db.collection("users").document(uid).collection("playlists").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "description" to description.trim().take(300),
                "songIds" to emptyList<String>(),
                "trackCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addSongToPlaylist(playlist: Playlist, songId: String): Result<Unit> {
        var docPath = "users/unknown/playlists/${playlist.id}"
        return try {
            val uid = requireUserId()
            require(playlist.id.isNotBlank())
            val ref = db.collection("users").document(uid).collection("playlists").document(playlist.id)
            docPath = ref.path
            val updated = (playlist.songIds + songId.take(128)).distinct().take(100)
            ref.update(
                mapOf(
                    "songIds" to updated,
                    "trackCount" to updated.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        var docPath = "users/unknown/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("playlists").document(playlistId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordSongPlayed(song: Song): Result<Unit> {
        var docPath = "users/unknown/history"
        return try {
            val uid = requireUserId()
            val historyRef = db.collection("users").document(uid).collection("history").document(song.safeDocId)
            docPath = historyRef.path
            val payload = mapOf(
                "userId" to uid,
                "songId" to song.id.take(128),
                "title" to song.title.take(200).ifBlank { "Untitled" },
                "artist" to song.artist.take(200).ifBlank { "Unknown" },
                "artworkUrl" to song.artworkUrl.take(500),
                "streamUrl" to song.streamUrl.take(1500),
                "durationSec" to song.durationSec.coerceIn(0, 86400).toLong(),
                "source" to song.source.key,
                "playedAt" to FieldValue.serverTimestamp()
            )
            historyRef.set(payload).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "songsPlayedCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordSkipUsed(): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "skipsUsedCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun recordAdImpression(songTitle: String, placement: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val eventRef = db.collection("adEvents").document()
            eventRef.set(
                mapOf(
                    "userId" to uid,
                    "songTitle" to songTitle.take(200),
                    "placement" to placement,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "adImpressionsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "adEvents")
            Result.failure(e)
        }
    }

    suspend fun saveDownloadMetadata(song: Song, localPath: String, fileSizeBytes: Long): Result<Unit> {
        var docPath = "users/unknown/downloads/${song.safeDocId}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("downloads").document(song.safeDocId)
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "songId" to song.id.take(128),
                    "title" to song.title.take(200).ifBlank { "Untitled" },
                    "artist" to song.artist.take(200).ifBlank { "Unknown" },
                    "artworkUrl" to song.artworkUrl.take(500),
                    "durationSec" to song.durationSec.coerceIn(0, 86400).toLong(),
                    "source" to song.source.key,
                    "localPath" to localPath.take(500),
                    "fileSizeBytes" to fileSizeBytes.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDownloadMetadata(songDocId: String): Result<Unit> {
        var docPath = "users/unknown/downloads/$songDocId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("downloads").document(songDocId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAudioQuality(quality: AudioQuality): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "audioQuality" to quality.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun submitUpiPaymentClaim(
        planName: String,
        amountInr: Int,
        utrReference: String
    ): Result<Unit> {
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Not authenticated")
            val uid = user.uid
            val subRef = db.collection("subscriptions").document()
            subRef.set(
                mapOf(
                    "userId" to uid,
                    "userEmail" to (user.email?.take(160) ?: ""),
                    "userName" to (user.displayName?.take(100) ?: "SONARO Listener"),
                    "planName" to planName,
                    "amountInr" to amountInr.toLong(),
                    "upiId" to SONARO_UPI_ID,
                    "status" to "pending",
                    "utrReference" to utrReference.trim().take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "planTier" to PlanTier.PREMIUM_PENDING.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "subscriptions")
            Result.failure(e)
        }
    }

    suspend fun adminReviewSubscription(request: SubscriptionRequest, approve: Boolean): Result<Unit> {
        return try {
            require(isCurrentUserAdmin()) { "Admin access required" }
            val newStatus = if (approve) "approved" else "rejected"
            db.collection("subscriptions").document(request.id).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val newTier = if (approve) PlanTier.PREMIUM.key else PlanTier.FREE.key
            db.collection("users").document(request.userId).update(
                mapOf(
                    "planTier" to newTier,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "subscriptions/${request.id}")
            Result.failure(e)
        }
    }

    fun observeTasks(): Flow<List<TaskItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/tasks"
        emitAll(
            db.collection("users").document(uid).collection("tasks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(TaskItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    suspend fun addTask(
        title: String,
        description: String,
        priority: TaskPriority
    ): Result<Unit> {
        var docPath = "users/unknown/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
            val cleanDescription = description.trim().take(500)
            val ref = db.collection("users").document(uid).collection("tasks").document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to cleanTitle,
                "priority" to priority.key,
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanDescription.isNotEmpty()) {
                payload["description"] = cleanDescription
            }
            ref.set(payload.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/unknown/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID is required" }
            val ref = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        taskId: String,
        title: String,
        description: String,
        priority: TaskPriority
    ): Result<Unit> {
        var docPath = "users/unknown/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID is required" }
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
            val cleanDescription = description.trim().take(500)
            val ref = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "title" to cleanTitle,
                    "description" to cleanDescription,
                    "priority" to priority.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var docPath = "users/unknown/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID is required" }
            val ref = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun rethrowOrLog(error: Throwable, uid: String, op: OperationType, path: String): Nothing {
        val fe = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fe == null && error is CancellationException) throw error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(fe ?: error, op, path)
        }
        throw error
    }
}
