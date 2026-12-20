package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppRoute
import com.example.data.model.MusicSource
import com.example.data.model.PlanTier
import com.example.data.model.Song
import com.example.data.model.UserProfile
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SonicCoral
import com.example.ui.theme.SonicCyan
import com.example.ui.theme.SonicEmerald
import com.example.ui.theme.SonicGold
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.formatDuration

@Composable
fun ArtworkImage(
    url: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    AsyncImage(
        model = if (url.isNotBlank()) url else R.drawable.img_album_fallback_1797766636632,
        contentDescription = contentDescription,
        error = painterResource(R.drawable.img_album_fallback_1797766636632),
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(shape)
    )
}

@Composable
fun SourceBadge(source: MusicSource, modifier: Modifier = Modifier) {
    val (bg, fg) = when (source) {
        MusicSource.JIOSAAVN -> SonicEmerald.copy(alpha = 0.16f) to SonicEmerald
        MusicSource.YOUTUBE -> SonicCoral.copy(alpha = 0.18f) to SonicCoral
        MusicSource.CATALOG -> SonicCyan.copy(alpha = 0.16f) to SonicCyan
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = source.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg
        )
    }
}

@Composable
fun SongRow(
    song: Song,
    isPlayingCurrent: Boolean,
    isLiked: Boolean,
    isDownloading: Boolean,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onDownload: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isPlayingCurrent) SonicEmerald.copy(alpha = 0.12f)
                else Color.Transparent
            )
            .clickable(onClick = onPlay)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(54.dp)) {
            ArtworkImage(
                url = song.artworkUrl,
                contentDescription = song.title,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 10.dp
            )
            if (isPlayingCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBlack.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Now playing",
                        tint = SonicEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isPlayingCurrent) SonicEmerald else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SourceBadge(source = song.source)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }

        if (song.durationSec > 0) {
            Text(
                text = formatDuration(song.durationSec),
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }

        IconButton(onClick = onToggleLike) {
            Icon(
                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isLiked) "Unlike song" else "Like song",
                tint = if (isLiked) SonicEmerald else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        if (onAddToPlaylist != null) {
            IconButton(onClick = onAddToPlaylist) {
                Icon(
                    imageVector = Icons.Rounded.PlaylistAdd,
                    contentDescription = "Add to playlist",
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        } else if (onDownload != null) {
            IconButton(onClick = onDownload, enabled = !isDownloading) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = SonicEmerald,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download offline",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TrendingAlbumCard(
    song: Song,
    isPlayingCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(156.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ElevatedCard)
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
        ) {
            ArtworkImage(
                url = song.artworkUrl,
                contentDescription = song.title,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 12.dp
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isPlayingCurrent) SonicCyan else SonicEmerald),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlayingCurrent) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                    contentDescription = "Play ${song.title}",
                    tint = ObsidianBlack,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isPlayingCurrent) SonicEmerald else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AdBannerCard(
    title: String,
    subtitle: String,
    onUpgradeClick: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, SonicGold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF282012), Color(0xFF191926))
                ),
                RoundedCornerShape(18.dp)
            )
            .testTag("ad_banner_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SonicGold.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = SonicGold,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SPONSORED • AD",
                    style = MaterialTheme.typography.labelSmall,
                    color = SonicGold
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onUpgradeClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SonicGold,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(
                        text = "Go Ad-Free",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss ad",
                        tint = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun SonaroDrawerContent(
    profile: UserProfile?,
    currentRoute: String,
    isAdmin: Boolean,
    isSignedInWithGoogle: Boolean = false,
    canUseGoogleSignIn: Boolean = false,
    onNavigate: (AppRoute) -> Unit,
    onClose: () -> Unit,
    onSignInClick: () -> Unit = {},
    onSignOut: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = Color(0xFF0A0D18),
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.width(300.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = R.drawable.img_sonara_logo,
                        contentDescription = "SONARA AI Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "SONARA AI",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = profile?.displayName ?: "SONARO Listener",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("drawer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close sidebar",
                        tint = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Navigation Group (matching attached sidebar screenshot)
            DrawerRowItem(
                label = "Home",
                icon = Icons.Rounded.Home,
                selected = currentRoute == AppRoute.HOME.route,
                activeContainer = Color(0xFF10223D),
                activeContent = Color(0xFF4DA3FF)
            ) {
                onNavigate(AppRoute.HOME)
            }
            DrawerRowItem(
                label = "Discover",
                icon = Icons.Rounded.Explore,
                selected = currentRoute == AppRoute.SEARCH.route,
                activeContainer = Color(0xFF10223D),
                activeContent = Color(0xFF4DA3FF)
            ) {
                onNavigate(AppRoute.SEARCH)
            }
            DrawerRowItem(
                label = "Library",
                icon = Icons.Rounded.LibraryMusic,
                selected = currentRoute == AppRoute.LIBRARY.route,
                activeContainer = Color(0xFF10223D),
                activeContent = Color(0xFF4DA3FF)
            ) {
                onNavigate(AppRoute.LIBRARY)
            }
            DrawerRowItem(
                label = "Tasks",
                icon = Icons.Rounded.CheckCircle,
                selected = currentRoute == AppRoute.TASKS.route,
                activeContainer = Color(0xFF10223D),
                activeContent = Color(0xFF4DA3FF)
            ) {
                onNavigate(AppRoute.TASKS)
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Create & Social",
                style = MaterialTheme.typography.labelMedium,
                color = TextTertiary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
            DrawerRowItem(
                label = "Music DNA",
                icon = Icons.Rounded.BarChart,
                selected = currentRoute == AppRoute.MUSIC_DNA.route,
                activeContainer = Color(0xFF1B1F2C),
                activeContent = Color.White
            ) {
                onNavigate(AppRoute.MUSIC_DNA)
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Studio & Admin",
                style = MaterialTheme.typography.labelMedium,
                color = TextTertiary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
            DrawerRowItem(
                label = if (isAdmin) "Creator & Admin" else "Creator",
                icon = Icons.Rounded.Headphones,
                selected = currentRoute == AppRoute.ANALYTICS.route,
                activeContainer = Color(0xFF10223D),
                activeContent = Color(0xFF4DA3FF)
            ) {
                onNavigate(AppRoute.ANALYTICS)
            }
            DrawerRowItem(
                label = "Plans",
                icon = Icons.Rounded.CreditCard,
                selected = currentRoute == AppRoute.PREMIUM.route,
                activeContainer = Color(0xFF10223D),
                activeContent = Color(0xFF4DA3FF)
            ) {
                onNavigate(AppRoute.PREMIUM)
            }

            HorizontalDivider(
                color = SubtleBorder.copy(alpha = 0.6f),
                modifier = Modifier.padding(vertical = 12.dp)
            )

            DrawerRowItem(
                label = "Privacy Policy",
                icon = Icons.Rounded.Policy,
                selected = currentRoute == AppRoute.PRIVACY.route,
                activeContainer = Color(0xFF10223D),
                activeContent = Color(0xFF4DA3FF)
            ) {
                onNavigate(AppRoute.PRIVACY)
            }
            DrawerRowItem(
                label = "Terms & Conditions",
                icon = Icons.Rounded.Description,
                selected = currentRoute == AppRoute.TERMS.route,
                activeContainer = Color(0xFF10223D),
                activeContent = Color(0xFF4DA3FF)
            ) {
                onNavigate(AppRoute.TERMS)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Account status badge
            val tier = profile?.tier ?: PlanTier.FREE
            val badgeColor = when (tier) {
                PlanTier.PREMIUM -> SonicEmerald
                PlanTier.PREMIUM_PENDING -> SonicGold
                PlanTier.FREE -> SonicCyan
            }
            Surface(
                color = Color(0xFF121626),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = tier.displayLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = badgeColor
                    )
                    if (isAdmin) {
                        Text(
                            text = "ADMIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = SonicGold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isSignedInWithGoogle) {
                NavigationDrawerItem(
                    label = { Text("Sign Out", style = MaterialTheme.typography.titleMedium) },
                    icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
                    selected = false,
                    onClick = onSignOut,
                    colors = NavigationDrawerItemDefaults.colors(
                        unselectedContainerColor = Color.Transparent,
                        unselectedIconColor = SonicCoral,
                        unselectedTextColor = SonicCoral
                    ),
                    modifier = Modifier.testTag("sign_out_button")
                )
            } else if (canUseGoogleSignIn) {
                NavigationDrawerItem(
                    label = { Text("Sign in with Google", style = MaterialTheme.typography.titleMedium) },
                    icon = { Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null) },
                    selected = false,
                    onClick = onSignInClick,
                    colors = NavigationDrawerItemDefaults.colors(
                        unselectedContainerColor = Color.Transparent,
                        unselectedIconColor = SonicEmerald,
                        unselectedTextColor = SonicEmerald
                    ),
                    modifier = Modifier.testTag("drawer_sign_in_button")
                )
            }
        }
    }
}

@Composable
private fun DrawerRowItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeContainer: Color = Color(0xFF10223D),
    activeContent: Color = Color(0xFF4DA3FF),
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        },
        icon = { Icon(icon, contentDescription = null) },
        selected = selected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = activeContainer,
            selectedIconColor = activeContent,
            selectedTextColor = activeContent,
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = TextSecondary,
            unselectedTextColor = Color(0xFFD0D4E4)
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .height(48.dp)
            .padding(vertical = 1.dp)
    )
}
