package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AdEvent
import com.example.data.model.SubscriptionRequest
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SonicCoral
import com.example.ui.theme.SonicCyan
import com.example.ui.theme.SonicEmerald
import com.example.ui.theme.SonicGold
import com.example.ui.theme.TextSecondary

@Composable
fun AnalyticsScreen(
    isAdmin: Boolean,
    profile: UserProfile?,
    adEventsState: UiState<List<AdEvent>>,
    subscriptionsState: UiState<List<SubscriptionRequest>>,
    bottomPaddingDp: Dp,
    onAdminReview: (SubscriptionRequest, Boolean) -> Unit
) {
    val adEvents = (adEventsState as? UiState.Success)?.data.orEmpty()
    val subscriptions = (subscriptionsState as? UiState.Success)?.data.orEmpty()
    val approvedSubs = subscriptions.count { it.status == "approved" }
    val pendingSubs = subscriptions.count { it.status == "pending" }
    val revenueInr = subscriptions.filter { it.status == "approved" }.sumOf { it.amountInr }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("analytics_screen"),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, bottomPaddingDp + 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = if (isAdmin) "Admin & Analytics" else "Usage & Subscription Stats",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = if (isAdmin) "Global ad impressions & UPI payment approvals"
                else "Your ad impressions, plays, and payment claim history",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    label = "Ad Impressions",
                    value = adEvents.size.toString(),
                    icon = Icons.Rounded.Campaign,
                    accent = SonicGold,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Songs Played",
                    value = (profile?.songsPlayedCount ?: 0L).toString(),
                    icon = Icons.Rounded.MusicNote,
                    accent = SonicEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    label = "Pending Claims",
                    value = pendingSubs.toString(),
                    icon = Icons.Rounded.ReceiptLong,
                    accent = SonicCyan,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = if (isAdmin) "Approved Rev" else "Approved Plans",
                    value = if (isAdmin) "₹$revenueInr" else approvedSubs.toString(),
                    icon = Icons.Rounded.WorkspacePremium,
                    accent = SonicEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = "Subscription Requests",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (subscriptions.isEmpty()) {
            item {
                Surface(
                    color = ElevatedCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No UPI payment requests submitted yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(subscriptions, key = { it.id.ifBlank { "${it.userId}_${it.amountInr}" } }) { req ->
                val statusColor = when (req.status) {
                    "approved" -> SonicEmerald
                    "rejected" -> SonicCoral
                    else -> SonicGold
                }
                Surface(
                    color = ElevatedCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${req.planName.uppercase()} • ₹${req.amountInr}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = req.status.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${req.userName} (${req.userEmail.ifBlank { req.userId.take(8) }})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        if (req.utrReference.isNotBlank()) {
                            Text(
                                text = "UTR: ${req.utrReference}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SonicCyan
                            )
                        }
                        if (isAdmin && req.status == "pending") {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onAdminReview(req, true) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SonicEmerald,
                                        contentColor = ObsidianBlack
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Approve")
                                }
                                OutlinedButton(
                                    onClick = { onAdminReview(req, false) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Recent Ad Impressions",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (adEvents.isEmpty()) {
            item {
                Text(
                    text = "No ad impressions logged yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        } else {
            items(adEvents.take(15), key = { it.id.ifBlank { "${it.userId}_${it.songTitle}" } }) { ev ->
                Surface(
                    color = ElevatedCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.songTitle.ifBlank { "SONARO Feed" }, style = MaterialTheme.typography.titleMedium)
                            Text(ev.placement.replace("_", " "), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = SonicGold, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ElevatedCard,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineLarge, color = accent)
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
    }
}
