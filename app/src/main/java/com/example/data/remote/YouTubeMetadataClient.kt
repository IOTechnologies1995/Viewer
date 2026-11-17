package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class YouTubeOEmbedInfo(
    val videoId: String,
    val title: String,
    val authorName: String,
    val thumbnailUrl: String
)

class YouTubeMetadataClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()
) {
    suspend fun fetchMetadata(videoId: String): YouTubeOEmbedInfo? = withContext(Dispatchers.IO) {
        val watchUrl = YouTubeUrlParser.buildWatchUrl(videoId)
        val requestUrl = "https://www.youtube.com/oembed?url=$watchUrl&format=json"
        val request = Request.Builder()
            .url(requestUrl)
            .header("User-Agent", "ViewerVCR/1.0")
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string() ?: return@use null
                val json = JSONObject(body)
                val title = json.optString("title").ifBlank { "Tape $videoId" }
                val author = json.optString("author_name").ifBlank { "YouTube Channel" }
                val thumb = json.optString("thumbnail_url")
                    .ifBlank { YouTubeUrlParser.buildThumbnailUrl(videoId) }
                YouTubeOEmbedInfo(
                    videoId = videoId,
                    title = title,
                    authorName = author,
                    thumbnailUrl = thumb
                )
            }
        }.getOrNull()
    }
}
