package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.text.Html
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Locale

const val SONARO_UPI_ID = "mitpatel24112007@okhdfcbank"
const val SONARO_ADMIN_EMAIL = "meetmusic24@gmail.com"
const val FREE_SKIP_LIMIT_PER_SESSION = 6
const val AD_TRIGGER_INTERVAL_SONGS = 2

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun decodeHtmlEntities(input: String): String {
    if (input.isBlank()) return ""
    return Html.fromHtml(input, Html.FROM_HTML_MODE_LEGACY).toString().trim()
}

fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return "0:00"
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

fun formatDurationMs(millis: Long): String {
    if (millis <= 0L) return "0:00"
    return formatDuration((millis / 1000L).toInt())
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
    else "${bytes / 1024L} KB"
}

fun buildUpiPaymentUri(
    upiId: String = SONARO_UPI_ID,
    payeeName: String = "SONARO-AI",
    amountInr: Int,
    note: String
): Uri {
    return Uri.Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", upiId)
        .appendQueryParameter("pn", payeeName)
        .appendQueryParameter("am", amountInr.toString())
        .appendQueryParameter("cu", "INR")
        .appendQueryParameter("tn", note)
        .build()
}

fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
    return try {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    } catch (_: Exception) {
        null
    }
}

fun parseIso8601DurationSeconds(iso: String?): Int {
    if (iso.isNullOrBlank()) return 0
    val regex = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")
    val match = regex.matchEntire(iso) ?: return 0
    val h = match.groupValues[1].toIntOrNull() ?: 0
    val m = match.groupValues[2].toIntOrNull() ?: 0
    val s = match.groupValues[3].toIntOrNull() ?: 0
    return h * 3600 + m * 60 + s
}
