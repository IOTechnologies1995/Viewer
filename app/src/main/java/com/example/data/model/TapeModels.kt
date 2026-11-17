package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "tapes")
data class TapeEntity(
    @PrimaryKey val videoId: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String,
    val durationSeconds: Double = 0.0,
    val lastPositionSeconds: Double = 0.0,
    val playbackSpeed: Float = 1.0f,
    val loopStartSeconds: Double? = null,
    val loopEndSeconds: Double? = null,
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "cue_markers",
    indices = [Index(value = ["videoId"])]
)
data class CueMarkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val videoId: String,
    val timestampSeconds: Double,
    val label: String,
    val createdAt: Long = System.currentTimeMillis()
)

enum class CounterDisplayMode(val badge: String) {
    ELAPSED("ELAPSED"),
    REMAINING("REMAIN"),
    COUNTER("CNT")
}

data class VcrSettings(
    val crtScanlinesEnabled: Boolean = true,
    val osdEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoLoadFromBrowser: Boolean = false,
    val jogStepSeconds: Int = 1,
    val counterMode: CounterDisplayMode = CounterDisplayMode.ELAPSED
)
