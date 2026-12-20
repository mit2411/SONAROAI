package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import coil.compose.AsyncImage
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Song
import com.example.ui.HomeFeedState
import com.example.ui.components.AdBannerCard
import com.example.ui.components.SongRow
import com.example.ui.components.TrendingAlbumCard
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SonicCyan
import com.example.ui.theme.SonicEmerald
import com.example.ui.theme.SonicGold
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    feedState: HomeFeedState,
    currentSongId: String?,
    likedSongIds: Set<String>,
    downloadingSongIds: Set<String>,
    isPremium: Boolean,
    displayName: String,
    bottomPaddingDp: androidx.compose.ui.unit.Dp,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleLike: (Song) -> Unit,
    onDownload: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onRetry: () -> Unit,
    onJumpToSearch: () -> Unit,
    onGoPremium: () -> Unit,
    onHomeAdVisible: () -> Unit
) {
    LaunchedEffect(isPremium) {
        if (!isPremium) onHomeAdVisible()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("home_screen"),
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomPaddingDp + 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Greeting + quick search trigger
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "Welcome back, ${displayName.substringBefore(" ")}",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Trending Indian & international full songs — free.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    color = ElevatedCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onJumpToSearch)
                        .testTag("home_search_shortcut")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = SonicEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Type 1 letter for instant live song search...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Loading / Error state
        if (feedState.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SonicEmerald)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Loading Arijit Singh & Darshan Raval hits...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else if (feedState.error != null) {
            item {
                Surface(
                    color = ElevatedCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = feedState.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SonicEmerald,
                                contentColor = ObsidianBlack
                            )
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }
        } else {
            // Arijit Singh Hero Spotlight
            item {
                ArtistHeroBanner(
                    imageRes = R.drawable.img_hero_arijit_1797766637796,
                    badge = "DEFAULT TRENDING • INDIA",
                    title = "Arijit Singh",
                    subtitle = "${feedState.arijitSongs.size} soul-stirring full tracks ready to stream",
                    accentColor = SonicEmerald,
                    onPlayAll = {
                        feedState.arijitSongs.firstOrNull()?.let { onPlaySong(it, feedState.arijitSongs) }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // Arijit Singh Horizontal Carousel
            if (feedState.arijitSongs.isNotEmpty()) {
                item {
                    SectionHeader(title = "Trending: Arijit Singh", accent = SonicEmerald)
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(feedState.arijitSongs, key = { "arijit_${it.id}" }) { song ->
                            TrendingAlbumCard(
                                song = song,
                                isPlayingCurrent = song.id == currentSongId,
                                onClick = { onPlaySong(song, feedState.arijitSongs) }
                            )
                        }
                    }
                }
            }

            // Free tier inline ad banner
            if (!isPremium) {
                item {
                    AdBannerCard(
                        title = "SONARO-AI Premium • Just ₹99/mo",
                        subtitle = "Zero ads, unlimited skips, 320 kbps HD audio & offline downloads via UPI.",
                        onUpgradeClick = onGoPremium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // Darshan Raval Hero Spotlight
            item {
                ArtistHeroBanner(
                    imageRes = R.drawable.img_hero_darshan_1797766638075,
                    badge = "ROMANTIC SPOTLIGHT",
                    title = "Darshan Raval",
                    subtitle = "${feedState.darshanSongs.size} heartfelt melodies on tap",
                    accentColor = SonicCyan,
                    onPlayAll = {
                        feedState.darshanSongs.firstOrNull()?.let { onPlaySong(it, feedState.darshanSongs) }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // Darshan Raval Horizontal Carousel
            if (feedState.darshanSongs.isNotEmpty()) {
                item {
                    SectionHeader(title = "Trending: Darshan Raval", accent = SonicCyan)
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(feedState.darshanSongs, key = { "darshan_${it.id}" }) { song ->
                            TrendingAlbumCard(
                                song = song,
                                isPlayingCurrent = song.id == currentSongId,
                                onClick = { onPlaySong(song, feedState.darshanSongs) }
                            )
                        }
                    }
                }
            }

            // Combined Quick Picks List
            val quickPicks = (feedState.arijitSongs.take(4) + feedState.darshanSongs.take(4))
                .distinctBy { it.id }
            if (quickPicks.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Top Full Songs",
                        accent = SonicGold
                    )
                }
                items(quickPicks, key = { "qp_${it.id}" }) { song ->
                    SongRow(
                        song = song,
                        isPlayingCurrent = song.id == currentSongId,
                        isLiked = likedSongIds.contains(song.id) || likedSongIds.contains(song.safeDocId),
                        isDownloading = downloadingSongIds.contains(song.id),
                        onPlay = { onPlaySong(song, quickPicks) },
                        onToggleLike = { onToggleLike(song) },
                        onDownload = { onDownload(song) },
                        onAddToPlaylist = { onAddToPlaylist(song) },
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun ArtistHeroBanner(
    imageRes: Int,
    badge: String,
    title: String,
    subtitle: String,
    accentColor: Color,
    onPlayAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onPlayAll)
    ) {
        AsyncImage(
            model = imageRes,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianBlack.copy(alpha = 0.90f),
                        0.65f to ObsidianBlack.copy(alpha = 0.55f),
                        1.0f to Color.Transparent
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play $title",
                    tint = ObsidianBlack,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Play Now",
                    style = MaterialTheme.typography.labelLarge,
                    color = ObsidianBlack
                )
            }
        }
    }
}
