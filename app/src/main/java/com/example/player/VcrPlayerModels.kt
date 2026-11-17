package com.example.player

import com.example.data.model.CueMarkerEntity
import com.example.data.model.TapeEntity
import com.example.data.model.VcrSettings

enum class MainDestination {
    DECK,
    YOUTUBE,
    TAPES
}

enum class TransportMode(val osdLabel: String) {
    EJECTED("NO TAPE"),
    STOP("STOP ■"),
    PLAY("PLAY ►"),
    PAUSE("PAUSE ❚❚"),
    BUFFERING("LOAD..."),
    FFWD("FFWD ►►"),
    REW("REW ◄◄"),
    SHUTTLE_FWD("SHUTTLE ►"),
    SHUTTLE_REV("SHUTTLE ◄"),
    ENDED("END ■")
}

enum class WheelMode(val label: String) {
    JOG("JOG"),
    SHUTTLE("SHUTTLE")
}

data class VcrDeckUiState(
    val destination: MainDestination = MainDestination.DECK,
    val currentTape: TapeEntity? = null,
    val transportMode: TransportMode = TransportMode.EJECTED,
    val currentTimeSeconds: Double = 0.0,
    val durationSeconds: Double = 0.0,
    val playbackSpeed: Float = 1.0f,
    val isMuted: Boolean = false,
    val isFullscreenMonitor: Boolean = false,
    val wheelMode: WheelMode = WheelMode.JOG,
    val shuttleMultiplier: Int = 0, // -8, -4, -2, 0, +2, +4, +8
    val jogDeltaFeedbackSeconds: Int? = null,
    val loopStartSeconds: Double? = null,
    val loopEndSeconds: Double? = null,
    val currentCues: List<CueMarkerEntity> = emptyList(),
    val allTapes: List<TapeEntity> = emptyList(),
    val settings: VcrSettings = VcrSettings(),
    val playerErrorMessage: String? = null,
    val osdStatusFlash: String? = null,
    val browserCurrentUrl: String = "https://m.youtube.com",
    val browserDetectedVideoId: String? = null,
    val browserDetectedTitle: String? = null,
    val browserTargetUrlToLoad: String? = null,
    val showLoadLinkDialog: Boolean = false,
    val showCueDialog: Boolean = false
)

fun formatVcrTimecode(seconds: Double): String {
    val safeSec = seconds.coerceAtLeast(0.0).toInt()
    val hrs = safeSec / 3600
    val mins = (safeSec % 3600) / 60
    val secs = safeSec % 60
    return if (hrs > 0) {
        String.format("%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format("%02d:%02d", mins, secs)
    }
}

fun formatVcrCounter(seconds: Double): String {
    val ticks = (seconds.coerceAtLeast(0.0) * 2.5).toInt() % 10000
    return String.format("%04d", ticks)
}
