package com.example.data.repository

import com.example.data.local.ViewerDao
import com.example.data.model.CueMarkerEntity
import com.example.data.model.TapeEntity
import com.example.data.remote.YouTubeMetadataClient
import com.example.data.remote.YouTubeUrlParser
import kotlinx.coroutines.flow.Flow

class TapeRepository(
    private val dao: ViewerDao,
    private val metadataClient: YouTubeMetadataClient = YouTubeMetadataClient()
) {
    val allTapes: Flow<List<TapeEntity>> = dao.observeAllTapes()

    fun observeCues(videoId: String): Flow<List<CueMarkerEntity>> =
        dao.observeCuesForTape(videoId)

    suspend fun getOrCreateTape(
        videoId: String,
        fallbackTitle: String? = null,
        fallbackChannel: String? = null
    ): TapeEntity {
        val existing = dao.getTape(videoId)
        val oEmbed = metadataClient.fetchMetadata(videoId)
        val resolvedTitle = oEmbed?.title
            ?: existing?.title?.takeIf { it.isNotBlank() && !it.startsWith("Tape ") }
            ?: fallbackTitle?.takeIf { it.isNotBlank() }
            ?: "YouTube Tape [$videoId]"
        val resolvedChannel = oEmbed?.authorName
            ?: existing?.channelName?.takeIf { it.isNotBlank() }
            ?: fallbackChannel?.takeIf { it.isNotBlank() }
            ?: "YouTube"
        val resolvedThumb = oEmbed?.thumbnailUrl
            ?: existing?.thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: YouTubeUrlParser.buildThumbnailUrl(videoId)

        val tape = (existing ?: TapeEntity(
            videoId = videoId,
            title = resolvedTitle,
            channelName = resolvedChannel,
            thumbnailUrl = resolvedThumb
        )).copy(
            title = resolvedTitle,
            channelName = resolvedChannel,
            thumbnailUrl = resolvedThumb,
            lastPlayedAt = System.currentTimeMillis()
        )
        dao.upsertTape(tape)
        return tape
    }

    suspend fun updateMetadataFromPlayer(
        videoId: String,
        title: String,
        author: String,
        durationSeconds: Double
    ) {
        val existing = dao.getTape(videoId) ?: return
        val updated = existing.copy(
            title = title.ifBlank { existing.title },
            channelName = author.ifBlank { existing.channelName },
            durationSeconds = if (durationSeconds > 0) durationSeconds else existing.durationSeconds
        )
        dao.upsertTape(updated)
    }

    suspend fun saveProgress(videoId: String, positionSeconds: Double, durationSeconds: Double) {
        dao.updatePlaybackProgress(videoId, positionSeconds, durationSeconds)
    }

    suspend fun saveAbLoop(videoId: String, startSec: Double?, endSec: Double?) {
        dao.updateAbLoop(videoId, startSec, endSec)
    }

    suspend fun savePlaybackSpeed(videoId: String, speed: Float) {
        dao.updatePlaybackSpeed(videoId, speed)
    }

    suspend fun toggleFavorite(videoId: String, favorite: Boolean) {
        dao.updateFavorite(videoId, favorite)
    }

    suspend fun deleteTape(videoId: String) {
        dao.deleteCuesForTape(videoId)
        dao.deleteTape(videoId)
    }

    suspend fun addCueMarker(videoId: String, timestampSeconds: Double, label: String) {
        dao.insertCue(
            CueMarkerEntity(
                videoId = videoId,
                timestampSeconds = timestampSeconds,
                label = label.ifBlank { "CUE" }
            )
        )
    }

    suspend fun removeCueMarker(cueId: Long) {
        dao.deleteCue(cueId)
    }
}
