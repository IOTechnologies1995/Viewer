package com.example.data.remote

import android.net.Uri
import java.net.URLEncoder

object YouTubeUrlParser {
    private val rawIdRegex = Regex("^[a-zA-Z0-9_-]{11}$")
    private val urlExtractRegex = Regex(
        """(?:https?://)?(?:www\.|m\.|music\.)?(?:youtube\.com/(?:watch\?(?:.*&)?v=|shorts/|live/|embed/|v/)|youtu\.be/)([a-zA-Z0-9_-]{11})"""
    )

    fun extractVideoId(input: String?): String? {
        if (input.isNullOrBlank()) return null
        val trimmed = input.trim()
        if (rawIdRegex.matches(trimmed)) return trimmed

        val match = urlExtractRegex.find(trimmed)
        if (match != null) {
            return match.groupValues.getOrNull(1)?.takeIf { rawIdRegex.matches(it) }
        }

        return runCatching {
            val uri = Uri.parse(trimmed)
            val vParam = uri.getQueryParameter("v")
            if (vParam != null && rawIdRegex.matches(vParam)) return@runCatching vParam
            val host = uri.host?.lowercase().orEmpty()
            if (host.contains("youtu.be")) {
                uri.lastPathSegment?.takeIf { rawIdRegex.matches(it) }
            } else {
                null
            }
        }.getOrNull()
    }

    fun isYouTubeUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val lower = url.lowercase()
        return lower.contains("youtube.com") || lower.contains("youtu.be")
    }

    fun buildWatchUrl(videoId: String): String =
        "https://www.youtube.com/watch?v=$videoId"

    fun buildThumbnailUrl(videoId: String): String =
        "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

    fun buildMobileSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return "https://m.youtube.com/results?search_query=$encoded"
    }
}
