package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.DownloadEntry
import com.example.data.model.HistoryEntry
import com.example.data.model.Playlist
import com.example.data.model.SavedSong
import com.example.data.model.Song
import com.example.data.model.UiState
import com.example.ui.components.SongRow
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SonicCoral
import com.example.ui.theme.SonicCyan
import com.example.ui.theme.SonicEmerald
import com.example.ui.theme.TextSecondary
import com.example.util.formatBytes

@Composable
fun LibraryScreen(
    likedState: UiState<List<SavedSong>>,
    playlistsState: UiState<List<Playlist>>,
    downloadsState: UiState<List<DownloadEntry>>,
    historyState: UiState<List<HistoryEntry>>,
    currentSongId: String?,
    isPremium: Boolean,
    bottomPaddingDp: Dp,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleLike: (Song) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onDeleteDownload: (DownloadEntry) -> Unit,
    onGoPremium: () -> Unit
) {
    val tabs = listOf("Liked", "Playlists", "Downloads", "History")
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("library_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Your Library",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (selectedTab == 1) {
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SonicEmerald,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("create_playlist_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = ObsidianBlack,
            contentColor = SonicEmerald,
            edgePadding = 16.dp,
            indicator = { tabPositions ->
                if (selectedTab < tabPositions.size) {
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = SonicEmerald
                    )
                }
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedTab == index) SonicEmerald else TextSecondary
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> LikedTabContent(likedState, currentSongId, bottomPaddingDp, onPlaySong, onToggleLike)
            1 -> PlaylistsTabContent(playlistsState, bottomPaddingDp, { showCreateDialog = true }, onDeletePlaylist)
            2 -> DownloadsTabContent(downloadsState, currentSongId, isPremium, bottomPaddingDp, onPlaySong, onDeleteDownload, onGoPremium)
            3 -> HistoryTabContent(historyState, currentSongId, likedState, bottomPaddingDp, onPlaySong, onToggleLike)
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = ElevatedCard,
            title = { Text("Create Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Playlist name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreatePlaylist(name, desc)
                            showCreateDialog = false
                        }
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SonicEmerald, contentColor = ObsidianBlack)
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LikedTabContent(
    state: UiState<List<SavedSong>>,
    currentSongId: String?,
    bottomPaddingDp: Dp,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleLike: (Song) -> Unit
) {
    when (state) {
        UiState.Loading -> CenteredLoader()
        is UiState.Error -> EmptyHint(Icons.Rounded.Favorite, state.message)
        is UiState.Success -> {
            val songs = state.data.map { it.toSong() }
            if (songs.isEmpty()) {
                EmptyHint(Icons.Rounded.Favorite, "Tap the heart icon on any song to save it here.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(10.dp, 8.dp, 10.dp, bottomPaddingDp + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(songs, key = { it.safeDocId }) { song ->
                        SongRow(
                            song = song,
                            isPlayingCurrent = song.id == currentSongId,
                            isLiked = true,
                            isDownloading = false,
                            onPlay = { onPlaySong(song, songs) },
                            onToggleLike = { onToggleLike(song) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistsTabContent(
    state: UiState<List<Playlist>>,
    bottomPaddingDp: Dp,
    onOpenCreate: () -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    when (state) {
        UiState.Loading -> CenteredLoader()
        is UiState.Error -> EmptyHint(Icons.Rounded.QueueMusic, state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = SonicEmerald, modifier = Modifier.size(52.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No playlists yet", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Organize your favorite Arijit Singh & global mixes.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onOpenCreate,
                        colors = ButtonDefaults.buttonColors(containerColor = SonicEmerald, contentColor = ObsidianBlack)
                    ) {
                        Text("Create First Playlist")
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, bottomPaddingDp + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.data, key = { it.id }) { pl ->
                        Surface(
                            color = ElevatedCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SonicEmerald.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = SonicEmerald)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (pl.description.isNotBlank()) pl.description else "${pl.trackCount} tracks",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = SonicCoral)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadsTabContent(
    state: UiState<List<DownloadEntry>>,
    currentSongId: String?,
    isPremium: Boolean,
    bottomPaddingDp: Dp,
    onPlaySong: (Song, List<Song>) -> Unit,
    onDeleteDownload: (DownloadEntry) -> Unit,
    onGoPremium: () -> Unit
) {
    when (state) {
        UiState.Loading -> CenteredLoader()
        is UiState.Error -> EmptyHint(Icons.Rounded.DownloadDone, state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = SonicCyan, modifier = Modifier.size(52.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No offline downloads", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isPremium) "Tap download on any JioSaavn track to play offline."
                        else "Offline downloads are unlocked with SONARO-AI Premium.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    if (!isPremium) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onGoPremium,
                            colors = ButtonDefaults.buttonColors(containerColor = SonicEmerald, contentColor = ObsidianBlack)
                        ) {
                            Text("Upgrade to Premium")
                        }
                    }
                }
            } else {
                val songs = state.data.map { it.toSong() }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, bottomPaddingDp + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.data, key = { it.id.ifBlank { it.songId } }) { entry ->
                        val song = entry.toSong()
                        Surface(
                            color = ElevatedCard,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlaySong(song, songs) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.DownloadDone,
                                    contentDescription = null,
                                    tint = if (song.id == currentSongId) SonicEmerald else SonicCyan
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${entry.artist} • ${formatBytes(entry.fileSizeBytes)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                IconButton(onClick = { onDeleteDownload(entry) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove download", tint = SonicCoral)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryTabContent(
    state: UiState<List<HistoryEntry>>,
    currentSongId: String?,
    likedState: UiState<List<SavedSong>>,
    bottomPaddingDp: Dp,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleLike: (Song) -> Unit
) {
    val likedIds = (likedState as? UiState.Success)?.data?.flatMap { listOf(it.songId, it.id) }?.toSet().orEmpty()
    when (state) {
        UiState.Loading -> CenteredLoader()
        is UiState.Error -> EmptyHint(Icons.Rounded.History, state.message)
        is UiState.Success -> {
            val songs = state.data.map { it.toSong() }
            if (songs.isEmpty()) {
                EmptyHint(Icons.Rounded.History, "Songs you play will appear in your history.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(10.dp, 8.dp, 10.dp, bottomPaddingDp + 24.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(songs, key = { "hist_${it.safeDocId}" }) { song ->
                        SongRow(
                            song = song,
                            isPlayingCurrent = song.id == currentSongId,
                            isLiked = likedIds.contains(song.id) || likedIds.contains(song.safeDocId),
                            isDownloading = false,
                            onPlay = { onPlaySong(song, songs) },
                            onToggleLike = { onToggleLike(song) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CenteredLoader() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = SonicEmerald)
    }
}

@Composable
private fun EmptyHint(icon: androidx.compose.ui.graphics.vector.ImageVector, message: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = SonicEmerald.copy(alpha = 0.6f), modifier = Modifier.size(52.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text(message, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
    }
}
