package com.example.util

import android.content.Context
import com.example.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class OfflineDownloadManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply {
            if (!exists()) mkdirs()
        }

    suspend fun downloadSong(song: Song, streamUrl: String): Result<Pair<String, Long>> =
        withContext(Dispatchers.IO) {
            try {
                require(streamUrl.startsWith("https://")) { "Only HTTPS audio streams can be downloaded" }
                val targetFile = File(downloadsDir, "${song.safeDocId}.m4a")
                val request = Request.Builder()
                    .url(streamUrl)
                    .header("User-Agent", "Mozilla/5.0 (Android) SONARO-AI/1.0")
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("Download failed (HTTP ${resp.code})"))
                    }
                    val body = resp.body ?: return@withContext Result.failure(IllegalStateException("Empty audio response"))
                    body.byteStream().use { input ->
                        targetFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                }
                if (!targetFile.exists() || targetFile.length() == 0L) {
                    return@withContext Result.failure(IllegalStateException("Downloaded file is empty"))
                }
                Result.success(targetFile.absolutePath to targetFile.length())
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun deleteFile(localPath: String) {
        if (localPath.isBlank()) return
        runCatching {
            val file = File(localPath)
            if (file.exists() && file.canonicalPath.startsWith(downloadsDir.canonicalPath)) {
                file.delete()
            }
        }
    }
}
