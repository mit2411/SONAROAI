package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NoAccounts
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.PlanTier
import com.example.data.model.UserProfile
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SonicCyan
import com.example.ui.theme.SonicEmerald
import com.example.ui.theme.SonicGold
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextSecondary
import com.example.util.SONARO_UPI_ID
import com.example.util.buildUpiPaymentUri
import com.example.util.generateQrBitmap

@Composable
fun PremiumScreen(
    profile: UserProfile?,
    bottomPaddingDp: Dp,
    onSubmitPayment: (planName: String, amountInr: Int, utrReference: String, onDone: () -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedPlan by remember { mutableStateOf("monthly") }
    val amount = if (selectedPlan == "yearly") 799 else 99
    var utrRef by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }

    val upiUri = remember(selectedPlan, amount) {
        buildUpiPaymentUri(
            upiId = SONARO_UPI_ID,
            payeeName = "SONARO-AI",
            amountInr = amount,
            note = "SONARO-AI Premium ($selectedPlan)"
        )
    }

    val qrBitmap = remember(upiUri) {
        generateQrBitmap(upiUri.toString(), 480)
    }

    val tier = profile?.tier ?: PlanTier.FREE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPaddingDp + 28.dp)
            .testTag("premium_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFF2D2410), Color(0xFF13261C)))
                )
                .border(1.dp, SonicGold.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = SonicGold, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("SONARO-AI Premium", style = MaterialTheme.typography.headlineMedium, color = SonicGold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when (tier) {
                        PlanTier.PREMIUM -> "Your Premium membership is ACTIVE. Enjoy ad-free 320 kbps HD music!"
                        PlanTier.PREMIUM_PENDING -> "Payment submitted! Waiting for admin verification."
                        PlanTier.FREE -> "All songs are free. Go Premium for ad-free HD audio, offline downloads & unlimited skips."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Perks grid
        Surface(
            color = ElevatedCard,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Premium Benefits", style = MaterialTheme.typography.titleMedium)
                PerkRow(Icons.Rounded.CheckCircle, "100% Ad-Free full-song playback")
                PerkRow(Icons.Rounded.Download, "Offline song downloads in app storage")
                PerkRow(Icons.Rounded.SkipNext, "Unlimited skips with zero cooldown")
                PerkRow(Icons.Rounded.GraphicEq, "320 kbps High Quality audio streaming")
            }
        }

        // Plan Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PlanOptionCard(
                title = "Monthly",
                price = "₹99",
                sub = "per month",
                selected = selectedPlan == "monthly",
                onClick = { selectedPlan = "monthly" },
                modifier = Modifier.weight(1f)
            )
            PlanOptionCard(
                title = "Yearly",
                price = "₹799",
                sub = "Save 33%",
                selected = selectedPlan == "yearly",
                onClick = { selectedPlan = "yearly" },
                modifier = Modifier.weight(1f)
            )
        }

        // UPI Payment Card + Scannable QR Code
        Surface(
            color = ElevatedCard,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Pay ₹$amount via UPI",
                    style = MaterialTheme.typography.titleLarge,
                    color = SonicEmerald
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Scan the QR code below or tap Pay with UPI App.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))

                if (qrBitmap != null) {
                    Box(
                        modifier = Modifier
                            .size(210.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "UPI payment QR code for $SONARO_UPI_ID",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // UPI ID Row + Copy button
                Surface(
                    color = ObsidianBlack,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("UPI ID", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            Text(
                                text = SONARO_UPI_ID,
                                style = MaterialTheme.typography.labelSmall,
                                color = SonicCyan,
                                modifier = Modifier.testTag("upi_id_text")
                            )
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("UPI ID", SONARO_UPI_ID))
                                onShowMessage("Copied UPI ID: $SONARO_UPI_ID")
                            },
                            modifier = Modifier.testTag("copy_upi_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy UPI ID", tint = SonicEmerald)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Deep link button
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, upiUri)
                        runCatching { context.startActivity(intent) }
                            .onFailure { onShowMessage("No UPI app detected. Copy the UPI ID or scan QR.") }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pay_upi_deep_link_button")
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pay ₹$amount with UPI App")
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = utrRef,
                    onValueChange = { utrRef = it },
                    label = { Text("UTR / Transaction Ref (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("utr_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        submitting = true
                        onSubmitPayment(selectedPlan, amount, utrRef) {
                            submitting = false
                            utrRef = ""
                        }
                    },
                    enabled = !submitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SonicEmerald,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("i_have_paid_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (submitting) "Submitting..." else "I have paid",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PerkRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = SonicEmerald, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun PlanOptionCard(
    title: String,
    price: String,
    sub: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) SonicEmerald.copy(alpha = 0.14f) else ElevatedCard,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) SonicEmerald else SubtleBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (selected) SonicEmerald else MaterialTheme.colorScheme.onSurface)
            Text(price, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        }
    }
}
