package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DownloadEntry
import com.example.data.model.HistoryEntry
import com.example.data.model.MusicSource
import com.example.data.model.SavedSong
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GlassCard
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SonicCoral
import com.example.ui.theme.SonicCyan
import com.example.ui.theme.SonicEmerald
import com.example.ui.theme.SonicViolet
import com.example.ui.theme.TextSecondary

@Composable
fun MusicDnaScreen(
    profile: UserProfile?,
    historyState: UiState<List<HistoryEntry>>,
    likedState: UiState<List<SavedSong>>,
    downloadsState: UiState<List<DownloadEntry>>,
    bottomPaddingDp: Dp
) {
    val history = (historyState as? UiState.Success)?.data.orEmpty()
    val liked = (likedState as? UiState.Success)?.data.orEmpty()
    val downloads = (downloadsState as? UiState.Success)?.data.orEmpty()

    val topArtists = remember(history, liked) {
        val counts = mutableMapOf<String, Int>()
        history.forEach { entry ->
            entry.artist.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { artist ->
                counts[artist] = (counts[artist] ?: 0) + 1
            }
        }
        liked.forEach { entry ->
            entry.artist.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { artist ->
                counts[artist] = (counts[artist] ?: 0) + 2
            }
        }
        counts.entries.sortedByDescending { it.value }.take(6)
    }

    val totalTracks = (history.size + liked.size).coerceAtLeast(1)
    val saavnCount = history.count { MusicSource.fromKey(it.source) == MusicSource.JIOSAAVN } +
        liked.count { MusicSource.fromKey(it.source) == MusicSource.JIOSAAVN }
    val ytCount = history.count { MusicSource.fromKey(it.source) == MusicSource.YOUTUBE } +
        liked.count { MusicSource.fromKey(it.source) == MusicSource.YOUTUBE }
    val saavnRatio = if (saavnCount + ytCount > 0) saavnCount.toFloat() / (saavnCount + ytCount).toFloat() else 0.5f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("music_dna_screen"),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, bottomPaddingDp + 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0E1B33), Color(0xFF1E1133), Color(0xFF0A0D1E))
                        ),
                        RoundedCornerShape(22.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = R.drawable.img_sonara_logo,
                        contentDescription = "SONARA AI Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "YOUR MUSIC DNA",
                            style = MaterialTheme.typography.labelSmall,
                            color = SonicCyan
                        )
                        Text(
                            text = profile?.displayName ?: "SONARA Listener",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Live taste profile from your plays & likes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Core counters
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DnaMetricCard(
                    value = (profile?.songsPlayedCount ?: history.size.toLong()).toString(),
                    label = "Plays",
                    icon = Icons.Rounded.MusicNote,
                    accent = SonicCyan,
                    modifier = Modifier.weight(1f)
                )
                DnaMetricCard(
                    value = liked.size.toString(),
                    label = "Liked",
                    icon = Icons.Rounded.Favorite,
                    accent = SonicViolet,
                    modifier = Modifier.weight(1f)
                )
                DnaMetricCard(
                    value = downloads.size.toString(),
                    label = "Offline",
                    icon = Icons.Rounded.DownloadDone,
                    accent = SonicEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Source Breakdown
        item {
            Surface(
                color = ElevatedCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = SonicCyan, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Source Breakdown", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "JioSaavn (Indian) • ${(saavnRatio * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = SonicEmerald
                        )
                        Text(
                            text = "YouTube (Global) • ${((1f - saavnRatio) * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = SonicCoral
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { saavnRatio },
                        color = SonicEmerald,
                        trackColor = SonicCoral.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.BarChart, contentDescription = null, tint = SonicCyan, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Top Artists in Your DNA", style = MaterialTheme.typography.headlineMedium)
            }
        }

        if (topArtists.isEmpty()) {
            item {
                Surface(
                    color = ElevatedCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Play or like a few songs to unlock your personal Top Artists DNA chart!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            val maxScore = topArtists.first().value.coerceAtLeast(1)
            itemsIndexed(topArtists) { idx, (artist, score) ->
                Surface(
                    color = ElevatedCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 0) Color(0xFF12233F) else GlassCard),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (idx == 0) Color(0xFF4DA3FF) else TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = artist,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$score pts",
                                style = MaterialTheme.typography.labelSmall,
                                color = SonicCyan
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { score.toFloat() / maxScore.toFloat() },
                            color = if (idx == 0) Color(0xFF4DA3FF) else SonicViolet,
                            trackColor = GlassCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        // Bottom summary line
        item {
            Text(
                text = "Computed from $totalTracks synced listening signals.",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun DnaMetricCard(
    value: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ElevatedCard,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
    }
}
