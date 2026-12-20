package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SonicEmerald
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentScreen(
    title: String,
    sections: List<Pair<String, String>>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("legal_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = ObsidianBlack,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Effective Date: December 2026 • SONARO-AI",
                style = MaterialTheme.typography.labelMedium,
                color = SonicEmerald
            )
            Spacer(modifier = Modifier.height(16.dp))

            sections.forEach { (heading, body) ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

val PrivacyPolicySections = listOf(
    "1. Information We Collect" to
        "When you sign in with Google, SONARO-AI stores your basic profile information (display name, email address, and avatar URL) securely in Firebase Cloud Firestore. We also sync your liked songs, playlists, listening history, offline download records, and subscription claim status exclusively under your user ID.",
    "2. How We Use Your Data" to
        "Your data powers personal features such as cloud library synchronization, recently played history, playback quality preferences, and ad-frequency balancing. We never sell your personal information to third parties.",
    "3. Third-Party Music Sources" to
        "Search queries are sent directly to music indexing endpoints (JioSaavn mirrors and YouTube Data API v3 / Piped fallback) to retrieve song metadata and audio streams. No Google account credentials or email addresses are shared with those music services.",
    "4. Analytics & Ad Impressions" to
        "For free-tier sustainability, anonymous ad banner impression events are recorded in Firestore alongside subscription verification requests so the app administrator can monitor service usage.",
    "5. Offline Storage & Data Control" to
        "Offline downloads (a Premium feature) are stored inside SONARO-AI's private app directory without requesting broad device storage permissions. You may delete playlists, downloads, or sign out at any time."
)

val TermsConditionsSections = listOf(
    "1. Acceptance of Terms" to
        "By checking the agreement box and signing into SONARO-AI, you agree to abide by these Terms & Conditions and our Privacy Policy.",
    "2. Free & Premium Service Tiers" to
        "All users can stream full-length songs for free. Free accounts display promotional banners after every 2–3 tracks and include a session skip cap. Premium plans unlock ad-free listening, 320 kbps high quality, unlimited skips, and offline downloads.",
    "3. UPI Payment Verification" to
        "Premium payments submitted via UPI ID mitpatel24112007@okhdfcbank are logged as pending claims when you tap 'I have paid'. Please include your valid UTR/transaction reference. Final activation is reviewed and approved by the app administrator.",
    "4. Fair Use & Content Rights" to
        "SONARO-AI aggregates publicly available streaming links for personal, non-commercial listening. All music copyrights remain the property of their respective artists, labels, and platforms.",
    "5. Service Availability" to
        "External audio streams may occasionally expire or vary by network region. SONARO-AI automatically attempts mirror refresh and fallback playback where available."
)
